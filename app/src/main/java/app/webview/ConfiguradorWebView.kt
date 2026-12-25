package app.webview

import android.annotation.SuppressLint
import android.os.Build
import android.view.View
import android.webkit.WebSettings
import android.webkit.WebView

object ConfiguradorWebView {

    @SuppressLint("SetJavaScriptEnabled")
    fun configurar(webView: WebView) {
        webView.settings.apply {
            // JS / DOM (necessário para players e para o JS de adblock)
            javaScriptEnabled = true
            domStorageEnabled = true

            // Vídeo sem precisar de clique
            mediaPlaybackRequiresUserGesture = false

            // ── Bloqueio de popups ──────────────────────────────
            // Sem múltiplas janelas: nada de abrir nova Activity/WebView
            setSupportMultipleWindows(false)
            // JS não pode abrir janela automaticamente
            // (o JS de adblock no NavegadorWebClient também sobrescreve
            //  window.open = () => null — dupla proteção)
            javaScriptCanOpenWindowsAutomatically = false

            // Layout responsivo
            loadWithOverviewMode = true
            useWideViewPort = true

            // Cache
            cacheMode = WebSettings.LOAD_DEFAULT

            // Segurança
            allowFileAccess = false
            allowContentAccess = false
            @Suppress("DEPRECATION")
            allowFileAccessFromFileURLs = false
            @Suppress("DEPRECATION")
            allowUniversalAccessFromFileURLs = false

            // Só existe a partir da API 26
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                safeBrowsingEnabled = true
            }

            // Zoom
            setSupportZoom(false)
            builtInZoomControls = false
            displayZoomControls = false

            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }

        // Mantido porque está funcionando no seu aparelho.
        // Se em algum device o vídeo ficar preto/travado, remova esta linha:
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)

        BloqueadorInteracao.configurar(webView)
    }
}