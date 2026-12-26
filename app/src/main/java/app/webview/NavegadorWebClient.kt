package app.webview

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.view.View
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar

class NavegadorWebClient(
    private val progressBar: ProgressBar,
    private val errorContainer: View,
    private val splashContainer: View,
    private val onNavigate: () -> Unit = {}
) : WebViewClient() {

    // ⬅️ NOVO: guarda a última URL da página.
    // Escrito na UI thread (onPageStarted/onPageFinished) e lido na thread
    // de background do shouldInterceptRequest — por isso @Volatile.
    @Volatile
    private var currentPageUrl: String? = null

    override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) {
        currentPageUrl = url                       // ⬅️ grava na UI thread
        onNavigate()
        errorContainer.visibility = View.GONE

        if (splashContainer.visibility == View.VISIBLE) {
            view.visibility = View.INVISIBLE
            progressBar.visibility = View.GONE
        } else {
            view.visibility = View.VISIBLE
            progressBar.visibility = View.VISIBLE
        }
    }

    override fun onPageFinished(view: WebView, url: String) {
        currentPageUrl = url                       // ⬅️ grava na UI thread
        EstiloWebView.aplicar(view)
        injectAdBlockJs(view)
        progressBar.visibility = View.GONE
    }

    override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest?
    ): WebResourceResponse? {
        if (request == null) return null

        val url = request.url.toString()
        val host = request.url.host?.lowercase().orEmpty()

        // 1) Página principal
        if (request.isForMainFrame) {
            AdDebugLogger.log(url, "MAIN")
            return super.shouldInterceptRequest(view, request)
        }

        // 2) Bloqueia anúncio primeiro
        if (AdBlocker.isAdRequest(request)) {
            AdDebugLogger.log(url, "BLOCK")
            return AdBlocker.emptyResponse()
        }

        // 3) NÃO é anúncio: verifica se é arquivo de mídia e captura
        //    ⚠️ USA currentPageUrl (campo), NUNCA view?.url — view.url é
        //    método do WebView e não pode ser chamado fora da UI thread.
        if (MediaLinkExtractor.isMediaUrl(url)) {
            try {
                MediaLinkExtractor.log(url, pageUrl = currentPageUrl)
            } catch (_: Throwable) { }
            AdDebugLogger.log(url, "MEDIA")
        }

        // 4) Player plenoflu
        if (host == "plenoflu.com" || host.endsWith(".plenoflu.com")) {
            AdDebugLogger.log(url, "PLAYER")
            return super.shouldInterceptRequest(view, request)
        }

        // 5) Demais recursos
        AdDebugLogger.log(url, "RES")
        return super.shouldInterceptRequest(view, request)
    }

    private fun injectAdBlockJs(view: WebView) {
        val js = """
            (function() {
                if (window.__adblockInstalled) return;
                window.__adblockInstalled = true;

                window.open = function() { return null; };
                window.alert = function() {};
                window.confirm = function() { return false; };
                window.prompt = function() { return null; };

                // Agora só frases claramente publicitárias + marcas específicas com contexto.
                // "blaze" solto foi removido para não apagar nomes próprios/personagens.
                var AD_TEXT_RE = /(b[oô]nus\s+de\s+\d+%|resgatar\s+agora|pegue\s+o\s+seu\s+agora|aposta\s+esportiva|cassino\s+online|no\s+primeiro\s+dep[oó]sito|chillbet|betano|pixbet|sportingbet|1xbet|parimatch|melbet)/i;

                var AD_HOST_SELECTORS = [
                    'iframe[src*="doubleclick"]',
                    'iframe[src*="googlesyndication"]',
                    'iframe[src*="srv224"]',
                    'iframe[src*="absdom"]',
                    'iframe[src*="acscdn"]',
                    'iframe[src*="yamaexchange"]',
                    'iframe[src*="usrpubtrck"]',
                    'iframe[src*="servetraff"]',
                    'iframe[src*="popads"]',
                    'iframe[src*="propellerads"]',
                    'iframe[src*="adsterra"]',
                    'iframe[src*="hilltopads"]',
                    'iframe[src*="clickadu"]',
                    'iframe[src*="popcash"]',
                    'iframe[src*="chillbet"]',
                    'iframe[src*="betano"]',
                    'iframe[src*="pixbet"]',
                    'iframe[src*="sportingbet"]',

                    'img[src*="chillbet"]',
                    'img[src*="betano"]',
                    'img[src*="pixbet"]',
                    'img[src*="sportingbet"]',
                    'img[src*="srv224"]',
                    'img[src*="absdom"]',
                    'img[src*="acscdn"]',

                    'a[href*="chillbet"]',
                    'a[href*="betano"]',
                    'a[href*="pixbet"]',
                    'a[href*="sportingbet"]',
                    'a[href*="superbet"]',
                    'a[href*="srv224"]',
                    'a[href*="absdom"]',
                    'a[href*="acscdn"]',
                    'a[href*="yamaexchange"]',

                    'div[class*="popup"]',
                    'div[class*="popunder"]',
                    'div[class*="ad-overlay"]',
                    'div[class*="ad-banner"]',
                    'div[id*="popup"]',
                    'div[id*="popunder"]',

                    'script[src*="rteam_native_notify"]',
                    'script[src*="aclib.js"]',
                    'script[src*="suv5.js"]',
                    'script[src*="servetraff"]'
                ];

                // Containers onde NUNCA devemos remover por texto
                var PROTECTED_RE = /(elenco|cast|direcao|direção|crew|ator|atriz|protagonista|sinopse|descricao|descrição|detalhes|info|content|conteudo|conteúdo)/i;

                function isProtected(el) {
                    if (!el) return false;
                    if (el.closest('main, article, .entry-content, .post-content, .conteudo')) return true;
                    var idc = ((el.className || '') + ' ' + (el.id || '')).toLowerCase();
                    return PROTECTED_RE.test(idc);
                }

                function removeBySelector() {
                    AD_HOST_SELECTORS.forEach(function(sel) {
                        try {
                            document.querySelectorAll(sel).forEach(function(el) {
                                if (!isProtected(el)) el.remove();
                            });
                        } catch(e) {}
                    });
                }

                function hasAdAsset(el) {
                    return !!el.querySelector(
                        'a[href*="chillbet"],a[href*="betano"],a[href*="pixbet"],a[href*="sportingbet"],a[href*="srv224"],a[href*="absdom"],a[href*="acscdn"],a[href*="yamaexchange"],' +
                        'img[src*="srv224"],img[src*="absdom"],img[src*="acscdn"],img[src*="chillbet"],' +
                        'iframe[src*="doubleclick"],iframe[src*="googlesyndication"],iframe[src*="srv224"],iframe[src*="absdom"]'
                    );
                }

                function hasAdClass(el) {
                    var idc = ((el.className || '') + ' ' + (el.id || '')).toLowerCase();
                    return /(^|[\s_-])(ad|ads|advert|banner|popup|popunder|sponsor|promo)([\s_-]|$)/.test(idc);
                }

                function removeOverlays() {
                    var all = document.querySelectorAll('div, section, aside');
                    for (var i = 0; i < all.length; i++) {
                        var el = all[i];
                        if (isProtected(el)) continue;
                        try {
                            var style = window.getComputedStyle(el);
                            if (style.position !== 'fixed' && style.position !== 'absolute') continue;
                            var z = parseInt(style.zIndex);
                            if (isNaN(z) || z < 999) continue;

                            var text = (el.innerText || '').slice(0, 600);
                            var html = (el.innerHTML || '').slice(0, 3000);
                            var rect = el.getBoundingClientRect();

                            // Só remove se tiver texto típico de anúncio E asset/classe de anúncio
                            if ((AD_TEXT_RE.test(text) || AD_TEXT_RE.test(html)) &&
                                (hasAdAsset(el) || hasAdClass(el))) {
                                el.remove();
                                continue;
                            }

                            // Overlay grande cobrindo a tela com link externo e classe de anúncio
                            if (rect.width >= window.innerWidth * 0.5 && rect.height >= 200 && hasAdClass(el)) {
                                var links = el.querySelectorAll('a[href]');
                                for (var j = 0; j < links.length; j++) {
                                    var href = links[j].getAttribute('href') || '';
                                    if (href.indexOf('http') === 0 && href.indexOf(location.hostname) === -1) {
                                        el.remove();
                                        break;
                                    }
                                }
                            }
                        } catch(e) {}
                    }
                }

                function removeByText() {
                    var nodes = document.querySelectorAll('div, section, aside, figure');
                    for (var i = 0; i < nodes.length; i++) {
                        var el = nodes[i];
                        if (isProtected(el)) continue;
                        if (el.children.length > 15) continue;
                        try {
                            var text = (el.textContent || '').trim();
                            if (!text || text.length > 800) continue;
                            if (!AD_TEXT_RE.test(text)) continue;

                            // Só remove se for claramente anúncio
                            if (!(hasAdAsset(el) || hasAdClass(el))) continue;

                            var rect = el.getBoundingClientRect();
                            if (rect.width >= 100 && rect.height >= 50) el.remove();
                        } catch(e) {}
                    }
                }

                function sweep() {
                    removeBySelector();
                    removeOverlays();
                    removeByText();
                }

                sweep();

                var pending = false;
                var observer = new MutationObserver(function() {
                    if (pending) return;
                    pending = true;
                    setTimeout(function() { sweep(); pending = false; }, 300);
                });

                var root = document.body || document.documentElement;
                if (root) observer.observe(root, { childList: true, subtree: true });

                var count = 0;
                var timer = setInterval(function() {
                    sweep();
                    count++;
                    if (count > 30) clearInterval(timer);
                }, 2000);
            })();
        """.trimIndent()

        view.evaluateJavascript(js, null)
    }

    override fun onReceivedError(
        view: WebView,
        request: WebResourceRequest,
        error: WebResourceError
    ) {
        if (request.isForMainFrame) mostrarErro(view)
    }

    override fun onReceivedHttpError(
        view: WebView,
        request: WebResourceRequest,
        errorResponse: WebResourceResponse
    ) {
        if (request.isForMainFrame && errorResponse.statusCode >= 400) mostrarErro(view)
    }

    override fun onReceivedSslError(view: WebView, handler: SslErrorHandler, error: SslError) {
        handler.cancel()
        mostrarErro(view)
    }

    override fun shouldOverrideUrlLoading(
        view: WebView,
        request: WebResourceRequest
    ): Boolean {
        if (!request.isForMainFrame) return false

        val uri = request.url
        val scheme = uri.scheme?.lowercase().orEmpty()
        val host = uri.host?.lowercase().orEmpty()

        val protocoloWeb = scheme == "https" || scheme == "http"

        // 1) Navegação interna (site principal + subdomínios) → WebView
        if (protocoloWeb && isInternalHost(host)) {
            return false
        }

        // 2) Hosts externos explicitamente liberados → abre fora do app
        if (protocoloWeb && isAllowedExternalHost(host)) {
            return try {
                view.context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                true
            } catch (_: ActivityNotFoundException) {
                true
            }
        }

        // 3) Qualquer outra navegação (anúncio, popunder, redirect do player,
        //    esquema customizado, domínio desconhecido) → bloqueia silenciosamente
        AdDebugLogger.log(url = "NAV-BLOCK $uri", kind = "BLOCK")
        return true
    }

    private fun mostrarErro(webView: WebView) {
        splashContainer.visibility = View.GONE
        progressBar.visibility = View.GONE
        webView.visibility = View.GONE
        errorContainer.visibility = View.VISIBLE
    }

    companion object {
        // Domínios internos: navegam DENTRO do WebView
        private val INTERNAL_HOSTS = listOf(
            "seriesflixzone.com"
        )

        // Domínios externos liberados: abrem no navegador/app padrão do sistema.
        // Adicione novos aqui conforme precisar.
        private val ALLOWED_EXTERNAL_HOSTS = listOf(
            "discord.gg",
            "discord.com",
            "discordapp.com"
        )

        private fun isInternalHost(host: String): Boolean =
            INTERNAL_HOSTS.any { host == it || host.endsWith(".$it") }

        private fun isAllowedExternalHost(host: String): Boolean =
            ALLOWED_EXTERNAL_HOSTS.any { host == it || host.endsWith(".$it") }
    }
}
