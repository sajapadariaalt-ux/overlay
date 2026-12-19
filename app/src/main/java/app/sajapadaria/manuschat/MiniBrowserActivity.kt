package app.sajapadaria.manuschat

import android.annotation.SuppressLint
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MiniBrowserActivity : AppCompatActivity() {
    private lateinit var web: WebView
    private lateinit var address: EditText
    private lateinit var progress: ProgressBar

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 10, 12, 10)
        }
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        fun control(label: String, action: () -> Unit) = Button(this).apply {
            text = label
            setOnClickListener { action() }
        }
        controls.addView(control("‹") { if (web.canGoBack()) web.goBack() })
        controls.addView(control("›") { if (web.canGoForward()) web.goForward() })
        controls.addView(control("↻") { web.reload() })
        controls.addView(control("Minimizar") { moveTaskToBack(true) })
        controls.addView(control("Fechar") { finish() })
        root.addView(controls)

        val addressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        address = EditText(this).apply {
            hint = "https://…"
            singleLine = true
            imeOptions = EditorInfo.IME_ACTION_GO
            setText(intent.getStringExtra(EXTRA_INITIAL_URL).orEmpty())
        }
        addressRow.addView(address, LinearLayout.LayoutParams(0, -2, 1f))
        addressRow.addView(control("Abrir") { openAddress() })
        address.setOnEditorActionListener { _, actionId, event ->
            if (actionId == EditorInfo.IME_ACTION_GO || event?.keyCode == KeyEvent.KEYCODE_ENTER) {
                openAddress()
                true
            } else false
        }
        root.addView(addressRow)
        root.addView(TextView(this).apply {
            text = "Usa a conexão de internet do Android. Cookies desta janela ficam na sessão do WebView, separados do Chrome."
            textSize = 12f
        })
        progress = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            visibility = View.GONE
        }
        root.addView(progress, LinearLayout.LayoutParams(-1, -2))

        web = WebView(this)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            mixedContentMode = android.webkit.WebSettings.MIXED_CONTENT_NEVER_ALLOW
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) safeBrowsingEnabled = true
        }
        CookieManager.getInstance().setAcceptCookie(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
        }
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val scheme = request.url.scheme?.lowercase()
                if (scheme == "https" || scheme == "http") return false
                Toast.makeText(this@MiniBrowserActivity, "Esse tipo de link não é aberto no mini navegador.", Toast.LENGTH_SHORT).show()
                return true
            }
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView, newProgress: Int) {
                progress.progress = newProgress
                progress.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
                if (newProgress == 100) address.setText(view.url.orEmpty())
            }
        }
        root.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)

        intent.getStringExtra(EXTRA_INITIAL_URL)?.takeIf { it.isNotBlank() }?.let { openUrl(it) }
    }

    private fun openAddress() = openUrl(address.text.toString())

    private fun openUrl(value: String) {
        val candidate = value.trim().let {
            if (it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)) it
            else "https://$it"
        }
        val uri = runCatching { Uri.parse(candidate) }.getOrNull()
        if (uri == null || uri.host.isNullOrBlank() || uri.scheme !in setOf("https", "http")) {
            Toast.makeText(this, "Digite um endereço web válido.", Toast.LENGTH_SHORT).show()
            return
        }
        address.setText(uri.toString())
        web.loadUrl(uri.toString())
    }

    override fun onPause() {
        CookieManager.getInstance().flush()
        super.onPause()
    }

    @Deprecated("Use o controle de navegação do navegador")
    override fun onBackPressed() {
        if (::web.isInitialized && web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    companion object {
        const val EXTRA_INITIAL_URL = "app.sajapadaria.manuschat.MINI_BROWSER_URL"

        fun createIntent(context: android.content.Context, initialUrl: String? = null): android.content.Intent =
            android.content.Intent(context, MiniBrowserActivity::class.java).apply {
                if (!initialUrl.isNullOrBlank()) putExtra(EXTRA_INITIAL_URL, initialUrl)
            }
    }
}
