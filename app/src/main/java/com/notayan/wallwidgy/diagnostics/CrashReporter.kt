package com.notayan.wallwidgy.diagnostics

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import android.util.Log
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private const val TAG = "WallwidgyCrash"
private const val CRASH_DIR_NAME = "crash_logs"
private const val PREFS_NAME = "wallwidgy_diagnostics"
private const val KEY_UNSEEN_CRASH_FILE = "unseen_crash_file"
private const val MAX_STORED_CRASH_FILES = 12
private const val MAX_NON_FATAL_EVENTS = 40

data class CrashLogEntry(
    val file: File,
    val fileName: String,
    val timestampMillis: Long,
    val summary: String,
    val content: String
)

internal fun formatCrashReport(
    threadName: String,
    throwable: Throwable,
    timestampMillis: Long,
    appVersion: String,
    versionCode: Long,
    deviceInfo: String,
    nonFatalBreadcrumbs: List<String> = emptyList(),
    logcatTail: String? = null
): String {
    val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US)
    val stackTrace = StringWriter().also { sw ->
        PrintWriter(sw).use { pw -> throwable.printStackTrace(pw) }
    }.toString().trimEnd()

    return buildString {
        appendLine("Wallwidgy Crash Report")
        appendLine("======================")
        appendLine("Time: ${formatter.format(Date(timestampMillis))} ($timestampMillis)")
        appendLine("App: Wallwidgy $appVersion ($versionCode)")
        appendLine("Device: $deviceInfo")
        appendLine("Thread: $threadName")
        appendLine("Exception: ${throwable::class.java.name}: ${throwable.message ?: "(no message)"}")
        appendLine()
        appendLine("--- Stacktrace ---")
        appendLine(stackTrace)
        if (nonFatalBreadcrumbs.isNotEmpty()) {
            appendLine()
            appendLine("--- Recent Non-Fatal Diagnostics ---")
            nonFatalBreadcrumbs.forEach { appendLine(it) }
        }
        val cleanedLogcat = logcatTail?.trim().orEmpty()
        if (cleanedLogcat.isNotEmpty()) {
            appendLine()
            appendLine("--- Recent Process Logcat ---")
            appendLine(cleanedLogcat)
        }
    }
}

internal fun extractCrashHeadline(reportText: String): String {
    val lines = reportText.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
    val exceptionLine = lines.firstOrNull { it.startsWith("Exception:") }
        ?.removePrefix("Exception:")
        ?.trim()
    if (!exceptionLine.isNullOrEmpty()) return exceptionLine

    val causedBy = lines.firstOrNull { it.startsWith("Caused by:") }
    if (!causedBy.isNullOrEmpty()) return causedBy

    return lines.firstOrNull { !it.startsWith("=") && !it.startsWith("---") }
        ?: "Unexpected application crash"
}

internal fun pruneOldCrashFiles(crashDir: File, maxFiles: Int = MAX_STORED_CRASH_FILES) {
    if (!crashDir.exists() || !crashDir.isDirectory) return
    val files = crashDir.listFiles { file ->
        file.isFile && file.name.endsWith(".txt", ignoreCase = true)
    }?.sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
        ?: return

    if (files.size <= maxFiles) return
    files.drop(maxFiles).forEach { runCatching { it.delete() } }
}

internal fun readCrashLogEntries(crashDir: File): List<CrashLogEntry> {
    if (!crashDir.exists() || !crashDir.isDirectory) return emptyList()
    val files = crashDir.listFiles { file ->
        file.isFile && file.name.endsWith(".txt", ignoreCase = true)
    }?.sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
        ?: return emptyList()

    return files.mapNotNull { file ->
        runCatching {
            val text = file.readText(Charsets.UTF_8)
            CrashLogEntry(
                file = file,
                fileName = file.name,
                timestampMillis = file.lastModified(),
                summary = extractCrashHeadline(text),
                content = text
            )
        }.getOrNull()
    }
}

object CrashReporter {
    private val installed = AtomicBoolean(false)
    private val handlingUncaught = AtomicBoolean(false)
    private val eventLock = Any()
    private val nonFatalEvents = ArrayDeque<String>(MAX_NON_FATAL_EVENTS)

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var previousHandler: Thread.UncaughtExceptionHandler? = null

