package app.webview

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MediaLinkExtractor {

    private var context: Context? = null
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val entries = StringBuilder()
    private val seenUrls = mutableSetOf<String>()
    private val seenSegmentPrefixes = mutableSetOf<String>()
    private var lastSaveTime = 0L
    private val fileName = "media_links.txt"

    // Extensões reais de mídia + legendas
    private val REAL_MEDIA_EXTENSIONS = listOf(
        ".m3u8", ".mpd",
        ".mp4", ".m4v", ".webm", ".mkv", ".avi", ".mov", ".flv", ".3gp", ".ogv",
        ".mp3", ".m4a", ".aac", ".ogg", ".wav", ".flac", ".opus",
        ".vtt", ".srt", ".ass", ".ssa"
    )

    // Extensões falsas usadas para disfarçar segmentos
    private val FAKE_EXTENSIONS = listOf(
        ".html", ".htm", ".js", ".css", ".woff", ".woff2", ".txt",
        ".json", ".xml", ".png", ".jpg", ".gif", ".svg", ".php"
    )

    // Nomes de manifest HLS/DASH (mesmo que a extensão seja falsa)
    private val MANIFEST_NAMES = listOf(
        "master.txt", "playlist.txt", "index.txt", "chunklist.txt", "manifest.txt",
        "master.m3u8", "playlist.m3u8", "index.m3u8"
    )

    // Paths que indicam mídia nesse site e em padrões HLS/DASH em geral
    private val MEDIA_PATH_HINTS = listOf(
        "/cdn/hls/", "/cdn/dash/", "/cdn/vod/",
        "/hls/", "/dash/", "/vod/",
        "/video/", "/audio/", "/subtitle/", "/subtitles/",
        "/cdn/down/", "/media/", "/midia/", "/playlist/", "/manifest/",
        "/segments/", "/chunks/"
    )

    fun init(ctx: Context) {
        context = ctx.applicationContext
    }

    fun isMediaUrl(url: String): Boolean {
        val lower = url.lowercase()
        val path = lower.substringBefore('?').substringBefore('#')

        // Segmentos HLS/DASH padrão: skip (o .m3u8 já é capturado)
        if (path.endsWith(".ts") || path.endsWith(".m4s") || path.endsWith(".key")) return false

        // Extensão real de mídia/legenda
        if (REAL_MEDIA_EXTENSIONS.any { path.endsWith(it) }) return true

        // Manifest com nome específico (master.txt, playlist.txt, etc.)
        if (MANIFEST_NAMES.any { path.endsWith(it) }) return true

        // Paths específicos do site (m3 tokens, cdn/hls, cdn/dash)
        if (path.startsWith("/m3/") ||
            path.contains("/cdn/hls/") ||
            path.contains("/cdn/dash/")
        ) return true

        // Segmento disfarçado: path de mídia + extensão falsa
        if (MEDIA_PATH_HINTS.any { path.contains(it) } &&
            FAKE_EXTENSIONS.any { path.endsWith(it) }
        ) return true

        return false
    }

    private fun isSegment(url: String): Boolean {
        val path = url.lowercase().substringBefore('?').substringBefore('#')

        // Legendas e manifests não são segmentos
        if (path.endsWith(".vtt") || path.endsWith(".srt")) return false
        if (MANIFEST_NAMES.any { path.endsWith(it) }) return false
        if (path.endsWith(".m3u8") || path.endsWith(".mpd")) return false

        // É segmento se está em path de mídia com extensão falsa
        return MEDIA_PATH_HINTS.any { path.contains(it) } &&
                FAKE_EXTENSIONS.any { path.endsWith(it) }
    }

    // Agrupa segmentos pelo diretório (ignora host e nome do arquivo)
    private fun segmentDedupeKey(url: String): String {
        val path = url.lowercase().substringBefore('?').substringBefore('#')
        val lastSlash = path.lastIndexOf('/')
        return if (lastSlash > 0) path.substring(0, lastSlash) else path
    }

    @Synchronized
    fun log(url: String, pageUrl: String? = null) {
        if (!isMediaUrl(url)) return
        if (!seenUrls.add(url)) return

        val ts = timeFormat.format(Date())

        if (isSegment(url)) {
            val key = segmentDedupeKey(url)
            if (!seenSegmentPrefixes.add(key)) {
                // Já logamos um segmento desse diretório — pula para não poluir
                return
            }
            entries.append("[$ts] [SEGMENTO] $url\n")
        } else {
            entries.append("[$ts] $url\n")
        }

        if (!pageUrl.isNullOrEmpty()) {
            entries.append("         (pagina: $pageUrl)\n")
        }

        val now = System.currentTimeMillis()
        if (now - lastSaveTime >= 2000) {
            lastSaveTime = now
            save()
        }
    }

    @Synchronized
    fun save() {
        val ctx = context ?: return
        val content = entries.toString()
        if (content.isEmpty()) return

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ctx.contentResolver.delete(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                    arrayOf(fileName)
                )
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                val uri = ctx.contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
                )
                uri?.let {
                    ctx.contentResolver.openOutputStream(it)?.use { os ->
                        os.write(content.toByteArray())
                    }
                }
            }
        } catch (_: Throwable) { }

        try {
            ctx.getExternalFilesDir(null)?.let { dir ->
                File(dir, fileName).writeText(content)
            }
        } catch (_: Throwable) { }
    }

    @Synchronized
    fun clear() {
        entries.setLength(0)
        seenUrls.clear()
        seenSegmentPrefixes.clear()
        lastSaveTime = 0L
    }

    fun total(): Int = seenUrls.size
}