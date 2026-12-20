package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.AppFormat
import com.supernova.launcher.R
import com.supernova.launcher.data.AutoBackupName
import com.supernova.launcher.data.AutoBackupName.Cause

// Nebula: an automatic backup as Automatic backups lists it: when, and
// under it why it was taken and how much was on the home screen, as
// "Before Reset to default · 7 items on home" (U07, U19). An older backup,
// whose name says neither, shows its time alone.
internal object AutoBackupLabels {

    fun of(context: Context, name: String): CharSequence {
        val time = AutoBackupName.time(name) ?: return name
        val cause = AutoBackupName.cause(name)?.let { context.getString(text(it)) }
        val items = AutoBackupName.homeItems(name)?.let {
            context.resources.getQuantityString(R.plurals.auto_backup_home_items, it, it)
        }
        val why = listOfNotNull(cause, items).joinToString(context.getString(R.string.separator))
        val stamp = AppFormat.dateTime(context, time)
        return if (why.isEmpty()) stamp else "$stamp\n$why"
    }

    @StringRes
    fun text(cause: Cause): Int = when (cause) {
        Cause.OPENED -> R.string.auto_backup_opened
        Cause.QUICK_START -> R.string.auto_backup_quick_start
        Cause.RESET -> R.string.auto_backup_reset
        Cause.RESTORE -> R.string.auto_backup_restore
        Cause.SCREEN -> R.string.auto_backup_screen
        Cause.COLORS -> R.string.auto_backup_colors
        Cause.PRESET -> R.string.auto_backup_preset
        Cause.THEME -> R.string.auto_backup_theme
    }
}
