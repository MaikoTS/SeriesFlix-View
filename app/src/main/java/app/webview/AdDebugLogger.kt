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

object AdDebugLogger {

    private var context: Context? = null
    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.US)
    private val entries = StringBuilder()
    private var lastSaveTime = 0L

    fun init(ctx: Context) {
        context = ctx.applicationContext
    }

    @Synchronized
    fun log(url: String, kind: String) {
        val ts = timeFormat.format(Date())
        entries.append("[$ts] $kind  $url\n")

        // salva a cada 2 segundos, no máximo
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

        // 1) MediaStore → pasta Download (visível no gerenciador)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ctx.contentResolver.delete(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                    "${MediaStore.MediaColumns.DISPLAY_NAME} = ?",
                    arrayOf("adblock_log.txt")
                )
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, "adblock_log.txt")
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

        // 2) fallback: external files dir
        try {
            ctx.getExternalFilesDir(null)?.let { dir ->
                File(dir, "adblock_log.txt").writeText(content)
            }
        } catch (_: Throwable) { }
    }
}