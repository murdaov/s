package com.murat.pleasuretime

import android.annotation.SuppressLint
import android.graphics.Color
import android.net.http.SslError
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.*
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var web: WebView
    private lateinit var bar: EditText
    private lateinit var progress: ProgressBar
    private lateinit var root: LinearLayout
    private lateinit var incognitoBtn: Button
    private var incognito = false
    private var lastAllowedHttp: String? = null

    private val gold = Color.parseColor("#FFD166")
    private val bg = Color.parseColor("#0B0B0F")
    private val panel = Color.parseColor("#17171F")
    private val incognitoBg = Color.parseColor("#1B0F2E")

    private val adHosts = listOf(
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "google-analytics.com", "googletagmanager.com", "adservice.google.com",
        "facebook.net", "taboola.com", "outbrain.com", "adnxs.com",
        "scorecardresearch.com", "hotjar.com", "criteo.com", "amazon-adsystem.com"
    )

    private val errors = listOf(
        "Site çalışmıyor mkk 💀",
        "Site yok baba, Murat bile bulamadı 🫡",
        "İnternet mi kesildi yoksa site mi battı? Hangisi bilmiyorum, ama suç Murat'ta değil 😎",
        "Bu site Murat'a layık değil, açılmadı 👑",
        "404 mü? Hayır baba, site seni görmek istemiyor 😭",
        "Bağlantı koptu baba, modemi öp de gel 📡"
    )

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        setupWebView()
        web.loadDataWithBaseURL("https://murat.local/", homeHtml(), "text/html", "utf-8", null)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun navBtn(label: String, onClick: () -> Unit) = Button(this).apply {
        text = label
        setTextColor(gold)
        setBackgroundColor(Color.TRANSPARENT)
        textSize = 18f
        layoutParams = LinearLayout.LayoutParams(0, dp(52), 1f)
        setOnClickListener { onClick() }
    }

    private fun buildUi() {
        root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setBackgroundColor(bg) }

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(panel)
            setPadding(dp(10), dp(8), dp(10), dp(8))
            gravity = Gravity.CENTER_VERTICAL
        }
        bar = EditText(this).apply {
            hint = "Ara ya da adres yaz baba 👑"
            setHintTextColor(Color.parseColor("#8A8A99"))
            setTextColor(Color.WHITE)
            setSingleLine()
            imeOptions = EditorInfo.IME_ACTION_GO
            setBackgroundColor(Color.parseColor("#22222C"))
            setPadding(dp(14), dp(10), dp(14), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, ViewGroup_WRAP, 1f)
            setOnEditorActionListener { _, id, ev ->
                if (id == EditorInfo.IME_ACTION_GO || ev?.keyCode == KeyEvent.KEYCODE_ENTER) { go(text.toString()); true } else false
            }
        }
        val goBtn = Button(this).apply {
            text = "TIKLA BABA"
            setTextColor(Color.BLACK)
            setBackgroundColor(gold)
            setOnClickListener { go(bar.text.toString()) }
        }
        top.addView(bar); top.addView(goBtn)

        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressDrawable.setTint(gold)
            layoutParams = LinearLayout.LayoutParams(-1, dp(3))
            visibility = View.GONE
        }

        web = WebView(this).apply { layoutParams = LinearLayout.LayoutParams(-1, 0, 1f) }

        val bottom = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; setBackgroundColor(panel) }
        incognitoBtn = navBtn("🕶️") { toggleIncognito() }
        bottom.addView(navBtn("◀") { if (web.canGoBack()) web.goBack() })
        bottom.addView(navBtn("▶") { if (web.canGoForward()) web.goForward() })
        bottom.addView(navBtn("⟳") { web.reload() })
        bottom.addView(navBtn("👑") { web.loadDataWithBaseURL("https://murat.local/", homeHtml(), "text/html", "utf-8", null) })
        bottom.addView(incognitoBtn)

        root.addView(top); root.addView(progress); root.addView(web); root.addView(bottom)
        setContentView(root)
    }

    private fun setupWebView() {
        CookieManager.getInstance().apply {
            setAcceptCookie(true)
            setAcceptThirdPartyCookies(web, false)
        }
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            setGeolocationEnabled(false)
            setSupportMultipleWindows(false)
            mediaPlaybackRequiresUserGesture = true
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = userAgentString.replace("; wv", "")
        }
        web.setDownloadListener { _, _, _, _, _ ->
            Toast.makeText(this, "İndirme yok baba, Murat izin vermedi 🚫", Toast.LENGTH_SHORT).show()
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, p: Int) {
                progress.progress = p
                progress.visibility = if (p in 1..99) View.VISIBLE else View.GONE
            }
            override fun onGeolocationPermissionsShowPrompt(o: String?, cb: GeolocationPermissions.Callback?) { cb?.invoke(o, false, false) }
            override fun onPermissionRequest(request: PermissionRequest) { request.deny() }
        }
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, req: WebResourceRequest): WebResourceResponse? {
                val host = req.url.host ?: return null
                return if (adHosts.any { host == it || host.endsWith(".$it") })
                    WebResourceResponse("text/plain", "utf-8", java.io.ByteArrayInputStream(ByteArray(0))) else null
            }
            override fun shouldOverrideUrlLoading(view: WebView, req: WebResourceRequest): Boolean {
                val url = req.url.toString()
                if (req.url.scheme == "http" && url != lastAllowedHttp) {
                    AlertDialog.Builder(this@MainActivity)
                        .setTitle("Güvensiz bağlantı baba ⚠️")
                        .setMessage("Bu site şifresiz (HTTP). Murat önermez ama karar senin.")
                        .setPositiveButton("Yine de gir") { _, _ -> lastAllowedHttp = url; view.loadUrl(url) }
                        .setNegativeButton("Kaçalım", null).show()
                    return true
                }
                if (req.url.scheme != "http" && req.url.scheme != "https" && req.url.scheme != "about") return true
                return false
            }
            override fun onPageStarted(view: WebView, url: String?, f: android.graphics.Bitmap?) {
                if (url != null && !url.startsWith("https://murat.local")) bar.setText(url)
            }
            override fun onReceivedError(view: WebView, req: WebResourceRequest, err: WebResourceError) {
                if (req.isForMainFrame) view.loadDataWithBaseURL("https://murat.local/", errorHtml(errors.random()), "text/html", "utf-8", null)
            }
            override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
                handler.cancel()
                view.loadDataWithBaseURL("https://murat.local/", errorHtml("Sertifika bozuk, site sahte olabilir. Murat seni korudu 🛡️👑"), "text/html", "utf-8", null)
            }
        }
    }

    private fun go(input: String) {
        val t = input.trim()
        if (t.isEmpty()) return
        val url = when {
            t.startsWith("http://") || t.startsWith("https://") -> t
            t.contains(" ") || !t.contains(".") -> "https://duckduckgo.com/?q=" + java.net.URLEncoder.encode(t, "utf-8")
            else -> "https://$t"
        }
        web.loadUrl(url)
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager).hideSoftInputFromWindow(bar.windowToken, 0)
    }

    private fun toggleIncognito() {
        incognito = !incognito
        val cm = CookieManager.getInstance()
        if (incognito) {
            cm.setAcceptCookie(false)
            web.settings.cacheMode = WebSettings.LOAD_NO_CACHE
            web.settings.domStorageEnabled = false
            root.setBackgroundColor(incognitoBg)
            incognitoBtn.setTextColor(Color.WHITE)
            Toast.makeText(this, "Gizli mod açık. Murat'ı kimse görmedi 🕶️", Toast.LENGTH_SHORT).show()
        } else {
            wipe()
            cm.setAcceptCookie(true)
            web.settings.cacheMode = WebSettings.LOAD_DEFAULT
            web.settings.domStorageEnabled = true
            root.setBackgroundColor(bg)
            incognitoBtn.setTextColor(gold)
            Toast.makeText(this, "Gizli mod kapandı, izler silindi 🧹", Toast.LENGTH_SHORT).show()
        }
    }

    private fun wipe() {
        CookieManager.getInstance().removeAllCookies(null)
        WebStorage.getInstance().deleteAllData()
        web.clearCache(true); web.clearHistory(); web.clearFormData()
    }

    override fun onDestroy() {
        if (incognito) wipe()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (web.canGoBack()) web.goBack() else super.onBackPressed() }

    private fun page(body: String) = """
        <html><head><meta name="viewport" content="width=device-width,initial-scale=1">
        <style>
        body{margin:0;background:radial-gradient(circle at 50% 0%,#2a1f4d,#0B0B0F 70%);color:#fff;font-family:sans-serif;
        min-height:100vh;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;padding:24px;box-sizing:border-box}
        h1{font-size:34px;margin:0 0 8px;color:#FFD166;letter-spacing:1px}
        p{color:#c9c9d6;margin:6px 0 22px;font-size:16px}
        input{width:100%;max-width:420px;padding:14px;border-radius:14px;border:2px solid #FFD166;background:#17171F;color:#fff;font-size:16px;box-sizing:border-box}
        button{margin-top:14px;padding:14px 34px;border:0;border-radius:14px;background:#FFD166;color:#000;font-weight:bold;font-size:17px}
        small{margin-top:30px;color:#6f6f80}
        </style></head><body>$body</body></html>"""

    private fun homeHtml() = page("""
        <h1>👑 MURAT 👑</h1>
        <p>Pleasure Time. Dünyanın en iyi tarayıcısı, çünkü Murat yaptı.</p>
        <form action="https://duckduckgo.com/" method="get">
          <input name="q" placeholder="Ne arıyorsun baba?" autocomplete="off">
          <br><button type="submit">TIKLA BABA</button>
        </form>
        <small>Aferin baba. Takip yok, reklam yok, sadece Murat.</small>""")

    private fun errorHtml(msg: String) = page("""
        <h1>😵 Olmadı baba</h1><p>$msg</p>
        <button onclick="history.back()">Geri dön baba</button>""")
}

private const val ViewGroup_WRAP = -2
