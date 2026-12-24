package com.financas.app.data.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.financas.app.core.security.LocalFileCipher
import java.io.File
import java.io.IOException

class PrefsAutoBackupStore(context: Context) : AutoBackupStore {

    private val prefs = context.getSharedPreferences("auto_backup_prefs", Context.MODE_PRIVATE)

    override fun load(): AutoBackupRecord? {
        val folderUri = prefs.getString(FOLDER_URI, null) ?: return null
        return AutoBackupRecord(
            folderUri = folderUri,
            folderName = prefs.getString(FOLDER_NAME, null).orEmpty(),
            lastSuccessMs = prefs.getLong(LAST_SUCCESS, 0L),
            highestCount = prefs.getInt(HIGHEST_COUNT, 0),
            copies = prefs.getString(COPIES, null).orEmpty().lines().filter { it.isNotBlank() },
            problem = AutoBackupProblem.entries.firstOrNull { it.name == prefs.getString(PROBLEM, null) }
        )
    }

    override fun save(record: AutoBackupRecord) {
        prefs.edit()
            .putString(FOLDER_URI, record.folderUri)
            .putString(FOLDER_NAME, record.folderName)
            .putLong(LAST_SUCCESS, record.lastSuccessMs)
            .putInt(HIGHEST_COUNT, record.highestCount)
            .putString(COPIES, record.copies.joinToString("\n"))
            .putString(PROBLEM, record.problem?.name)
            .apply()
    }

    override fun clear() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val FOLDER_URI = "folder_uri"
        const val FOLDER_NAME = "folder_name"
        const val LAST_SUCCESS = "last_success_ms"
        const val HIGHEST_COUNT = "highest_count"
        const val COPIES = "copies"
        const val PROBLEM = "problem"
    }
}

class KeystoreAutoBackupPasswordStore(
    private val file: File,
    private val cipher: LocalFileCipher = LocalFileCipher()
) : AutoBackupPasswordStore {

    override fun save(password: String) = file.writeBytes(cipher.encrypt(password.toByteArray(Charsets.UTF_8)))

    override fun load(): String = String(cipher.decrypt(file.readBytes()), Charsets.UTF_8)

    override fun clear() {
        file.delete()
    }
}

class DocumentAutoBackupFolder(private val context: Context) : AutoBackupFolder {

    override fun create(folderUri: String, fileName: String): String {
        val parent = documentUri(Uri.parse(folderUri))
        return DocumentsContract.createDocument(context.contentResolver, parent, "application/octet-stream", fileName)
            ?.toString() ?: throw IOException("Could not create backup copy")
    }

    override fun write(fileUri: String, content: String) {
        val stream = context.contentResolver.openOutputStream(Uri.parse(fileUri), "wt")
            ?: throw IOException("Could not open backup copy")
        stream.use { it.write(content.toByteArray(Charsets.UTF_8)) }
    }

    override fun read(fileUri: String): String =
        context.contentResolver.openInputStream(Uri.parse(fileUri))?.use { String(it.readBytes(), Charsets.UTF_8) }
            ?: throw IOException("Could not read backup copy")

    override fun delete(fileUri: String) {
        DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(fileUri))
    }

    companion object {
        private const val ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

        private fun documentUri(tree: Uri): Uri =
            DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

        fun keepAccess(context: Context, tree: Uri): Boolean = try {
            context.contentResolver.takePersistableUriPermission(tree, ACCESS)
            true
        } catch (_: SecurityException) {
            false
        }

        fun releaseAccess(context: Context, except: Uri? = null) {
            context.contentResolver.persistedUriPermissions
                .filter { it.uri != except && DocumentsContract.isTreeUri(it.uri) }
                .forEach { runCatching { context.contentResolver.releasePersistableUriPermission(it.uri, ACCESS) } }
        }

        fun displayName(context: Context, tree: Uri): String = runCatching {
            context.contentResolver.query(
                documentUri(tree),
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null, null, null
            )?.use { if (it.moveToFirst()) it.getString(0) else null }
        }.getOrNull().orEmpty()
    }
}
