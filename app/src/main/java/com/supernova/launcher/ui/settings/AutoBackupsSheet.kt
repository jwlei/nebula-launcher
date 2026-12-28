package com.supernova.launcher.ui.settings

import android.content.res.ColorStateList
import android.view.LayoutInflater
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.supernova.launcher.data.Setup
import com.supernova.launcher.databinding.SheetAutoBackupsBinding
import com.supernova.launcher.runLogged
import com.supernova.launcher.ui.AppTraySheet
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.Sheets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

// Nebula: Settings > Backup > Automatic backups: a page with a card for each,
// newest first, saying what it would change (AutoBackupCard). It opens at once and
// the files are read behind it, one after another. Restore asks as it always
// has (BackupTransfer.pickAutomaticBackup), over this page, so a Cancel comes
// back to the cards.
internal class AutoBackupsSheet(
    private val activity: ComponentActivity,
    private val viewModel: LauncherViewModel,
    private val index: () -> SettingsSearchIndex,
    private val restore: (file: File, label: String) -> Unit
) {
    private var sheet: BottomSheetDialog? = null

    fun show(backups: List<File>) {
        val look = PickerLook.of(activity, viewModel.state.value.prefs)
        val binding = SheetAutoBackupsBinding.inflate(LayoutInflater.from(activity))
        binding.sheetBack.imageTintList = ColorStateList.valueOf(look.ink)
        binding.autoBackupsTitle.setTextColor(look.ink)
        binding.autoBackupsAbout.setTextColor(look.muted)
        val cards = backups.map { file ->
            val card = AutoBackupCard(look, binding.autoBackupsList, file.name) {
                restore(file, AutoBackupLabels.of(activity, file.name).toString())
            }
            binding.autoBackupsList.addView(card.root)
            file to card
        }
        val dialog = Sheets.open(activity)
        dialog.setContentView(binding.root)
        look.sheet(dialog)
        Sheets.fullPage(dialog)
        AppTraySheet.fillBars(dialog, look)
        val reading = activity.lifecycleScope.launch { read(cards) }
        dialog.setOnDismissListener {
            reading.cancel()
            if (sheet === dialog) sheet = null
        }
        sheet = dialog
        dialog.show()
    }

    // Once one is restored: what the cards compare to is no longer in use.
    fun close() {
        sheet?.dismiss()
    }

    private suspend fun read(cards: List<Pair<File, AutoBackupCard>>) {
        val state = viewModel.state.first { it.loaded }
        val facts = AutoBackupFacts(activity, viewModel, index(), Setup(state.model, state.prefs))
        cards.forEach { (file, card) ->
            val held = runLogged("read automatic backup") { viewModel.backupSetup(file) }.getOrNull()
            if (held == null) {
                card.showUnreadable()
            } else {
                // Without them it can still be restored, by its date.
                val details = withContext(Dispatchers.Default) {
                    runLogged("tell what a backup changes") { facts.of(held) }
                }
                card.show(details.getOrDefault(AutoBackupFacts.NONE))
            }
        }
    }
}
