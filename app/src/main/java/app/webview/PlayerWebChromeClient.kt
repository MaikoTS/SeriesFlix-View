package app.webview

import android.view.View
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.widget.FrameLayout
import android.widget.ProgressBar

class PlayerWebChromeClient(
    private val webView: WebView,
    private val progressBar: ProgressBar,
    private val fullscreenContainer: FrameLayout,
    private val splashContainer: View,
    private val errorContainer: View
) : WebChromeClient() {

    private var customView: View? = null
    private var customViewCallback: CustomViewCallback? = null
    private var carregamentoInicial = true

    override fun onProgressChanged(view: WebView, newProgress: Int) {
        if (carregamentoInicial) {
            if (newProgress == 100 && errorContainer.visibility != View.VISIBLE) {
                webView.visibility = View.VISIBLE
                splashContainer.visibility = View.GONE
                carregamentoInicial = false
            }
            progressBar.visibility = View.GONE
        } else {
            progressBar.visibility =
                if (newProgress == 100) View.GONE else View.VISIBLE
        }
    }

    override fun onShowCustomView(view: View, callback: CustomViewCallback) {
        if (customView != null) {
            callback.onCustomViewHidden()
            return
        }

        customView = view
        customViewCallback = callback
        progressBar.visibility = View.GONE

        fullscreenContainer.addView(
            view,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        fullscreenContainer.visibility = View.VISIBLE
        webView.visibility = View.GONE
    }

    override fun onHideCustomView() {
        val cv = customView ?: return

        fullscreenContainer.removeView(cv)
        fullscreenContainer.visibility = View.GONE
        webView.visibility = View.VISIBLE

        customView = null
        val cb = customViewCallback
        customViewCallback = null
        cb?.onCustomViewHidden()
    }

    override fun onPermissionRequest(request: PermissionRequest?) {
        // Site de streaming não precisa de câmera/mic
        request?.deny()
    }

    fun estaEmTelaCheia(): Boolean = customView != null
}