package com.supernova.launcher.ui

import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.imports.ImportPick
import com.supernova.launcher.data.imports.PickedBackup
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Backup export and import through the system file picker, for every screen
// that offers them (Settings, the first-run wizard). A field of the activity,
// so both pickers are registered before it starts.
// An import takes Super Launcher's own backup or another launcher's backup file,
// told apart by what is inside.
//
// Export and a confirmed restore finish across recreation. Preview belongs to
// the screen that shows it. All file access takes place off the main thread,
// since opening a file in a cloud provider can start a download.
class BackupTransfer(
    private val activity: ComponentActivity,
    private val viewModel: () -> LauncherViewModel,
    // Once a backup has been restored, seen through like the restore itself:
    // what has to land with it even if the screen goes.
    private val onRestored: suspend () -> Unit = {},
    // After a backup has been restored, with the activity still alive.
    private val onImported: () -> Unit = {}
) {
    // Nebula: what exportThen waits to run, for the one export it opened.
    private var onExportEnd: () -> Unit = {}

    private val exportLauncher =
        activity.registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            val onEnd = onExportEnd
            onExportEnd = {}
            if (uri != null) export(uri, onEnd) else onEnd()
        }

    private val importLauncher =
        activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) import(uri)
        }

    fun pickExportFile() = exportLauncher.launch(ExportNames.backup(activity))

    // Nebula: the same export, then onEnd once it is over: written, failed or
    // the picker closed with no file. The backup reads what it holds while it
    // is written, so nothing it should keep may change before then.
    fun exportThen(onEnd: () -> Unit) {
        onExportEnd = onEnd
        pickExportFile()
    }

    // Any file: another launcher's backup has an extension of its own, which
    // the picker knows no type for.
    fun pickImportFile() = importLauncher.launch(arrayOf("*/*"))

    private fun export(uri: Uri, onEnd: () -> Unit) {
        val app = activity.applicationContext
        activity.lifecycleScope.launch {
            // Nebula: the message inside the NonCancellable part too: past
            // it, a recreate meanwhile would cancel it unshown.
            withContext(NonCancellable) {
                runCatching {
                    val payload = viewModel().exportBackup()
                    withContext(Dispatchers.IO) {
                        app.contentResolver.openForExport(uri).bufferedWriter().use { it.write(payload) }
                    }
                }.onSuccess {
                    Toast.makeText(app, R.string.backup_exported, Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(
                        app, app.getString(R.string.backup_export_failed, it.reason(app)), Toast.LENGTH_LONG
                    ).show()
                }
                onEnd()
            }
        }
    }

    // The file is read before anything changes, so an unreadable one fails
    // here; a readable one is confirmed, since it replaces the layout (and,
    // for Super Launcher's own, every setting).
    private fun import(uri: Uri) = read {
        viewModel().readBackupFile(uri) to activity.displayName(uri)
    }

    fun pickAutomaticBackup(file: File, name: String) = read {
        PickedBackup.Own(file.readText()) to name
    }

    // Nebula: another launcher's backup asks what to bring over first; one
    // with nothing this phone can use says so rather than list nothing.
    private fun read(read: suspend () -> Pair<PickedBackup, String?>) = reading(
        {
            val (picked, name) = read()
            val offer = (picked as? PickedBackup.Other)?.let { viewModel().importOffer(it) }
            if (offer?.isEmpty == true) {
                throw com.supernova.launcher.data.imports.UnreadableBackupException(R.string.import_nothing_to_bring)
            }
            Triple(picked, name, offer)
        }
    ) { (picked, name, offer) ->
        if (offer == null) {
            preview(picked, name, null)
        } else {
            ImportChecklist(activity, offer).show { pick -> preview(picked, name, pick) }
        }
    }

    private fun preview(picked: PickedBackup, name: String?, pick: ImportPick?) = reading(
        { viewModel().importPicked(picked, pick, preview = true) }
    ) { result ->
        val summary = result.summary(activity.resources, preview = true)
        val effect = when {
            pick == null -> activity.getString(R.string.import_confirm_own)
            // Nebula: names the settings that change to fit the home screen.
            pick.home -> ImportChangeText.confirm(activity.resources, result.changes)
            else -> activity.getString(R.string.import_confirm_parts)
        }
        val message = listOfNotNull(name, effect, summary).joinToString("\n\n")
        MaterialAlertDialogBuilder(activity)
            .setTitle(if (pick?.home == false) R.string.import_parts_q else R.string.restore_backup_q)
            .setMessage(message)
            .setPositiveButton(if (pick?.home == false) R.string.import_parts else R.string.restore) { _, _ ->
                // Nebula: its own backup replaces every setting, the
                // private apps list too.
                if (pick == null) {
                    PrivateApps.beforeClearing(activity, viewModel().state.value.prefs) { restore(picked, null) }
                } else {
                    restore(picked, pick)
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // Reads off the main thread, then goes on with it while the screen is
    // still there; a failure says why.
    private fun <T : Any> reading(read: suspend () -> T, then: (T) -> Unit) {
        val app = activity.applicationContext
        activity.lifecycleScope.launch {
            val preview = withContext(Dispatchers.IO) {
                com.supernova.launcher.runLogged("preview backup") { read() }
            }
            preview.onFailure {
                Toast.makeText(
                    app, app.getString(R.string.backup_import_failed, it.reason(app)), Toast.LENGTH_LONG
                ).show()
            }
            val result = preview.getOrNull() ?: return@launch
            if (!activity.isFinishing && !activity.isDestroyed) then(result)
        }
    }

    private fun restore(picked: PickedBackup, pick: ImportPick?) {
        val app = activity.applicationContext
        activity.lifecycleScope.launch {
            // Nebula: the message is shown inside the NonCancellable part: a
            // restore that changes the accent recreates Settings, which
            // cancels this coroutine before anything after it runs.
            val outcome = withContext(NonCancellable) {
                runCatching {
                    viewModel().importPicked(picked, pick).also { onRestored() }
                }.onSuccess { result ->
                    Toast.makeText(app, result.summary(app.resources), Toast.LENGTH_LONG).show()
                }.onFailure {
                    Toast.makeText(
                        app, app.getString(R.string.backup_import_failed, it.reason(app)), Toast.LENGTH_LONG
                    ).show()
                }
            }
            if (outcome.isSuccess && !activity.isDestroyed) onImported()
        }
    }
}

private fun ComponentActivity.displayName(uri: Uri): String? = runCatching {
    contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    }
}.getOrNull()?.takeIf { it.isNotBlank() }