    fun install(context: Context) {
        val ctx = context.applicationContext ?: context
        appContext = ctx
        if (!installed.compareAndSet(false, true)) return

        previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            handleUncaughtException(ctx, thread, throwable)
        }
    }

    fun recordNonFatal(tag: String, throwable: Throwable, detail: String? = null) {
        val summary = throwable.message?.takeIf { it.isNotBlank() } ?: throwable::class.java.simpleName
        val header = if (detail.isNullOrBlank()) summary else "$detail: $summary"
        Log.e("$TAG/$tag", header, throwable)

        val formatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        val topFrame = throwable.stackTrace.firstOrNull()?.toString().orEmpty()
        val entry = buildString {
            append("[${formatter.format(Date())}] [$tag] ${throwable::class.java.simpleName}: $header")
            if (topFrame.isNotEmpty()) append(" @ $topFrame")
        }
        synchronized(eventLock) {
            if (nonFatalEvents.size >= MAX_NON_FATAL_EVENTS) {
                nonFatalEvents.removeFirst()
            }
            nonFatalEvents.addLast(entry)
        }
    }

    fun recordBreadcrumb(tag: String, message: String) {
        val formatter = SimpleDateFormat("HH:mm:ss.SSS", Locale.US)
        val entry = "[${formatter.format(Date())}] [$tag] $message"
        synchronized(eventLock) {
            if (nonFatalEvents.size >= MAX_NON_FATAL_EVENTS) {
                nonFatalEvents.removeFirst()
            }
            nonFatalEvents.addLast(entry)
        }
    }

    fun getRecentNonFatalEvents(): List<String> = synchronized(eventLock) {
        nonFatalEvents.toList()
    }

    fun listCrashReports(context: Context): List<CrashLogEntry> =
        readCrashLogEntries(crashDirectory(context))

    fun loadLatestCrashReport(context: Context): CrashLogEntry? =
        listCrashReports(context).firstOrNull()

    fun consumeUnseenCrash(context: Context): CrashLogEntry? {
        val ctx = context.applicationContext ?: context
        val prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val fileName = prefs.getString(KEY_UNSEEN_CRASH_FILE, null)?.takeIf { it.isNotBlank() }
            ?: return null
        prefs.edit().remove(KEY_UNSEEN_CRASH_FILE).apply()

        val target = File(crashDirectory(ctx), fileName)
        if (!target.exists() || !target.isFile) return null
        return runCatching {
            val text = target.readText(Charsets.UTF_8)
            CrashLogEntry(
                file = target,
                fileName = target.name,
                timestampMillis = target.lastModified(),
                summary = extractCrashHeadline(text),
                content = text
            )
        }.getOrNull()
    }

    fun clearCrashReports(context: Context): Int {
        val dir = crashDirectory(context)
        val prefs = (context.applicationContext ?: context)
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_UNSEEN_CRASH_FILE).apply()
        synchronized(eventLock) {
            nonFatalEvents.clear()
        }
        val files = dir.listFiles() ?: return 0
        var deleted = 0
        for (file in files) {
            if (file.isFile && runCatching { file.delete() }.getOrDefault(false)) {
                deleted++
            }
        }
        return deleted
    }

    suspend fun captureDiagnosticLogcat(
        context: Context,
        maxLines: Int = 600
    ): String = withContext(Dispatchers.IO) {
        val ctx = context.applicationContext ?: context
        val (versionName, versionCode) = resolveVersionInfo(ctx)
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS Z", Locale.US)
        val pid = Process.myPid()
        val logcatText = readLogcatTail(maxLines = maxLines, pid = pid, timeoutMs = 2500L)
        val events = getRecentNonFatalEvents()
        val latestCrash = loadLatestCrashReport(ctx)

        buildString {
            appendLine("Wallwidgy Diagnostic Logcat")
            appendLine("===========================")
            appendLine("Captured: ${formatter.format(Date())}")
            appendLine("App: Wallwidgy $versionName ($versionCode)")
            appendLine("Device: ${buildDeviceSummary()}")
            appendLine("Process ID: $pid")
            appendLine()
            if (events.isNotEmpty()) {
                appendLine("--- Session Diagnostics (${events.size}) ---")
                events.forEach { appendLine(it) }
                appendLine()
            }
            if (latestCrash != null) {
                val crashTime = formatter.format(Date(latestCrash.timestampMillis))
                appendLine("--- Latest Saved Crash ($crashTime) ---")
                appendLine(latestCrash.summary)
                appendLine("File: ${latestCrash.fileName}")
                appendLine()
            }
            appendLine("--- Logcat (last $maxLines lines) ---")
            if (logcatText.isBlank()) {
                appendLine("(No logcat lines returned by system for PID $pid)")
            } else {
                appendLine(logcatText.trimEnd())
            }
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String): Boolean {
        return runCatching {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
            true
        }.getOrDefault(false)
    }

    fun shareDiagnosticText(
        context: Context,
        fileName: String,
        title: String,
        content: String
    ): Boolean {
        return runCatching {
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
                .ifBlank { "wallwidgy-diagnostics.txt" }
            val exportDir = File(context.cacheDir, "diagnostics").apply { mkdirs() }
            val exportFile = File(exportDir, safeName)
            exportFile.writeText(content, Charsets.UTF_8)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                exportFile
            )
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, title).apply {
                if (context !is Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(chooser)
            true
        }.onFailure { t ->
            Log.e(TAG, "Failed to share diagnostic report", t)
        }.getOrDefault(false)
    }

    private fun handleUncaughtException(
        context: Context,
        thread: Thread,
        throwable: Throwable
    ) {
        if (handlingUncaught.compareAndSet(false, true)) {
            runCatching {
                val now = System.currentTimeMillis()
                val dir = crashDirectory(context).apply { mkdirs() }
                val fileName = "crash_$now.txt"
                val (versionName, versionCode) = resolveVersionInfo(context)
                val logcatTail = readLogcatTail(
                    maxLines = 220,
                    pid = Process.myPid(),
                    timeoutMs = 1100L
                )
                val report = formatCrashReport(
                    threadName = thread.name,
                    throwable = throwable,
                    timestampMillis = now,
                    appVersion = versionName,
                    versionCode = versionCode,
                    deviceInfo = buildDeviceSummary(),
                    nonFatalBreadcrumbs = getRecentNonFatalEvents(),
                    logcatTail = logcatTail
                )
                File(dir, fileName).writeText(report, Charsets.UTF_8)
                pruneOldCrashFiles(dir, MAX_STORED_CRASH_FILES)
                context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_UNSEEN_CRASH_FILE, fileName)
                    .commit()
            }
        }
        val prev = previousHandler
        if (prev != null) {
            prev.uncaughtException(thread, throwable)
        } else {
            Process.killProcess(Process.myPid())
            kotlin.system.exitProcess(10)
        }
    }

    private fun crashDirectory(context: Context): File =
        File((context.applicationContext ?: context).filesDir, CRASH_DIR_NAME)

    private fun buildDeviceSummary(): String =
        "${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE}, API ${Build.VERSION.SDK_INT}, ABIs=${Build.SUPPORTED_ABIS.joinToString(",")})"

    private fun resolveVersionInfo(context: Context): Pair<String, Long> {
        return runCatching {
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            val code = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                info.longVersionCode
            } else {
                @Suppress("DEPRECATION")
                info.versionCode.toLong()
            }
            (info.versionName ?: "unknown") to code
        }.getOrDefault("unknown" to 0L)
    }

    private fun readLogcatTail(maxLines: Int, pid: Int, timeoutMs: Long): String {
        val primary = execLogcat(
            listOf("logcat", "-d", "-v", "threadtime", "-t", maxLines.toString(), "--pid=$pid"),
            timeoutMs
        )
        if (!primary.isNullOrBlank()) return primary

        val fallback = execLogcat(
            listOf("logcat", "-d", "-v", "time", "-t", maxLines.toString()),
            timeoutMs
        )
        return fallback.orEmpty()
    }

    private fun execLogcat(command: List<String>, timeoutMs: Long): String? {
        return runCatching {
            val process = ProcessBuilder(command)
                .redirectErrorStream(true)
                .start()
            val output = process.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(4096)
                while (true) {
                    val read = reader.read(buf)
                    if (read <= 0) break
                    sb.append(buf, 0, read)
                    if (sb.length > 262_144) break
                }
                sb.toString()
            }
            val exited = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS)
            if (!exited) {
                process.destroyForcibly()
            }
            output.takeIf { it.isNotBlank() }
        }.getOrNull()
    }
}
