package com.supernova.launcher.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.supernova.launcher.R
import com.supernova.launcher.runLogged
import com.supernova.launcher.ui.settings.LookUndo
import com.supernova.launcher.ui.settings.ThemesSheet
import com.supernova.launcher.ui.theme.SavedThemes
import com.supernova.launcher.ui.theme.ThemeFile
import com.supernova.launcher.ui.theme.ThemeFiles
import com.supernova.launcher.ui.theme.ThemeNames
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.Reader

// Nebula: My themes (ThemesSheet) and what leaves and enters it: a theme
// worn, shared through another app, saved as a file or brought in from one.
// A field of the activity, so both pickers are registered before it starts.
// All file access takes place off the main thread, as BackupTransfer's.
class ThemeTransfer(
    private val activity: ComponentActivity,
    private val viewModel: () -> LauncherViewModel,
    // Nebula: the Backup page's own export, for a theme about to be replaced.
    private val backup: BackupTransfer,
    // Nebula: puts a theme on with an Undo bar after (Settings' own).
    private val looks: () -> LookUndo? = { null },
    // Nebula: a theme was saved, renamed or deleted, for the row that names
    // the one worn (PresetRow.themes).
    private val onSaved: () -> Unit = {}
) : ThemesSheet.Host {

    // An import writes off the main thread.
    private val store by lazy { SavedThemes(activity.applicationContext) { activity.runOnUiThread(onSaved) } }

    // The names My themes shows them by.
    private val names by lazy { ThemeNames(activity) }

    // The theme the file picker is open for.
    private var exporting: ThemeFile? = null

    private val exportLauncher =
        activity.registerForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            val theme = exporting
            exporting = null
            if (uri != null && theme != null) export(theme, uri)
        }

    private val importLauncher =
        activity.registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) import(uri)
        }

    fun show() = ThemesSheet(activity, { viewModel().state.value.prefs }, store, this).show()

    override fun wear(theme: ThemeFile, kept: Boolean) {
        val app = activity.applicationContext
        val done = app.getString(R.string.theme_applied, names.of(theme, store.all()))
        val failed = app.getString(R.string.preset_failed)
        val writes = ThemeFiles.writes(viewModel().state.value.prefs, theme)
        val look = looks()
        if (look != null) {
            look.putOn(done, failed, writes) { viewModel().applyTheme(theme, snapshot = !kept) }
        } else {
            activity.lifecycleScope.launch {
                val worn = viewModel().applyTheme(theme, snapshot = !kept)
                Toast.makeText(app, if (worn) done else failed, Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun share(theme: ThemeFile) = working(R.string.backup_export_failed) {
        val uri = withContext(Dispatchers.IO) {
            val dir = File(activity.cacheDir, "share").apply { mkdirs() }
            val file = File(dir, ExportNames.theme(names.of(theme, store.all())))
            file.writeText(ThemeFiles.encode(theme))
            FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
        }
        val send = Intent(Intent.ACTION_SEND)
            .setType("application/json")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        activity.startActivity(Intent.createChooser(send, activity.getString(R.string.theme_share_title)))
    }

    override fun export(theme: ThemeFile) {
        exporting = theme
        exportLauncher.launch(ExportNames.theme(names.of(theme, store.all())))
    }

    override fun makeBackup(onEnd: () -> Unit) = backup.exportThen(onEnd)

    // Any file: a theme sent through a chat app often arrives with no type.
    override fun pickImport() = importLauncher.launch(arrayOf("*/*"))

    private fun export(theme: ThemeFile, uri: Uri) = working(R.string.backup_export_failed) {
        withContext(Dispatchers.IO) {
            activity.contentResolver.openForExport(uri).bufferedWriter().use { it.write(ThemeFiles.encode(theme)) }
        }
        toast(activity.getString(R.string.theme_exported))
    }

    // The file is read and checked before anything is kept: one that is not
    // a theme says so and changes nothing. A theme is only added to the
    // list, never worn by itself.
    private fun import(uri: Uri) = working(R.string.backup_import_failed) {
        val added = withContext(Dispatchers.IO) {
            val stream = checkNotNull(activity.contentResolver.openInputStream(uri)) { "can't open the file" }
            val raw = stream.bufferedReader().use { head(it, ThemeFiles.FILE_MAX_CHARS + 1) }
            ThemeFiles.decode(raw)?.let(store::add)
        }
        if (added == null) {
            toast(activity.getString(R.string.theme_not_a_theme))
        } else {
            toast(activity.getString(R.string.theme_imported, names.of(added, store.all())))
            if (!activity.isFinishing && !activity.isDestroyed) show()
        }
    }

    // A failure says why, as a backup's does.
    private fun working(failed: Int, work: suspend () -> Unit) {
        activity.lifecycleScope.launch {
            runLogged("transfer a theme") { work() }.onFailure {
                toast(activity.getString(failed, it.reason(activity)))
            }
        }
    }

    private fun toast(text: String) = Toast.makeText(activity.applicationContext, text, Toast.LENGTH_LONG).show()

    private companion object {
        // No more of a file than a theme can be: the rest is not read.
        fun head(reader: Reader, limit: Int): String {
            val buffer = CharArray(limit)
            var filled = 0
            var read = 0
            while (read >= 0 && filled < limit) {
                read = reader.read(buffer, filled, limit - filled)
                if (read > 0) filled += read
            }
            return String(buffer, 0, filled)
        }
    }
}
