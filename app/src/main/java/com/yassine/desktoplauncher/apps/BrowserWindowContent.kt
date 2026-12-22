package com.yassine.desktoplauncher.apps

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.inputmethod.EditorInfo
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.EditText
import android.widget.ImageButton
import android.widget.ProgressBar
import android.widget.TextView
import com.yassine.desktoplauncher.R
import com.yassine.desktoplauncher.window.FloatingWindow

object BrowserWindowContent {

    private const val DEFAULT_HOME = "https://duckduckgo.com"

    @SuppressLint("SetJavaScriptEnabled")
    fun create(context: Context, window: FloatingWindow, initialUrl: String = DEFAULT_HOME): View {
        val view = LayoutInflater.from(context).inflate(R.layout.window_browser, null, false)
        val webView = view.findViewById<WebView>(R.id.browserWebView)
        val urlInput = view.findViewById<EditText>(R.id.browserUrlInput)
        val progressBar = view.findViewById<ProgressBar>(R.id.browserProgress)
        val btnBack = view.findViewById<ImageButton>(R.id.browserBack)
        val btnForward = view.findViewById<ImageButton>(R.id.browserForward)
        val btnRefresh = view.findViewById<ImageButton>(R.id.browserRefresh)
        val btnGo = view.findViewById<TextView>(R.id.browserGo)

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            setSupportZoom(true)
            builtInZoomControls = true
            displayZoomControls = false
            loadWithOverviewMode = true
            useWideViewPort = true
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                val url = request?.url?.toString() ?: return false
                return !(url.startsWith("http://") || url.startsWith("https://"))
            }

            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                progressBar.visibility = View.VISIBLE
                if (!url.isNullOrEmpty()) urlInput.setText(url)
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                progressBar.visibility = View.GONE
                val title = view?.title
                if (!title.isNullOrBlank()) {
                    window.setTitle(title.take(28))
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                progressBar.progress = newProgress
                progressBar.visibility = if (newProgress in 1..99) View.VISIBLE else View.GONE
            }
        }

        fun navigate(raw: String) {
            val trimmed = raw.trim()
            if (trimmed.isEmpty()) return
            val target = when {
                trimmed.startsWith("http://") || trimmed.startsWith("https://") -> trimmed
                trimmed.contains(' ') || !trimmed.contains('.') ->
                    "https://duckduckgo.com/?q=${Uri.encode(trimmed)}"
                else -> "https://$trimmed"
            }
            webView.loadUrl(target)
        }

        btnGo.setOnClickListener { navigate(urlInput.text.toString()) }
        urlInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                navigate(urlInput.text.toString())
                true
            } else false
        }
        btnBack.setOnClickListener { if (webView.canGoBack()) webView.goBack() }
        btnForward.setOnClickListener { if (webView.canGoForward()) webView.goForward() }
        btnRefresh.setOnClickListener { webView.reload() }

        window.onDestroyCallback = {
            try {
                webView.stopLoading()
                webView.destroy()
            } catch (_: Exception) {
            }
        }

        navigate(initialUrl)
        return view
    }
}
