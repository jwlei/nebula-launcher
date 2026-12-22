package com.supernova.launcher.data

import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.core.content.edit
import androidx.core.net.toUri
import com.supernova.launcher.runLogged
import com.supernova.launcher.ui.ExportNames
import com.supernova.launcher.ui.openForExport
import java.io.File
import java.util.Date
import java.util.concurrent.Executors

// Nebula: copies of the automatic backups in a folder the user picked: the
// app's own go with it when it is uninstalled. Which folder is this phone's
// business, so it is kept in a file of its own that no backup, theme or
// Android backup takes along.
object BackupFolder {

    private const val STORE = "nebula_backup_folder"
    private const val KEY = "copies"
    private const val ACCESS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION

    // Copying has a thread to itself: a slow or broken folder keeps nothing
    // else waiting, the app's own backup least of all.
    private val worker by lazy {
        Executors.newSingleThreadExecutor { task -> Thread(task, "backup-folder").apply { isDaemon = true } }
    }

    // The folder in use, null for none.
    fun current(context: Context): BackupCopies? = store(context).getString(KEY, null)?.let(BackupCopies::decode)

    // The folder the system's picker gave. Copies made in the one before
    // stay there as the user's own files. Off the main thread: it asks the
    // folder its name.
    fun use(context: Context, tree: Uri) {
        context.contentResolver.takePersistableUriPermission(tree, ACCESS)
        if (current(context)?.folder == tree.toString()) return
        // Its first round is due from now: it waits behind the folder
        // before, which may be the one that hangs.
        val picked = BackupCopies(tree.toString(), nameOf(context.contentResolver, tree))
            .began(System.currentTimeMillis())
        turnOff(context)
        store(context).edit { putString(KEY, picked.encode()) }
    }

    @Synchronized
    fun turnOff(context: Context) {
        val folder = current(context) ?: return
        store(context).edit { remove(KEY) }
        // Fails when the user took it back first, in the system's settings.
        runCatching {
            context.contentResolver.releasePersistableUriPermission(folder.folder.toUri(), ACCESS)
        }
    }

    // Brings the folder up to date with [backups], the app's own, newest
    // first, asked for when their turn comes. Returns at once; [then] is
    // called on the copying thread. What couldn't be copied is tried again
    // with the next backup.
    fun copy(context: Context, backups: () -> List<File>, then: () -> Unit = {}) {
        val app = context.applicationContext
        worker.execute {
            current(app)?.let { folder ->
                change(app, folder) { it.began(System.currentTimeMillis()) }
                val copied = runLogged("copy automatic backups to the folder") { follow(app, folder, backups()) }
                change(app, folder) { it.ended(failed = copied.isFailure) }
            }
            then()
        }
    }

    private fun follow(context: Context, folder: BackupCopies, backups: List<File>) {
        val resolver = context.contentResolver
        // Half a backup would only look like one. Where it can't be deleted
        // it stays on record, for the next round or until a new copy.
        folder.pending?.let { half ->
            val gone = runCatching { DocumentsContract.deleteDocument(resolver, half.toUri()) }.getOrDefault(false)
            if (gone) change(context, folder) { it.copy(pending = null) }
        }
        val names = backups.map { it.name }
        val missing = folder.missing(names)
        backups.filter { it.name in missing }.forEach { file ->
            val copy = write(resolver, folder.folder.toUri(), file) { begun ->
                change(context, folder) { it.writing(begun.toString()) }
            }
            change(context, folder) { it.wrote(file.name, copy.toString()) }
        }
        // Only once the new ones are in. One that can't be deleted is
        // mostly one the user deleted already, so it is not tried again.
        folder.outdated(names).forEach { name ->
            runCatching { DocumentsContract.deleteDocument(resolver, folder.made.getValue(name).toUri()) }
            change(context, folder) { it.copy(made = it.made - name) }
        }
    }

    // [begun] puts the new document on record before anything is in it.
    private fun write(resolver: ContentResolver, tree: Uri, file: File, begun: (Uri) -> Unit): Uri {
        val name = ExportNames.automatic(Date(AutoBackupName.time(file.name) ?: file.lastModified()))
        val copy = checkNotNull(
            DocumentsContract.createDocument(resolver, documentOf(tree), "application/json", name)
        ) { "the folder took no file" }
        begun(copy)
        return runCatching {
            resolver.openForExport(copy).use { output -> file.inputStream().use { it.copyTo(output) } }
            copy
        }.getOrElse { failure ->
            // Still on record, should this fail too.
            runCatching { DocumentsContract.deleteDocument(resolver, copy) }
            throw failure
        }
    }

    private fun nameOf(resolver: ContentResolver, tree: Uri): String = runCatching {
        val name = arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
        resolver.query(documentOf(tree), name, null, null, null)?.use { row ->
            if (row.moveToFirst()) row.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: DocumentsContract.getTreeDocumentId(tree).substringAfterLast(':')

    private fun documentOf(tree: Uri): Uri =
        DocumentsContract.buildDocumentUriUsingTree(tree, DocumentsContract.getTreeDocumentId(tree))

    // While that folder is still the one in use: another picked, or none,
    // while it was being copied to owes it nothing. On disk before it
    // returns, on the copying thread: the app may end at any moment.
    @Synchronized
    private fun change(context: Context, folder: BackupCopies, changed: (BackupCopies) -> BackupCopies) {
        val now = current(context)?.takeIf { it.folder == folder.folder } ?: return
        store(context).edit(commit = true) { putString(KEY, changed(now).encode()) }
    }

    private fun store(context: Context) = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
}
