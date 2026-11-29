package com.safekey.authenticator.security

import com.safekey.authenticator.model.Account
import com.safekey.authenticator.model.VaultAccount
import com.safekey.authenticator.totp.Base32
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import org.bouncycastle.crypto.generators.Argon2BytesGenerator
import org.bouncycastle.crypto.params.Argon2Parameters
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.CharBuffer
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.BadPaddingException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/** Experimental portable format. The native backup envelope is independent. */
internal object MigrationFile {
    const val MAX_FILE_BYTES = 16 * 1024 * 1024
    private const val MAX_ACCOUNTS = 5000
    private const val MAX_ICON_BYTES = 512 * 1024
    private const val MAX_ICON_PIXELS = 256
    private const val SALT_OFFSET = 7
    private const val NONCE_OFFSET = 23
    private const val HEADER_BYTES = 35
    private const val TAG_BYTES = 16
    private const val MEMORY_KIB = 65536
    private val magic = "OSMIUM".toByteArray(Charsets.US_ASCII)
    private val png = byteArrayOf(-119, 80, 78, 71, 13, 10, 26, 10)
    private val random = SecureRandom()
    private val json = Json { ignoreUnknownKeys = true }

    enum class Error { FORMAT, VERSION, AUTHENTICATION, MEMORY, TOO_LARGE, ACCOUNT }
    class Failure(val reason: Error) : Exception(reason.name)
    data class Result(val accounts: List<VaultAccount>, val skippedIcons: Int)

    @Serializable
    private data class Payload(val accounts: List<Entry>)

    @Serializable
    private data class Entry(
        val kind: String,
        val issuer: String,
        val label: String,
        val secret: String,
        val algorithm: String,
        val digits: Int,
        val period: Int? = null,
        val counter: String? = null,
        val icon: JsonElement? = null,
    )

    /** 144 random bits using a case-sensitive alphabet. */
    fun newPassword(): String {
        val bytes = ByteArray(18).also(random::nextBytes)
        return try { Base64.getUrlEncoder().withoutPadding().encodeToString(bytes) }
        finally { bytes.fill(0) }
    }

