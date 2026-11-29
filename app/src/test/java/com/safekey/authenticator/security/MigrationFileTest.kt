package com.safekey.authenticator.security

import com.safekey.authenticator.model.VaultAccount
import com.safekey.authenticator.totp.Base32
import com.safekey.authenticator.totp.TotpGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.Base64

class MigrationFileTest {
    private val password = "测试迁移🔐".toCharArray()
    private val secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
    private fun fixture(): ByteArray = checkNotNull(javaClass.getResourceAsStream("/migration-v1.osmium"))
        .use { it.readBytes() }

    @Test fun `independent reference file preserves OTP parameters`() {
        val accounts = MigrationFile.decrypt(fixture(), password).accounts
        assertEquals("中文", accounts[0].label)
        assertEquals(9007199254740993L, accounts[1].counter)
        assertEquals("Steam", accounts[2].issuer)
        assertEquals("94287082", code(accounts[0]))
        assertEquals(code(VaultAccount(secret = secret, type = "hotp", counter = 9007199254740993L)), code(accounts[1]))
        assertEquals(code(VaultAccount(secret = secret, issuer = "Steam", digits = 5)), code(accounts[2]))
    }

    @Test fun `export randomizes the ciphertext and preserves the account icon`() {
        val icon = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jFioAAAAASUVORK5CYII="
        val account = VaultAccount(issuer = "Fixture", label = "Test", secret = secret, icon = icon, iconMime = "image/png")
        val first = MigrationFile.encrypt(listOf(account), password)
        assertFalse(first.contentEquals(MigrationFile.encrypt(listOf(account), password)))
        assertEquals(account, MigrationFile.decrypt(first, password).accounts.single())
        assertFalse(first.toString(Charsets.UTF_8).contains(secret))
    }

    @Test fun `wrong password and edited file are rejected`() {
        val file = fixture()
        assertEquals(MigrationFile.Error.AUTHENTICATION, failed(file, "wrong".toCharArray()))
        for (index in listOf(7, 23, file.lastIndex)) {
            val changed = file.clone().also { it[index] = (it[index].toInt() xor 1).toByte() }
            assertEquals(MigrationFile.Error.AUTHENTICATION, failed(changed))
        }
        assertEquals(MigrationFile.Error.FORMAT, failed(file.copyOf(30)))
        val future = file.clone().also { it[6] = 2 }
        assertEquals(MigrationFile.Error.VERSION, failed(future))
    }

    @Test fun `icon limits reject malformed or oversized images`() {
        assertEquals(null, MigrationFile.readIcon("not base64!"))
        val bytes = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jFioAAAAASUVORK5CYII=")
        bytes[18] = 2 // 513 pixels wide
        assertEquals(null, MigrationFile.readIcon(Base64.getEncoder().encodeToString(bytes)))
    }

    @Test fun `document reads are bounded independently of metadata`() {
        val oversized = ByteArray(MigrationFile.MAX_FILE_BYTES + 1)
        assertEquals(MigrationFile.Error.TOO_LARGE, assertThrows(MigrationFile.Failure::class.java) {
            MigrationFile.readFile(ByteArrayInputStream(oversized))
        }.reason)
    }

    private fun failed(data: ByteArray, pw: CharArray = password): MigrationFile.Error =
        assertThrows(MigrationFile.Failure::class.java) { MigrationFile.decrypt(data, pw) }.reason

    private fun code(account: VaultAccount): String = TotpGenerator.generate(
        Base32.decode(account.secret), 59000, account.period, account.digits, account.algorithm,
        steamAlphabet = TotpGenerator.STEAM_ALPHABET.takeIf { account.issuer == "Steam" },
        counter = account.counter.takeIf { account.type == "hotp" }
    )
}
