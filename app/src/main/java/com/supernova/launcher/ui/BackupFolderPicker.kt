package com.supernova.launcher.ui

import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.lifecycleScope
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.BackupFolder
import com.supernova.launcher.runLogged
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Nebula: Settings' Copy to a folder, under Automatic backups: picks the
// folder their copies go to (BackupFolder), another one, or none. A field of
// the activity, so the picker is registered before it starts.
class BackupFolderPicker(
    private val activity: ComponentActivity,
    private val viewModel: () -> LauncherViewModel,
    // The row's subtitle has something new to say.
    private val onChanged: () -> Unit
) {
    private val launcher = activity.registerForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) use(uri)
    }

    fun open() {
        val folder = BackupFolder.current(activity)
        if (folder == null) {
            pick()
            return
        }
        MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.backup_folder)
            .setMessage(activity.getString(R.string.backup_folder_message, folder.name))
            .setPositiveButton(R.string.backup_folder_other) { _, _ -> pick() }
            .setNeutralButton(R.string.turn_off) { _, _ ->
                BackupFolder.turnOff(activity)
                onChanged()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun pick() {
        runLogged("open folder picker") { launcher.launch(null) }.onFailure { toast(R.string.launch_failed) }
    }

    // The backups there are go in at once, so a folder that can't be
    // written to says so on the row now, not when it is needed.
    private fun use(tree: Uri) {
        val app = activity.applicationContext
        activity.lifecycleScope.launch {
            withContext(Dispatchers.IO) {
                runLogged("use backup folder") { BackupFolder.use(app, tree) }
            }.onSuccess {
                onChanged()
                BackupFolder.copy(app, viewModel()::autoBackups) {
                    activity.runOnUiThread { if (!activity.isDestroyed) onChanged() }
                }
            }.onFailure { toast(R.string.backup_folder_refused) }
        }
    }

    private fun toast(text: Int) = Toast.makeText(activity, text, Toast.LENGTH_SHORT).show()

    companion object {
        // The row's subtitle: the folder, and whether the last copy got there.
        fun summary(context: Context): String {
            val folder = BackupFolder.current(context) ?: return context.getString(R.string.backup_folder_off)
            val behind = folder.isBehind(System.currentTimeMillis())
            return if (behind) context.getString(R.string.backup_folder_failed, folder.name) else folder.name
        }
    }
}
