package com.shark.kty

import android.content.ContextWrapper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class HistoryStoreTest {
    private class FakeFilesContext(private val root: File) : ContextWrapper(null) {
        override fun getFilesDir(): File = root
    }

    @Test
    fun largeLog_headerAndTailMetadataParsedCorrectly() {
        val tempRoot = Files.createTempDirectory("shark-history-test").toFile()
        try {
            val ctx = FakeFilesContext(tempRoot)
            val created = HistoryStore.start(
                context = ctx,
                backendId = "cve_2026_98260",
                profileId = "k6_18_21_g3977f",
                managerId = "ksu.fina",
                manager = "FinaSU",
                displayName = "CVE-2026-98260",
                kernel = "6.18.21-android17-5-g3977fbeb3462-abogki563184321-4k",
                model = "V2505A",
            )
            repeat(2000) { idx ->
                HistoryStore.append("log line #$idx payload=0123456789abcdef0123456789abcdef0123456789abcdef")
            }
            HistoryStore.finish(success = true, exit = 0, durationMs = 4321L)

            assertTrue(created.length() > 120_000L)
            val entries = HistoryStore.list(ctx)
            assertEquals(1, entries.size)
            val entry = entries.single()
            assertEquals(created.name, entry.fileName)
            assertEquals("cve_2026_98260", entry.backendId)
            assertEquals("k6_18_21_g3977f", entry.profileId)
            assertEquals("ksu.fina", entry.managerId)
            assertEquals("FinaSU", entry.manager)
            assertEquals("CVE-2026-98260", entry.exploit)
            assertEquals("V2505A", entry.model)
            assertEquals("SUCCESS", entry.result)
            assertEquals(4321L, entry.durationMs)
            assertTrue(entry.startTime.isNotBlank())

            val full = HistoryStore.read(ctx, entry.fileName)
            assertTrue(full.contains("log line #0 "))
            assertTrue(full.contains("log line #1999 "))
            assertTrue(HistoryStore.delete(ctx, entry.fileName))
            assertTrue(HistoryStore.list(ctx).isEmpty())
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun pathTraversal_isRejected() {
        val tempRoot = Files.createTempDirectory("shark-history-traversal").toFile()
        try {
            val secret = File(tempRoot, "secret.txt").apply { writeText("top-secret") }
            val ctx = FakeFilesContext(tempRoot)
            assertEquals("", HistoryStore.read(ctx, "../secret.txt"))
            assertEquals("", HistoryStore.read(ctx, "sub/secret.txt"))
            assertFalse(HistoryStore.delete(ctx, "../secret.txt"))
            assertTrue(secret.isFile)
        } finally {
            tempRoot.deleteRecursively()
        }
    }

    @Test
    fun sameSecondStart_createsUniqueFiles() {
        val tempRoot = Files.createTempDirectory("shark-history-unique").toFile()
        try {
            val ctx = FakeFilesContext(tempRoot)
            val first = HistoryStore.start(
                ctx, "cve_2026_98260", "p1", "ksu", "KernelSU", "CVE-2026-98260", "6.12.58", "TEST",
            )
            HistoryStore.finish(success = true, exit = 0, durationMs = 100L)
            val second = HistoryStore.start(
                ctx, "cve_2026_98260", "p1", "ksu", "KernelSU", "CVE-2026-98260", "6.12.58", "TEST",
            )
            HistoryStore.finish(success = false, exit = 1, durationMs = 200L, error = "boom")
            assertFalse(first.name == second.name)
            assertEquals(2, HistoryStore.list(ctx).size)
        } finally {
            tempRoot.deleteRecursively()
        }
    }
}
