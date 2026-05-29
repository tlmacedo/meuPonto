package br.com.tlmacedo.meuponto.util.logging

import android.util.Log
import br.com.tlmacedo.meuponto.BuildConfig
import timber.log.Timber
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

class AppFileLoggingTree(
    private val logDir: File,
    private val maxFileBytes: Long = DEFAULT_MAX_FILE_BYTES,
    private val maxRotatedFiles: Int = DEFAULT_MAX_ROTATED_FILES
) : Timber.Tree() {

    private val lock = Any()
    private val logFile: File get() = File(logDir, LOG_FILE_NAME)

    override fun isLoggable(tag: String?, priority: Int): Boolean =
        if (BuildConfig.DEBUG) {
            priority >= Log.DEBUG
        } else {
            priority >= Log.INFO
        }

    override fun log(priority: Int, tag: String?, message: String, t: Throwable?) {
        write(priority, tag, message, t)
    }

    internal fun write(priority: Int, tag: String?, message: String, t: Throwable?) {
        if (!isLoggable(tag, priority)) return
        synchronized(lock) {
            runCatching {
                logDir.mkdirs()
                rotateIfNeeded()
                logFile.appendText(formatLine(priority, tag, message, t))
            }
        }
    }

    private fun rotateIfNeeded() {
        val current = logFile
        if (!current.exists() || current.length() < maxFileBytes) return

        for (index in maxRotatedFiles downTo 1) {
            val source = File(logDir, if (index == 1) LOG_FILE_NAME else "app-${index - 1}.log")
            val target = File(logDir, "app-$index.log")
            if (!source.exists()) continue
            if (index == maxRotatedFiles) target.delete()
            source.renameTo(target)
        }
    }

    private fun formatLine(priority: Int, tag: String?, message: String, t: Throwable?): String {
        val timestamp = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
        val level = when (priority) {
            Log.VERBOSE -> "V"
            Log.DEBUG -> "D"
            Log.INFO -> "I"
            Log.WARN -> "W"
            Log.ERROR -> "E"
            Log.ASSERT -> "A"
            else -> priority.toString()
        }
        val safeTag = tag?.take(48).orEmpty()
        val throwable = t?.let { "\n${Log.getStackTraceString(it)}" }.orEmpty()
        return "$timestamp $level/$safeTag: ${sanitize(message)}$throwable\n"
    }

    private fun sanitize(value: String): String =
        value
            .replace(
                Regex("(?i)(tokenSync|access_token|refresh_token|password|senha)=\\S+"),
                "$1=<redacted>"
            )
            .replace(Regex("(?i)(content|file)://\\S+"), "<uri-redacted>")

    companion object {
        const val LOG_FILE_NAME = "app.log"
        const val DEFAULT_MAX_FILE_BYTES = 512L * 1024L
        const val DEFAULT_MAX_ROTATED_FILES = 2
    }
}

@Singleton
class AppLogCollector @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext context: android.content.Context
) {
    private val logDir = File(context.filesDir, "logs")

    fun collect(maxChars: Int = DEFAULT_MAX_CHARS): String {
        val logs = listOf(
            File(logDir, "app-2.log"),
            File(logDir, "app-1.log"),
            File(logDir, AppFileLoggingTree.LOG_FILE_NAME)
        )
            .filter { it.exists() && it.isFile }
            .joinToString(separator = "\n") { file ->
                runCatching { file.readText() }.getOrDefault("")
            }
            .trim()

        return logs.takeIf { it.isNotBlank() }
            ?.takeLast(maxChars)
            ?: "Nenhum log do aplicativo disponível."
    }

    companion object {
        const val DEFAULT_MAX_CHARS = 80_000
    }
}
