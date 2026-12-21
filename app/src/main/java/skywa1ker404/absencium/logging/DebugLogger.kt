package skywa1ker404.absencium.logging

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.util.Log
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Centralized file logger.
 *
 * Every entry is appended to `debug.log` immediately (open, append, close), so the
 * file is current even if the process dies right after a write. The file lives in the
 * app-specific external files directory:
 *
 *     Android/data/skywa1ker404.absencium/files/debug.log
 *
 * If external storage is unavailable the logger falls back to the app's internal files
 * directory and records that fact in the log header.
 *
 * Captured automatically once [init] has run:
 *  - unhandled exceptions on any thread (written before the process terminates)
 *  - activity lifecycle events
 *
 * The logger never throws. A failure to write is reported to Logcat only.
 */
object DebugLogger {

    const val LOG_FILE_NAME = "debug.log"
    private const val ROLLED_FILE_NAME = "debug.log.1"
    private const val MAX_LOG_BYTES = 2L * 1024L * 1024L
    private const val TAG = "AbsenciumLog"

    private val lock = Any()
    private val timestampFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)

    /**
     * File writes happen on this one background thread, in the order they were logged, so logging
     * never blocks the UI thread. A crash entry is the exception: it waits until it is on disk.
     */
    private val writer = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "debug-log-writer").apply { isDaemon = true }
    }

    @Volatile
    private var logFile: File? = null

    @Volatile
    private var initialized = false

    /** Absolute path of the active log file, or null before [init]. */
    val logFilePath: String?
        get() = logFile?.absolutePath

    /** The last [maxLines] lines of the log file, for the Test Lab. */
    fun readTail(maxLines: Int = 120): String {
        val file = logFile ?: return "(logger not initialised)"
        flush()
        return synchronized(lock) {
            try {
                file.readLines().takeLast(maxLines).joinToString("\n")
            } catch (e: Exception) {
                "Could not read the log: ${e.message ?: e.javaClass.simpleName}"
            }
        }
    }

    fun init(application: Application) {
        synchronized(lock) {
            if (initialized) return
            val externalDir = application.getExternalFilesDir(null)
            val directory = externalDir ?: application.filesDir
            directory.mkdirs()
            val file = File(directory, LOG_FILE_NAME)
            rollIfTooLarge(file)
            logFile = file
            initialized = true
            if (externalDir == null) {
                writeLine(
                    timestampFormat.synchronizedFormat(Date()),
                    Thread.currentThread().name,
                    "WARN",
                    TAG,
                    "External files directory unavailable, logging to internal storage instead: ${file.absolutePath}",
                    null,
                )
            }
        }
        writeSessionHeader(application)
        installCrashHandler()
        application.registerActivityLifecycleCallbacks(LifecycleLogger)
        logPreviousExit(application)
    }

    /**
     * Writes how the last run of the app ended. The crash handler above only sees crashes in Kotlin or Java code; a native crash, a
     * kill for memory, a stuck screen (ANR) or a signal ends the app with no line in this log, so Android is asked instead (Android 11 and newer).
     */
    private fun logPreviousExit(application: Application) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        try {
            val prefs = application.getSharedPreferences("debug_log", Context.MODE_PRIVATE)
            val seen = prefs.getLong("last_exit_logged", 0L)
            val manager = application.getSystemService(android.app.ActivityManager::class.java) ?: return
            val exits = manager.getHistoricalProcessExitReasons(application.packageName, 0, 5).filter { it.timestamp > seen }
            exits.sortedBy { it.timestamp }.forEach { info ->
                val reason = when (info.reason) {
                    android.app.ApplicationExitInfo.REASON_CRASH -> "CRASH (Java or Kotlin)"
                    android.app.ApplicationExitInfo.REASON_CRASH_NATIVE -> "NATIVE CRASH"
                    android.app.ApplicationExitInfo.REASON_ANR -> "ANR (not responding)"
                    android.app.ApplicationExitInfo.REASON_LOW_MEMORY -> "KILLED FOR MEMORY"
                    android.app.ApplicationExitInfo.REASON_SIGNALED -> "SIGNALED"
                    android.app.ApplicationExitInfo.REASON_EXIT_SELF -> "EXITED BY ITSELF"
                    android.app.ApplicationExitInfo.REASON_USER_REQUESTED -> "STOPPED BY THE USER"
                    android.app.ApplicationExitInfo.REASON_USER_STOPPED -> "STOPPED BY THE USER (settings)"
                    android.app.ApplicationExitInfo.REASON_DEPENDENCY_DIED -> "DEPENDENCY DIED"
                    android.app.ApplicationExitInfo.REASON_PERMISSION_CHANGE -> "PERMISSION CHANGED"
                    android.app.ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "EXCESSIVE RESOURCE USE"
                    android.app.ApplicationExitInfo.REASON_INITIALIZATION_FAILURE -> "INITIALIZATION FAILURE"
                    android.app.ApplicationExitInfo.REASON_OTHER -> "OTHER"
                    else -> "UNKNOWN (${info.reason})"
                }
                w(
                    "Exit",
                    "Previous run ended: $reason at ${timestampFormat.synchronizedFormat(Date(info.timestamp))}, " +
                        "status ${info.status}, importance ${info.importance}, ${info.description.orEmpty()}",
                )
                if (info.reason == android.app.ApplicationExitInfo.REASON_CRASH_NATIVE || info.reason == android.app.ApplicationExitInfo.REASON_ANR) {
                    nativeTraceSummary(info)?.let { w("Exit", "Trace: $it") }
                }
            }
            exits.maxOfOrNull { it.timestamp }?.let { prefs.edit().putLong("last_exit_logged", it).apply() }
        } catch (e: Exception) {
            w("Exit", "Could not read how the last run ended", e)
        }
    }

    /**
     * Android keeps the tombstone (native crash) or the thread dump (ANR) of the last run. It is a binary file, so only the readable
     * words in it are kept (the signal, the library and the function names), enough to see where a native crash happened.
     */
    private fun nativeTraceSummary(info: android.app.ApplicationExitInfo): String? = try {
        val bytes = info.traceInputStream?.use { it.readBytes() } ?: return null
        val out = StringBuilder()
        val word = StringBuilder()
        fun flush() {
            if (word.length >= 6) out.append(word).append(" | ")
            word.setLength(0)
        }
        for (b in bytes) {
            val c = b.toInt() and 0xFF
            if (c in 0x20..0x7E) word.append(c.toChar()) else flush()
            if (out.length > 3500) break
        }
        flush()
        out.toString().take(3500).ifBlank { null }
    } catch (e: Exception) {
        null
    }

    fun d(tag: String, message: String, throwable: Throwable? = null) = log("DEBUG", tag, message, throwable)

    fun i(tag: String, message: String, throwable: Throwable? = null) = log("INFO", tag, message, throwable)

    fun w(tag: String, message: String, throwable: Throwable? = null) = log("WARN", tag, message, throwable)

    fun e(tag: String, message: String, throwable: Throwable? = null) = log("ERROR", tag, message, throwable)

    fun lifecycle(message: String) = log("LIFECYCLE", "Lifecycle", message, null)

    private fun log(level: String, tag: String, message: String, throwable: Throwable?) {
        when (level) {
            "DEBUG" -> Log.d(tag, message, throwable)
            "INFO", "LIFECYCLE" -> Log.i(tag, message, throwable)
            "WARN" -> Log.w(tag, message, throwable)
            else -> Log.e(tag, message, throwable)
        }
        // The time and thread are taken here, on the caller, so the entry shows where it came from.
        val timestamp = timestampFormat.synchronizedFormat(Date())
        val threadName = Thread.currentThread().name
        val task = Runnable { synchronized(lock) { writeLine(timestamp, threadName, level, tag, message, throwable) } }
        try {
            if (level == "FATAL") {
                writer.submit(task).get(2, TimeUnit.SECONDS)
            } else {
                writer.execute(task)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Could not queue a log entry", t)
        }
    }

    /** Waits (briefly) until everything logged so far is on disk. */
    private fun flush() {
        try {
            writer.submit {}.get(500, TimeUnit.MILLISECONDS)
        } catch (ignored: Throwable) {
            // A slow disk must not stall the caller.
        }
    }

    private fun SimpleDateFormat.synchronizedFormat(date: Date): String = synchronized(this) { format(date) }

    /** Must be called while holding [lock], or during init before the logger is shared. */
    private fun writeLine(
        timestamp: String,
        threadName: String,
        level: String,
        tag: String,
        message: String,
        throwable: Throwable?,
    ) {
        val file = logFile ?: return
        try {
            val text = buildString {
                append(timestamp)
                append(' ')
                append(level)
                append(" [")
                append(threadName)
                append("] ")
                append(tag)
                append(": ")
                append(message)
                append('\n')
                if (throwable != null) {
                    append(Log.getStackTraceString(throwable))
                    append('\n')
                }
            }
            file.appendText(text, Charsets.UTF_8)
        } catch (t: Throwable) {
            Log.e(TAG, "Could not write to ${file.absolutePath}", t)
        }
    }

    private fun rollIfTooLarge(file: File) {
        try {
            if (file.exists() && file.length() > MAX_LOG_BYTES) {
                val rolled = File(file.parentFile, ROLLED_FILE_NAME)
                if (rolled.exists()) rolled.delete()
                file.renameTo(rolled)
            }
        } catch (t: Throwable) {
            Log.e(TAG, "Could not roll log file", t)
        }
    }

    private fun writeSessionHeader(application: Application) {
        val versionName = try {
            application.packageManager.getPackageInfo(application.packageName, 0).versionName
        } catch (t: Throwable) {
            "unknown"
        }
        log("INFO", TAG, "================ NEW SESSION ================", null)
        log(
            "INFO",
            TAG,
            "app=${application.packageName} version=$versionName " +
                "device=${Build.MANUFACTURER} ${Build.MODEL} android=${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            null,
        )
        log("INFO", TAG, "log file: ${logFilePath}", null)
    }

    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                log("FATAL", "UncaughtException", "Unhandled exception in thread \"${thread.name}\"", throwable)
            } catch (ignored: Throwable) {
                // The crash handler must never throw.
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    private object LifecycleLogger : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) =
            DebugLogger.lifecycle("${activity.javaClass.simpleName} created (restoredState=${savedInstanceState != null})")

        override fun onActivityStarted(activity: Activity) =
            DebugLogger.lifecycle("${activity.javaClass.simpleName} started")

        override fun onActivityResumed(activity: Activity) =
            DebugLogger.lifecycle("${activity.javaClass.simpleName} resumed")

        override fun onActivityPaused(activity: Activity) =
            DebugLogger.lifecycle("${activity.javaClass.simpleName} paused")

        override fun onActivityStopped(activity: Activity) =
            DebugLogger.lifecycle("${activity.javaClass.simpleName} stopped")

        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) =
            DebugLogger.lifecycle("${activity.javaClass.simpleName} saveInstanceState")

        override fun onActivityDestroyed(activity: Activity) =
            DebugLogger.lifecycle("${activity.javaClass.simpleName} destroyed (finishing=${activity.isFinishing})")
    }
}
