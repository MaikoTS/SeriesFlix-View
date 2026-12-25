package app

import android.content.Context
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CrashLogger {

    fun instalar(context: Context) {
        val appContext = context.applicationContext
        val anterior = Thread.getDefaultUncaughtExceptionHandler()

        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val trace = try {
                val sw = StringWriter()
                throwable.printStackTrace(PrintWriter(sw))
                sw.toString()
            } catch (_: Throwable) {
                throwable.toString()
            }

            val ts = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US)
                .format(Date())
            val nome = "crash_$ts.txt"

            // Tenta gravar em 3 lugares, na ordem do mais acessível pro menos
            val alvos = listOfNotNull(
                // 1) /sdcard/SeriesFlixCrash/ — mais fácil de abrir no gerenciador
                try {
                    val dir = File("/sdcard/SeriesFlixCrash")
                    if (dir.exists() || dir.mkdirs()) File(dir, nome) else null
                } catch (_: Throwable) { null },

                // 2) external files dir do app
                try {
                    appContext.getExternalFilesDir(null)?.let { File(it, nome) }
                } catch (_: Throwable) { null },

                // 3) internal files dir
                try {
                    File(appContext.filesDir, nome)
                } catch (_: Throwable) { null }
            )

            for (alvo in alvos) {
                try {
                    alvo.writeText(trace)
                    android.util.Log.e("SeriesFlixCrash", "gravado em ${alvo.absolutePath}")
                } catch (_: Throwable) { }
            }

            anterior?.uncaughtException(thread, throwable)
        }
    }
}