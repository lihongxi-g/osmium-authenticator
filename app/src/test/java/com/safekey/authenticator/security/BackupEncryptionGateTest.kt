package com.safekey.authenticator.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The settings gate must answer with the same heap budget the export uses.
 * These tests pass the heap cap explicitly, so they do not depend on how much
 * memory the test JVM happens to have.
 */
class BackupEncryptionGateTest {

    private val mib = 1024L * 1024L

    @Test
    fun `a 256 MiB heap can write High`() {
        // Typical 8 GB phone: Android reports ~7.5 GiB of RAM but caps the app
        // heap at 256 MiB. High needs ~134 MiB + payload, which fits.
        val heap = 256 * mib
        assertTrue(BackupEncryptionGate.isSupported(BackupEncryptionLevel.HIGH, false, heap))
        assertTrue(BackupEncryptionGate.isSupported(BackupEncryptionLevel.MEDIUM, false, heap))
        assertEquals(
            BackupEncryptionLevel.HIGH,
            BackupEncryptionGate.highestSupported(false, heap)
        )
    }

    @Test
    fun `a 128 MiB heap stops at Medium`() {
        val heap = 128 * mib
        assertFalse(BackupEncryptionGate.isSupported(BackupEncryptionLevel.HIGH, false, heap))
        assertTrue(BackupEncryptionGate.isSupported(BackupEncryptionLevel.MEDIUM, false, heap))
        assertEquals(
            BackupEncryptionLevel.MEDIUM,
            BackupEncryptionGate.highestSupported(false, heap)
        )
        assertEquals(
            BackupEncryptionLevel.MEDIUM,
            BackupEncryptionGate.clamp(BackupEncryptionLevel.HIGH, false, heap)
        )
    }

    @Test
    fun `a 64 MiB heap only allows Standard`() {
        val heap = 64 * mib
        assertFalse(BackupEncryptionGate.isSupported(BackupEncryptionLevel.MEDIUM, false, heap))
        assertEquals(
            BackupEncryptionLevel.STANDARD,
            BackupEncryptionGate.highestSupported(false, heap)
        )
    }

    @Test
    fun `the gate never offers a level the crypto path refuses`() {
        val heaps = listOf(48L, 64, 96, 128, 160, 192, 256, 384, 512)
        for (heapMib in heaps) {
            val heap = heapMib * mib
            for (level in BackupEncryptionLevel.entries) {
                val offered = BackupEncryptionGate.isSupported(level, false, heap)
                val writable = Argon2HeapBudget.fits(level.memoryKib, 0, heap)
                assertFalse(
                    "gate offered $level on a $heapMib MiB heap that cannot run it",
                    offered && !writable
                )
            }
        }
    }

    @Test
    fun `developer override bypasses the heap gate`() {
        val tinyHeap = 48 * mib
        assertTrue(BackupEncryptionGate.isSupported(BackupEncryptionLevel.HIGH, true, tinyHeap))
        assertEquals(
            BackupEncryptionLevel.HIGH,
            BackupEncryptionGate.highestSupported(true, tinyHeap)
        )
    }

    @Test
    fun `budget is eighty percent of the heap cap`() {
        assertEquals(2048 * mib, Argon2HeapBudget.usableBytes(2560 * mib))
        assertEquals(0, Argon2HeapBudget.usableBytes(0))
    }

    @Test
    fun `matrix overhead matches the argon2 block layout`() {
        // 64 MiB of Argon2 memory is 65536 KiB blocks, ~1.05 bytes per byte.
        assertEquals(70_464_307L, Argon2HeapBudget.matrixBytes(64 * 1024))
        assertEquals(140_928_614L, Argon2HeapBudget.matrixBytes(128 * 1024))
    }
}
