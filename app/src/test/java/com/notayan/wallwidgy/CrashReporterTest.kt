package com.notayan.wallwidgy

import com.notayan.wallwidgy.diagnostics.extractCrashHeadline
import com.notayan.wallwidgy.diagnostics.formatCrashReport
import com.notayan.wallwidgy.diagnostics.pruneOldCrashFiles
import com.notayan.wallwidgy.diagnostics.readCrashLogEntries
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class CrashReporterTest {

    @Test
    fun formatCrashReportIncludesMetadataStacktraceAndCausedBy() {
        val rootCause = IllegalStateException("no caller found on the stack")
        val topException = ExceptionInInitializerError(rootCause)

        val report = formatCrashReport(
            threadName = "DefaultDispatcher-worker-1",
            throwable = topException,
            timestampMillis = 1_797_588_144_190L,
            appVersion = "1.6",
            versionCode = 6L,
            deviceInfo = "Google Pixel 9 (Android 15, API 35)",
            nonFatalBreadcrumbs = listOf("[12:00:00.000] [SearchEngine] retry fallback"),
            logcatTail = "01-01 12:00:00.000 I/Wallwidgy: sample line"
        )

        assertTrue(report.contains("Wallwidgy 1.6 (6)"))
        assertTrue(report.contains("Thread: DefaultDispatcher-worker-1"))
        assertTrue(report.contains("Exception: java.lang.ExceptionInInitializerError"))
        assertTrue(report.contains("Caused by: java.lang.IllegalStateException: no caller found on the stack"))
        assertTrue(report.contains("--- Recent Non-Fatal Diagnostics ---"))
        assertTrue(report.contains("[SearchEngine] retry fallback"))
        assertTrue(report.contains("--- Recent Process Logcat ---"))
        assertTrue(report.contains("sample line"))
    }

    @Test
    fun extractCrashHeadlinePrefersExceptionLine() {
        val report = """
            Wallwidgy Crash Report
            ======================
            Time: 2026-12-18 12:00:00.000 +0000
            Exception: java.lang.RuntimeException: Failed to create WorkDatabase

            --- Stacktrace ---
            java.lang.RuntimeException: Failed to create WorkDatabase
        """.trimIndent()

        assertEquals(
            "java.lang.RuntimeException: Failed to create WorkDatabase",
            extractCrashHeadline(report)
        )
    }

    @Test
    fun pruneAndReadCrashLogsKeepNewestFirst() {
        val tempDir = Files.createTempDirectory("wallwidgy_crash_test").toFile()
        try {
            for (i in 1..6) {
                val file = File(tempDir, "crash_00$i.txt")
                file.writeText(
                    """
                        Wallwidgy Crash Report
                        Exception: java.lang.IllegalStateException: crash #$i
                    """.trimIndent(),
                    Charsets.UTF_8
                )
                file.setLastModified(1_000L * i)
            }

            pruneOldCrashFiles(tempDir, maxFiles = 3)
            val entries = readCrashLogEntries(tempDir)

            assertEquals(3, entries.size)
            assertEquals("crash_006.txt", entries[0].fileName)
            assertEquals("java.lang.IllegalStateException: crash #6", entries[0].summary)
            assertEquals("crash_005.txt", entries[1].fileName)
            assertEquals("crash_004.txt", entries[2].fileName)
            assertFalse(File(tempDir, "crash_001.txt").exists())
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun r8KeepRulesProtectReflectiveDependencies() {
        val rulesFile = listOf(
            File("src/main/keepRules/rules.keep"),
            File("app/src/main/keepRules/rules.keep")
        ).firstOrNull { it.exists() }
        requireNotNull(rulesFile) { "Expected src/main/keepRules/rules.keep to exist" }

        val content = rulesFile.readText(Charsets.UTF_8)
        assertTrue(content.contains("SourceFile,LineNumberTable"))
        assertTrue(content.contains("androidx.work.impl.WorkDatabase_Impl"))
        assertTrue(content.contains("androidx.room.RoomDatabase"))
        assertTrue(content.contains("androidx.work.impl.workers.**"))
        assertTrue(content.contains("com.notayan.wallwidgy.worker.**"))
        assertTrue(content.contains("com.notayan.wallwidgy.auth.**"))
        assertTrue(content.contains("com.notayan.wallwidgy.data.**"))

        val normalRulesFile = listOf(
            File("src/normal/keepRules/mediapipe.keep"),
            File("app/src/normal/keepRules/mediapipe.keep")
        ).firstOrNull { it.exists() }
        requireNotNull(normalRulesFile) { "Expected src/normal/keepRules/mediapipe.keep to exist" }

        val normalContent = normalRulesFile.readText(Charsets.UTF_8)
        assertTrue(normalContent.contains("com.google.mediapipe.**"))
        assertTrue(normalContent.contains("com.google.common.flogger.**"))
        assertTrue(normalContent.contains("com.google.protobuf.GeneratedMessageLite"))
        assertTrue(normalContent.contains("com.google.protobuf.ExtensionRegistryLite"))
    }
}
