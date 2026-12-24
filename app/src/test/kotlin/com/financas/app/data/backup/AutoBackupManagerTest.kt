package com.financas.app.data.backup

import com.financas.app.data.repository.BackupCrypto
import java.io.IOException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupManagerTest {

    private class FakeStore(var record: AutoBackupRecord? = null) : AutoBackupStore {
        override fun load() = record
        override fun save(record: AutoBackupRecord) { this.record = record }
        override fun clear() { record = null }
    }

    private class FakePasswords(var value: String? = null) : AutoBackupPasswordStore {
        override fun save(password: String) { value = password }
        override fun load() = value ?: throw IOException("missing")
        override fun clear() { value = null }
    }

    private class FakeFolder : AutoBackupFolder {
        val files = linkedMapOf<String, String>()
        var failWrite = false
        var failCreate = false
        var corrupt = false
        private var next = 0
        override fun create(folderUri: String, fileName: String): String {
            if (failCreate) throw SecurityException("no access")
            return "$folderUri/${next++}-$fileName".also { files[it] = "" }
        }
        override fun write(fileUri: String, content: String) {
            files[fileUri] = if (corrupt) content.dropLast(1) else content
            if (failWrite) throw IOException("full")
        }
        override fun read(fileUri: String) = files.getValue(fileUri)
        override fun delete(fileUri: String) { files.remove(fileUri) }
    }

    private val day = 24L * 60 * 60 * 1000
    private val password = "Cafe-Central-42!"
    private val store = FakeStore()
    private val passwords = FakePasswords()
    private val folder = FakeFolder()
    private var now = 1_000 * day
    private var count = 10
    private var exportFails = false

    private fun manager(encrypt: (String, CharArray) -> String = { json, key -> "${String(key)}|$json" }) = AutoBackupManager(
        store, passwords, folder,
        countTransactions = { count },
        exportJson = { if (exportFails) error("db") else "{\"n\":$count}" },
        encrypt = encrypt,
        nowMs = { now }
    )

    @Test
    fun `does nothing while disabled`() = runTest {
        val manager = manager()
        assertFalse(manager.state.value.isEnabled)
        assertTrue(manager.runIfDue())
        assertFalse(manager.runNow())
        assertTrue(folder.files.isEmpty())
    }

    @Test
    fun `enabling saves a first copy that opens with the chosen password`() = runTest {
        val manager = manager { json, key -> BackupCrypto.encrypt(json, key, 100_000) }
        assertTrue(manager.enable("folder", "Finflow", password))
        val content = folder.files.values.single()
        assertTrue(BackupCrypto.isEncrypted(content))
        assertFalse(content.contains(password))
        assertEquals("{\"n\":10}", BackupCrypto.decrypt(content, password.toCharArray()))
        assertEquals(AutoBackupState(true, "Finflow", now, null, false), manager.state.value)
    }

    @Test
    fun `runs once a day but always on request`() = runTest {
        val manager = manager()
        manager.enable("folder", "Finflow", password)
        now += day / 2
        assertTrue(manager.runIfDue())
        assertEquals(1, folder.files.size)
        assertTrue(manager.runNow())
        assertEquals(2, folder.files.size)
        now += day
        assertTrue(manager.runIfDue())
        assertEquals(3, folder.files.size)
    }

    @Test
    fun `keeps seven copies and never touches other files`() = runTest {
        folder.files["folder/outro.txt"] = "x"
        val manager = manager()
        manager.enable("folder", "Finflow", password)
        repeat(9) { now += day; manager.runIfDue() }
        assertEquals(8, folder.files.size)
        assertEquals("x", folder.files["folder/outro.txt"])
        assertEquals(7, store.record!!.copies.size)
    }

    @Test
    fun `an empty database never produces a copy`() = runTest {
        val manager = manager()
        manager.enable("folder", "Finflow", password)
        count = 0
        now += day
        assertFalse(manager.runIfDue())
        assertEquals(1, folder.files.size)
        assertEquals(AutoBackupProblem.NO_DATA, manager.state.value.problem)
        assertEquals(1_000 * day, manager.state.value.lastSuccessMs)
    }

    @Test
    fun `losing most transactions keeps the old copies`() = runTest {
        val manager = manager()
        manager.enable("folder", "Finflow", password)
        count = 1
        repeat(9) { now += day; manager.runIfDue() }
        assertEquals(10, folder.files.size)
    }

    @Test
    fun `failed or incomplete copies are removed and reported, then recover`() = runTest {
        val manager = manager()
        manager.enable("folder", "Finflow", password)
        val good = folder.files.keys.toSet()
        listOf<() -> Unit>({ folder.failWrite = true }, { folder.failWrite = false; folder.corrupt = true }, { folder.corrupt = false; folder.failCreate = true }, { folder.failCreate = false; exportFails = true }).forEach { breakIt ->
            breakIt()
            now += day
            assertFalse(manager.runIfDue())
            assertEquals(good, folder.files.keys.toSet())
            assertEquals(AutoBackupProblem.SAVE, manager.state.value.problem)
            assertFalse(manager.state.value.isRunning)
        }
        exportFails = false
        assertTrue(manager.runIfDue())
        assertNull(manager.state.value.problem)
    }

    @Test
    fun `unreadable password is reported`() = runTest {
        val manager = manager()
        manager.enable("folder", "Finflow", password)
        passwords.value = null
        assertFalse(manager.runNow())
        assertEquals(AutoBackupProblem.PASSWORD, manager.state.value.problem)
    }

    @Test
    fun `disabling forgets password and folder but leaves the copies`() = runTest {
        val manager = manager()
        manager.enable("folder", "Finflow", password)
        assertEquals(password, manager.savedPassword())
        manager.disable()
        assertNull(manager.savedPassword())
        assertNull(store.record)
        assertNull(passwords.value)
        assertEquals(1, folder.files.size)
        assertFalse(manager.state.value.isEnabled)
    }
}
