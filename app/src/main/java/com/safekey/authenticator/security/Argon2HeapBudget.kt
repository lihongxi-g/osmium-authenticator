package com.safekey.authenticator.security

/**
 * Heap arithmetic shared by [BackupEncryptionGate] and [VaultCrypto].
 *
 * BouncyCastle's Argon2 keeps its whole block matrix on the Java heap, and
 * Android caps that heap per app (typically 128-512 MiB) independently of the
 * phone's total RAM. The settings gate and the actual KDF call therefore have
 * to use the same budget: otherwise the UI offers a level that the write path
 * refuses, or refuses one that would have worked.
 */
object Argon2HeapBudget {

    /**
     * Share of the JVM heap cap one Argon2 run may claim. The remaining 20%
     * stays available for the rest of the app while the export runs.
     */
    private const val HEAP_SHARE = 8 // tenths

    /** Each 1 KiB Argon2 block is a long[128] plus an object header: ~1.05 KiB. */
    private const val MATRIX_PERCENT = 105

    /** Bytes the Argon2 block matrix needs for [memoryKib] (m is counted in KiB). */
    fun matrixBytes(memoryKib: Int): Long =
        memoryKib.toLong() * 1024L * MATRIX_PERCENT / 100

    /** Heap this process may spend on one Argon2 run, defaulting to the real cap. */
    fun usableBytes(maxHeapBytes: Long = Runtime.getRuntime().maxMemory()): Long =
        maxHeapBytes / 10 * HEAP_SHARE

    /**
     * Matrix plus the payload copies alive at the same time (plaintext,
     * ciphertext, base64). [ciphertextBytes] is the raw ciphertext size.
     */
    fun requiredBytes(memoryKib: Int, ciphertextBytes: Int = 0): Long =
        matrixBytes(memoryKib) + ciphertextBytes.toLong() * 3

    /** True when an Argon2 run with these parameters fits in the heap budget. */
    fun fits(
        memoryKib: Int,
        ciphertextBytes: Int = 0,
        maxHeapBytes: Long = Runtime.getRuntime().maxMemory()
    ): Boolean = requiredBytes(memoryKib, ciphertextBytes) <= usableBytes(maxHeapBytes)
}
