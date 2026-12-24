package com.financas.app.domain.usecase

import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupPolicyTest {

    private val hour = 60L * 60 * 1000

    @Test
    fun `is due without a previous copy, after the interval or when the clock went back`() {
        assertTrue(AutoBackupPolicy.isDue(0L, 5 * hour))
        assertFalse(AutoBackupPolicy.isDue(100 * hour, 119 * hour))
        assertTrue(AutoBackupPolicy.isDue(100 * hour, 120 * hour))
        assertTrue(AutoBackupPolicy.isDue(100 * hour, 99 * hour))
    }

    @Test
    fun `file name carries date and time`() {
        assertEquals("Finflow-2026-01-05-0907.finflow", AutoBackupPolicy.fileName(LocalDateTime.of(2026, 1, 5, 9, 7)))
    }

    @Test
    fun `removes only the oldest copies beyond the limit`() {
        val copies = (1..9).map { "c$it" }
        assertEquals(listOf("c1", "c2"), AutoBackupPolicy.copiesToRemove(copies, 100, 100))
        assertEquals(emptyList<String>(), AutoBackupPolicy.copiesToRemove(copies.take(7), 100, 100))
    }

    @Test
    fun `keeps every copy when most transactions disappeared`() {
        val copies = (1..9).map { "c$it" }
        assertEquals(emptyList<String>(), AutoBackupPolicy.copiesToRemove(copies, 49, 100))
        assertEquals(2, AutoBackupPolicy.copiesToRemove(copies, 50, 100).size)
    }
}
