package com.financas.app.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodeTest {

    private val iterations = 100_000

    @Test
    fun `generated codes are unique, canonical and strong`() {
        val codes = List(2_000) { BackupCode.generate() }
        assertEquals(codes.size, codes.toSet().size)
        assertTrue(codes.all { it.matches(Regex("([0-9A-HJKMNP-TV-Z]{5}-){4}[0-9A-HJKMNP-TV-Z]{6}")) })
        assertTrue(codes.all { BackupCode.canonicalOrNull(it) == it })
        assertEquals(32, codes.joinToString("").filter { it != '-' }.toSet().size)
    }

    @Test
    fun `typed codes accept lower case, spaces and look-alike letters`() {
        val code = "01AB0-CDEFG-HJKMN-PQRST-VWXYZ1"
        assertEquals(code, BackupCode.canonicalOrNull(" oiab0 cdefg hjkmn pqrst vwxyzl "))
        assertNull(BackupCode.canonicalOrNull("01AB0-CDEFG"))
        assertNull(BackupCode.canonicalOrNull("U1AB0-CDEFG-HJKMN-PQRST-VWXYZ1"))
    }

    @Test
    fun `opens with the code typed by hand`() {
        val code = BackupCode.generate()
        val envelope = BackupCrypto.encrypt("{}", code.toCharArray(), iterations)
        assertEquals("{}", BackupCrypto.open(envelope, code))
        assertEquals("{}", BackupCrypto.open(envelope, code.lowercase().replace("-", " ")))
    }

    @Test
    fun `a personal password that looks like a code still opens`() {
        val password = "abcdefghjkmnpqrstvwxyz0123"
        val envelope = BackupCrypto.encrypt("{}", password.toCharArray(), iterations)
        assertEquals("{}", BackupCrypto.open(envelope, password))
    }

    @Test(expected = WrongBackupPasswordException::class)
    fun `another code does not open`() {
        BackupCrypto.open(BackupCrypto.encrypt("{}", BackupCode.generate().toCharArray(), iterations), BackupCode.generate())
    }

    @Test
    fun `new copies use two million iterations and older ones still open`() {
        val envelope = BackupCrypto.encrypt("{}", "Cafe-Central-42!".toCharArray())
        assertEquals(2_000_000, org.json.JSONObject(envelope).getInt("iter"))
        assertEquals("{}", BackupCrypto.open(envelope, "Cafe-Central-42!"))
        assertEquals("{}", BackupCrypto.open(BackupCrypto.encrypt("{}", "Cafe-Central-42!".toCharArray(), 600_000), "Cafe-Central-42!"))
    }
}
