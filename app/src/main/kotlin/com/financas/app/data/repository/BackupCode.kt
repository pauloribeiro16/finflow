package com.financas.app.data.repository

import java.security.SecureRandom
import java.util.Locale

object BackupCode {

    const val LENGTH = 26
    private const val ALPHABET = "0123456789ABCDEFGHJKMNPQRSTVWXYZ"
    private val groups = listOf(0..4, 5..9, 10..14, 15..19, 20..25)
    private val random = SecureRandom()

    fun generate(): String = format(String(CharArray(LENGTH) { ALPHABET[random.nextInt(ALPHABET.length)] }))

    fun canonicalOrNull(typed: String): String? {
        val plain = typed.filterNot { it.isWhitespace() || it == '-' }
            .uppercase(Locale.ROOT)
            .replace('O', '0')
            .replace('I', '1')
            .replace('L', '1')
        return if (plain.length == LENGTH && plain.all { it in ALPHABET }) format(plain) else null
    }

    private fun format(plain: String): String = groups.joinToString("-") { plain.substring(it) }
}
