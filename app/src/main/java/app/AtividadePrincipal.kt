package app

import android.app.Activity
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.View
import android.webkit.DownloadListener
import android.webkit.WebView
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.window.OnBackInvokedDispatcher

import app.ui.GerenciadorTelaCheia
import app.webview.ConfiguradorWebView
import app.webview.NavegadorWebClient
import app.webview.PlayerWebChromeClient
import app.webview.AdDebugLogger;
import app.webview.MediaLinkExtractor;

class AtividadePrincipal : Activity() {

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar

    private lateinit var fullscreenContainer: FrameLayout
    private lateinit var errorContainer: LinearLayout
    private lateinit var splashContainer: View

    private lateinit var homeButton: Button
    private lateinit var retryButton: Button

    private lateinit var playerClient: PlayerWebChromeClient
    private lateinit var telaCheia: GerenciadorTelaCheia

    private val homeUrl = "https://www.seriesflixzone.com/"

    override fun onCreate(savedInstanceState: Bundle?) {
        //CrashLogger.instalar(this)
        //AdDebugLogger.init(this)
        //MediaLinkExtractor.init(this)
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_main)

        telaCheia = GerenciadorTelaCheia(this)
        telaCheia.ativar()

        inicializarComponentes()
        configurarWebView()
        configurarBotoesErro()
        configurarBackModerno()

        if (temInternet()) {
            webView.loadUrl(homeUrl)
        } else {
            mostrarErroSemRede()
        }
    }

    private fun inicializarComponentes() {
        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)
        fullscreenContainer = findViewById(R.id.fullscreenContainer)
        errorContainer = findViewById(R.id.errorContainer)
        splashContainer = findViewById(R.id.splashContainer)
        retryButton = findViewById(R.id.retryButton)
        homeButton = findViewById(R.id.homeButton)
    }

    private fun configurarWebView() {
    ConfiguradorWebView.configurar(webView)

    // 1) Inicializa playerClient PRIMEIRO
    playerClient = PlayerWebChromeClient(
        webView = webView,
        progressBar = progressBar,
        fullscreenContainer = fullscreenContainer,
        splashContainer = splashContainer,
        errorContainer = errorContainer
    )
    webView.webChromeClient = playerClient

    // 2) Só depois cria o WebViewClient com o callback
    webView.webViewClient = NavegadorWebClient(
        progressBar = progressBar,
        errorContainer = errorContainer,
        splashContainer = splashContainer,
        onNavigate = {
            if (::playerClient.isInitialized && playerClient.estaEmTelaCheia()) {
                playerClient.onHideCustomView()
            }
        }
    )

    webView.setDownloadListener { url, _, _, _, _ ->
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) { }
    }
}

    private fun configurarBotoesErro() {
        retryButton.setOnClickListener {
            if (temInternet()) {
                webView.loadUrl(homeUrl)
            } else {
                mostrarErroSemRede()
            }
        }

        homeButton.setOnClickListener {
            if (playerClient.estaEmTelaCheia()) {
                playerClient.onHideCustomView()
            }
            webView.loadUrl(homeUrl)
        }
    }

    private fun configurarBackModerno() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        try {
            onBackInvokedDispatcher.registerOnBackInvokedCallback(
                OnBackInvokedDispatcher.PRIORITY_DEFAULT
            ) { tratarVoltar() }
        } catch (_: Throwable) {
            // fallback silencioso — onBackPressed continua funcionando
        }
    }
}

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            tratarVoltar()
        }
    }

    private fun tratarVoltar() {
        when {
            playerClient.estaEmTelaCheia() -> playerClient.onHideCustomView()
            webView.canGoBack() -> webView.goBack()
            else -> finish()
        }
    }

    private fun temInternet(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun mostrarErroSemRede() {
        splashContainer.visibility = View.GONE
        progressBar.visibility = View.GONE
        webView.visibility = View.GONE
        errorContainer.visibility = View.VISIBLE
    }

    override fun onResume() {
        super.onResume()
        webView.onResume()
        telaCheia.ativar()
    }

    override fun onPause() {
        webView.onPause()
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus && !isFinishing && !isDestroyed) {
        telaCheia.ativar()
    }
}

    override fun onDestroy() {
        if (isFinishing) {
            webView.destroy()
        }
        super.onDestroy()
    }
}