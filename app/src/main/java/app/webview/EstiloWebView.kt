package app.webview

import android.webkit.WebView

object EstiloWebView {

    fun aplicar(webView: WebView) {

        val css = """

            a {
                color: inherit !important;
                text-decoration: none !important;
            }

            a:visited {
                color: inherit !important;
            }

            html {
                -webkit-tap-highlight-color: transparent;
            }

        """.trimIndent()

        val javascript = """
            (function() {

                var estilo =
                    document.getElementById(
                        'estilo-app-nativo'
                    );

                if (!estilo) {
                    estilo =
                        document.createElement('style');

                    estilo.id =
                        'estilo-app-nativo';

                    document.head.appendChild(estilo);
                }

                estilo.textContent = `$css`;

            })();
        """.trimIndent()

        webView.evaluateJavascript(
            javascript,
            null
        )
    }
}