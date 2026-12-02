package com.safekey.authenticator.security

/**
 * Decides which [BackupEncryptionLevel] values this phone may write.
 *
 * The gate asks the app's Java heap, not the phone's spec sheet: Argon2
 * allocates its whole block matrix on the heap, and Android caps that heap per
 * app (typically 128-512 MiB) whether the phone has 4 GB or 16 GB of RAM. Total
 * RAM never enters the decision — it is only displayed on the Security level
 * screen, where the memory dialog also shows live heap use.
 *
 * [VaultCrypto] refuses with the same [Argon2HeapBudget], so a level offered by
 * the slider is a level the export can actually finish instead of failing with
 * "not enough memory" after the user picked it.
 */
object BackupEncryptionGate {

    /**
     * Payload allowance used only while deciding what to offer. A full vault is
     * usually a few hundred KiB; 4 MiB covers the plaintext, ciphertext and
     * base64 copies of even a very large vault without moving the threshold.
     */
    private const val GATE_PAYLOAD_BYTES = 4 * 1024 * 1024

    /**
     * [ignoreMemoryLimit] is the developer-mode override: it skips the heap
     * gate entirely. The write path then relies on its own check and the
     * OutOfMemoryError catch, which is exactly what the disclaimer warns about.
     */
    fun isSupported(
        level: BackupEncryptionLevel,
        ignoreMemoryLimit: Boolean = false
    ): Boolean = isSupported(level, ignoreMemoryLimit, Runtime.getRuntime().maxMemory())

    internal fun isSupported(
        level: BackupEncryptionLevel,
        ignoreMemoryLimit: Boolean,
        maxHeapBytes: Long
    ): Boolean {
        if (level == BackupEncryptionLevel.STANDARD) return true
        if (ignoreMemoryLimit) return true
        return Argon2HeapBudget.fits(level.memoryKib, GATE_PAYLOAD_BYTES, maxHeapBytes)
    }

    /**
     * Strongest level this phone may write. STANDARD is always available, so
     * this never returns null and the export can never be blocked.
     */
    fun highestSupported(
        ignoreMemoryLimit: Boolean = false
    ): BackupEncryptionLevel = highestSupported(ignoreMemoryLimit, Runtime.getRuntime().maxMemory())

    internal fun highestSupported(
        ignoreMemoryLimit: Boolean,
        maxHeapBytes: Long
    ): BackupEncryptionLevel =
        BackupEncryptionLevel.entries.lastOrNull {
            isSupported(it, ignoreMemoryLimit, maxHeapBytes)
        } ?: BackupEncryptionLevel.STANDARD

    /** Clamps a stored preference to what this phone can actually run. */
    fun clamp(
        level: BackupEncryptionLevel,
        ignoreMemoryLimit: Boolean = false
    ): BackupEncryptionLevel = clamp(level, ignoreMemoryLimit, Runtime.getRuntime().maxMemory())

    internal fun clamp(
        level: BackupEncryptionLevel,
        ignoreMemoryLimit: Boolean,
        maxHeapBytes: Long
    ): BackupEncryptionLevel {
        val highest = highestSupported(ignoreMemoryLimit, maxHeapBytes)
        return if (level.ordinal > highest.ordinal) highest else level
    }
}
