package app.webview

import android.webkit.WebView

object BloqueadorInteracao {

    fun configurar(webView: WebView) {

        // Desativa o menu de toque prolongado
        webView.setOnLongClickListener {
            true
        }

        // Remove o comportamento padrão de clique longo
        webView.isLongClickable = false

        // Desativa feedback tátil da interação
        webView.isHapticFeedbackEnabled = false
    }
}