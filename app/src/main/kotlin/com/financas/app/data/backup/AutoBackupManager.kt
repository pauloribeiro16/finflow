package com.financas.app.data.backup

import com.financas.app.data.repository.BackupCrypto
import com.financas.app.domain.usecase.AutoBackupPolicy
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class AutoBackupProblem { NO_DATA, PASSWORD, SAVE }

data class AutoBackupRecord(
    val folderUri: String,
    val folderName: String,
    val lastSuccessMs: Long = 0L,
    val highestCount: Int = 0,
    val copies: List<String> = emptyList(),
    val problem: AutoBackupProblem? = null
)

data class AutoBackupState(
    val isEnabled: Boolean = false,
    val folderName: String = "",
    val lastSuccessMs: Long = 0L,
    val problem: AutoBackupProblem? = null,
    val isRunning: Boolean = false
)

interface AutoBackupStore {
    fun load(): AutoBackupRecord?
    fun save(record: AutoBackupRecord)
    fun clear()
}

interface AutoBackupPasswordStore {
    fun save(password: String)
    fun load(): String
    fun clear()
}

interface AutoBackupFolder {
    fun create(folderUri: String, fileName: String): String
    fun write(fileUri: String, content: String)
    fun read(fileUri: String): String
    fun delete(fileUri: String)
}

class AutoBackupManager(
    private val store: AutoBackupStore,
    private val passwords: AutoBackupPasswordStore,
    private val folder: AutoBackupFolder,
    private val countTransactions: suspend () -> Int,
    private val exportJson: suspend () -> String,
    private val encrypt: (String, CharArray) -> String = { json, password -> BackupCrypto.encrypt(json, password) },
    private val nowMs: () -> Long = System::currentTimeMillis
) {

    private val mutex = Mutex()
    private val _state = MutableStateFlow(store.load().toState())
    val state: StateFlow<AutoBackupState> = _state.asStateFlow()

    suspend fun enable(folderUri: String, folderName: String, password: String): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            passwords.save(password)
            store.save(AutoBackupRecord(folderUri, folderName))
            run()
        }
    }

    suspend fun disable() = withContext(Dispatchers.IO) {
        mutex.withLock {
            store.clear()
            passwords.clear()
            _state.value = AutoBackupState()
        }
    }

    suspend fun savedPassword(): String? = withContext(Dispatchers.IO) {
        if (store.load() == null) null else runCatching { passwords.load() }.getOrNull()
    }

    suspend fun runNow(): Boolean = withContext(Dispatchers.IO) { mutex.withLock { run() } }

    suspend fun runIfDue(): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            val record = store.load()
            if (record == null || !AutoBackupPolicy.isDue(record.lastSuccessMs, nowMs())) true else run()
        }
    }

    private suspend fun run(): Boolean {
        val record = store.load() ?: return false
        _state.value = record.toState().copy(isRunning = true)
        return try {
            val saved = saveCopy(record)
            store.save(saved)
            _state.value = saved.toState()
            saved.problem == null
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            val failed = record.copy(problem = AutoBackupProblem.SAVE)
            store.save(failed)
            _state.value = failed.toState()
            false
        } finally {
            _state.update { it.copy(isRunning = false) }
        }
    }

    private suspend fun saveCopy(record: AutoBackupRecord): AutoBackupRecord {
        val count = countTransactions()
        if (count == 0) return record.copy(problem = AutoBackupProblem.NO_DATA)

        val password = try {
            passwords.load().toCharArray()
        } catch (_: Exception) {
            return record.copy(problem = AutoBackupProblem.PASSWORD)
        }
        val content = try {
            encrypt(exportJson(), password)
        } finally {
            password.fill(' ')
        }

        val now = nowMs()
        val name = AutoBackupPolicy.fileName(Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDateTime())
        val created = folder.create(record.folderUri, name)
        try {
            folder.write(created, content)
            check(folder.read(created) == content) { "Backup copy does not match" }
        } catch (e: Exception) {
            runCatching { folder.delete(created) }
            throw e
        }

        val copies = record.copies - created + created
        val highest = maxOf(record.highestCount, count)
        val removable = AutoBackupPolicy.copiesToRemove(copies, count, highest)
        removable.forEach { uri -> runCatching { folder.delete(uri) } }
        return record.copy(
            lastSuccessMs = now,
            highestCount = highest,
            copies = copies - removable.toSet(),
            problem = null
        )
    }

    private fun AutoBackupRecord?.toState(): AutoBackupState =
        if (this == null) AutoBackupState() else AutoBackupState(true, folderName, lastSuccessMs, problem)
}