    fun readFile(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        try {
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                if (count > MAX_FILE_BYTES - output.size()) throw Failure(Error.TOO_LARGE)
                output.write(buffer, 0, count)
            }
            return output.toByteArray()
        } catch (_: OutOfMemoryError) {
            throw Failure(Error.MEMORY)
        } finally {
            buffer.fill(0)
        }
    }

    fun encrypt(accounts: List<VaultAccount>, password: CharArray): ByteArray = memoryGuard {
        if (accounts.isEmpty() || accounts.size > MAX_ACCOUNTS) throw Failure(Error.ACCOUNT)
        val entries = accounts.map { account ->
            val kind = if (account.issuer.trim().equals("Steam", true)) "steam" else account.type
            val key = try { Base32.decode(account.secret) } catch (_: IllegalArgumentException) {
                throw Failure(Error.ACCOUNT)
            }
            val secret = try { Base32.encode(key).trimEnd('=') } finally { key.fill(0) }
            val entry = Entry(
                kind = kind, issuer = account.issuer, label = account.label, secret = secret,
                algorithm = account.algorithm.uppercase(), digits = if (kind == "steam") 5 else account.digits,
                period = account.period.takeIf { kind != "hotp" },
                counter = account.counter.toString().takeIf { kind == "hotp" },
                icon = account.icon.takeIf { it.isNotEmpty() }?.let { JsonPrimitive(it) },
            )
            validateAccount(entry)
            entry
        }
        // Count the already-encoded icon strings before assembling a large JSON buffer.
        val iconChars = accounts.sumOf { it.icon.length.toLong() }
        if (iconChars > MAX_FILE_BYTES - HEADER_BYTES - TAG_BYTES) throw Failure(Error.TOO_LARGE)
        val plaintext = json.encodeToString(Payload(entries)).toByteArray(Charsets.UTF_8)
        try {
            if (plaintext.size > MAX_FILE_BYTES - HEADER_BYTES - TAG_BYTES) throw Failure(Error.TOO_LARGE)
            val header = ByteArray(HEADER_BYTES).also(random::nextBytes)
            magic.copyInto(header)
            header[6] = 1
            val cipher = cipher(Cipher.ENCRYPT_MODE, header, password, plaintext.size)
            header + cipher.doFinal(plaintext)
        } finally {
            plaintext.fill(0)
        }
    }

    fun decrypt(file: ByteArray, password: CharArray): Result = memoryGuard {
        if (file.size > MAX_FILE_BYTES) throw Failure(Error.TOO_LARGE)
        if (file.size <= HEADER_BYTES + TAG_BYTES || magic.indices.any { file[it] != magic[it] }) {
            throw Failure(Error.FORMAT)
        }
        if (file[6] != 1.toByte()) throw Failure(Error.VERSION)
        val header = file.copyOf(HEADER_BYTES)
        val plaintext = try {
            cipher(Cipher.DECRYPT_MODE, header, password, file.size)
                .doFinal(file, HEADER_BYTES, file.size - HEADER_BYTES)
        } catch (_: BadPaddingException) {
            throw Failure(Error.AUTHENTICATION)
        }
        val payload = try {
            checkJsonDepth(plaintext)
            val text = Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(plaintext)).toString()
            json.decodeFromString<Payload>(text)
        } catch (_: Exception) {
            throw Failure(Error.FORMAT)
        } finally {
            plaintext.fill(0)
        }
        if (payload.accounts.isEmpty() || payload.accounts.size > MAX_ACCOUNTS) throw Failure(Error.ACCOUNT)
        var skippedIcons = 0
        val accounts = payload.accounts.map { entry ->
            validateAccount(entry)
            val text = (entry.icon as? JsonPrimitive)?.takeIf { it.isString }?.content
            val icon = text?.let(::readIcon)
            if (entry.icon != null && icon == null) skippedIcons++
            icon?.fill(0)
            VaultAccount(
                issuer = if (entry.kind == "steam") "Steam" else entry.issuer,
                label = entry.label, secret = entry.secret, algorithm = entry.algorithm, digits = entry.digits,
                period = entry.period ?: 30, type = if (entry.kind == "hotp") "hotp" else "totp",
                counter = entry.counter?.toLong() ?: 0L,
                icon = if (icon != null) text.orEmpty() else "", iconMime = if (icon != null) "image/png" else "",
            )
        }
        Result(accounts, skippedIcons)
    }

    /** Preflight before the platform image decoder sees an authenticated PNG. */
    fun readIcon(base64: String): ByteArray? {
        if (base64.length > (MAX_ICON_BYTES + 2) / 3 * 4) return null
        val bytes = try { Base64.getDecoder().decode(base64) } catch (_: IllegalArgumentException) { return null }
        if (bytes.size !in 33..MAX_ICON_BYTES || png.indices.any { bytes[it] != png[it] }) return null
        val header = ByteBuffer.wrap(bytes, 8, 16)
        if (header.int != 13 || header.int != 0x49484452) return null // IHDR
        if (header.int !in 1..MAX_ICON_PIXELS || header.int !in 1..MAX_ICON_PIXELS) return null
        return bytes
    }

    private fun validateAccount(entry: Entry) {
        if (entry.issuer.length > 1024 || entry.label.length > 1024 ||
            entry.secret.length !in 2..256 || entry.algorithm !in Account.SUPPORTED_ALGORITHMS ||
            entry.digits !in Account.SUPPORTED_DIGITS || entry.secret.any { it !in 'A'..'Z' && it !in '2'..'7' }
        ) throw Failure(Error.ACCOUNT)
        val key = Base32.decode(entry.secret)
        try {
            if (key.isEmpty() || Base32.encode(key).trimEnd('=') != entry.secret) throw Failure(Error.ACCOUNT)
        } finally { key.fill(0) }
        val steamIssuer = entry.issuer.trim().equals("Steam", true)
        val valid = when (entry.kind) {
            "totp" -> !steamIssuer && (entry.period ?: 0) in 1..86400 && entry.counter == null
            "steam" -> entry.digits == 5 && (entry.period ?: 0) in 1..86400 && entry.counter == null
            "hotp" -> {
                val counter = entry.counter?.toLongOrNull()
                !steamIssuer && entry.period == null && counter != null && counter >= 0L && counter.toString() == entry.counter
            }
            else -> false
        }
        if (!valid) throw Failure(Error.ACCOUNT)
    }

    /** Prevent deeply nested extension fields from exhausting the JSON parser stack. */
    private fun checkJsonDepth(bytes: ByteArray) {
        var depth = 0
        var quoted = false
        var escaped = false
        for (byte in bytes) {
            val char = byte.toInt().toChar()
            if (quoted) {
                if (escaped) escaped = false
                else if (char == '\\') escaped = true
                else if (char == '"') quoted = false
            } else when (char) {
                '"' -> quoted = true
                '{', '[' -> if (++depth > 12) throw Failure(Error.FORMAT)
                '}', ']' -> if (--depth < 0) throw Failure(Error.FORMAT)
            }
        }
    }

    private fun cipher(mode: Int, header: ByteArray, password: CharArray, payloadBytes: Int): Cipher {
        if (password.isEmpty() || password.size > 1024) throw Failure(Error.AUTHENTICATION)
        val runtime = Runtime.getRuntime()
        val used = runtime.totalMemory() - runtime.freeMemory()
        val needed = 72L * 1024 * 1024 + payloadBytes.toLong() * 3
        if (needed > runtime.maxMemory() - used) throw Failure(Error.MEMORY)
        val encoded = Charsets.UTF_8.newEncoder().encode(CharBuffer.wrap(password))
        val passwordBytes = ByteArray(encoded.remaining())
        encoded.get(passwordBytes)
        if (encoded.hasArray()) encoded.array().fill(0)
        val key = ByteArray(32)
        try {
            val params = Argon2Parameters.Builder(Argon2Parameters.ARGON2_id)
                .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                .withSalt(header.copyOfRange(SALT_OFFSET, NONCE_OFFSET))
                .withMemoryAsKB(MEMORY_KIB).withIterations(3).withParallelism(4).build()
            Argon2BytesGenerator().apply { init(params) }.generateBytes(passwordBytes, key)
            return Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, header, NONCE_OFFSET, 12))
                updateAAD(header)
            }
        } finally {
            passwordBytes.fill(0)
            key.fill(0)
        }
    }

    private inline fun <T> memoryGuard(block: () -> T): T = try { block() }
    catch (_: OutOfMemoryError) { throw Failure(Error.MEMORY) }
}
