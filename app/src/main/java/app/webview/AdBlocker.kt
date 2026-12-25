package app.webview

import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream

object AdBlocker {

    // Hosts descobertos no log + rede geral de ads
    private val AD_HOSTS = setOf(
        // ── Descobertos no seu log ──
        "srv224.com",
        "absdom.com",
        "acscdn.com",
        "yamaexchange.com",
        "usrpubtrck.com",
        "servetraff.com",
        "whos.amung.us",          // contador de visitas (opcional)
        
        "s0.2mdn.net",
        "adtrafficquality.google",

        // ── Google ──
        "doubleclick.net", "googlesyndication.com", "googleadservices.com",
        "google-analytics.com", "googletagmanager.com", "googletagservices.com",
        "adservice.google.com",

        // ── Popup / popunder ──
        "popads.net", "propellerads.com", "popcash.net", "clickadu.com",
        "hilltopads.net", "adsterra.com", "adcash.com",

        // ── Native ads ──
        "taboola.com", "outbrain.com", "mgid.com", "revcontent.com", "zergnet.com",

        // ── Programmatic ──
        "adnxs.com", "pubmatic.com", "rubiconproject.com", "criteo.com",
        "criteo.net", "openx.net", "indexww.com", "33across.com", "bidswitch.net",

        // ── Vídeo ──
        "spotxchange.com", "springserve.com", "tremorhub.com", "tremorvideo.com",
        "teads.tv", "innovid.com", "undertone.com",

        // ── Trackers ──
        "hotjar.com", "mixpanel.com", "amplitude.com", "segment.com",
        "segment.io", "connect.facebook.net",

        // ── Apostas (caso apareçam direto) ──
        "chillbet.com", "betano.com", "bet365.com", "pixbet.com",
        "sportingbet.com", "superbet.com", "blaze.com", "1xbet.com",
        "betfair.com", "parimatch.com", "melbet.com", "pinnacle.com"
    )

    // Substrings no HOST
    private val AD_HOST_PATTERNS = listOf(
        "chillbet", "betano", "pixbet", "sportingbet", "superbet", "1xbet",
        "doubleclick", "googlesyndication", "googleads",
        "adsystem", "adserver", "popads", "popcash", "popunder",
        "clickads", "adclick", "adservice", "adframe", "adsterra",
        "hilltopads", "clickadu", "propellerads", "srv224", "absdom",
        "acscdn", "yamaexchange", "usrpubtrck", "servetraff",
        "2mdn.net", "adtrafficquality"
    )

    // Substrings na URL/path (pega chillbet no nome do arquivo mesmo com CDN diferente)
    private val AD_URL_PATTERNS = listOf(
        "/ads/", "/ad/", "/advert", "/banner", "/popup", "/popunder",
        "/interstitial", "/prebid", "/adsense", "/adserver",
        "/googleads", "/doubleclick",
        "chillbet", "betano", "pixbet", "sportingbet", "superbet",
        "rteam_native_notify.js",   // script de notify dentro do player plenoflu
        "aclib.js",                 // acscdn popunder
        "suv5.js",                  // acscdn popunder
        "servetraff",               // script de ads
        "yamaexchange"              // script de popunder
    )

    fun isAdRequest(request: WebResourceRequest): Boolean {
        val url = request.url.toString().lowercase()
        val host = request.url.host?.lowercase() ?: return false

        // 1) Host exato ou subdomínio
        if (AD_HOSTS.any { host == it || host.endsWith(".$it") }) return true

        // 2) Padrão no host
        if (AD_HOST_PATTERNS.any { host.contains(it) }) return true

        // 3) Prefixos comuns de ads/trackers
        if (host.startsWith("ads.") || host.startsWith("ad.") ||
            host.startsWith("banner.") || host.startsWith("promo.") ||
            host.startsWith("sponsor.") || host.startsWith("track.") ||
            host.startsWith("pixel.") || host.startsWith("analytics.")
        ) return true

        // 4) Padrão no path/URL (ex.: chillbet_jet_500x200.gif)
        if (AD_URL_PATTERNS.any { url.contains(it) }) return true

        return false
    }

    fun emptyResponse(): WebResourceResponse {
        return WebResourceResponse(
            "text/plain", "utf-8", 200, "OK",
            mapOf("Cache-Control" to "no-store"),
            ByteArrayInputStream(ByteArray(0))
        )
    }
}