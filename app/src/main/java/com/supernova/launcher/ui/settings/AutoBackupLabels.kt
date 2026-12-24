package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.AppFormat
import com.supernova.launcher.R
import com.supernova.launcher.data.AutoBackupName
import com.supernova.launcher.data.AutoBackupName.Cause

// Nebula: an automatic backup by its file's name alone: when, and under it
// why it was taken and how much was on the home screen, as "Before Reset to
// default · 7 items on home" (U07, U19). An older backup, whose name says
// neither, shows its time alone. Asked before it is restored; its card
// (AutoBackupCard) shows the parts on their own.
internal object AutoBackupLabels {

    fun of(context: Context, name: String): CharSequence {
        val why = listOfNotNull(cause(context, name), homeItems(context, name))
            .joinToString(context.getString(R.string.separator))
        val stamp = time(context, name)
        return if (why.isEmpty()) stamp else "$stamp\n$why"
    }

    // The file's own name for one that holds no time.
    fun time(context: Context, name: String): String =
        AutoBackupName.time(name)?.let { AppFormat.dateTime(context, it) } ?: name

    fun cause(context: Context, name: String): String? =
        AutoBackupName.cause(name)?.let { context.getString(text(it)) }

    fun homeItems(context: Context, name: String): String? = AutoBackupName.homeItems(name)?.let {
        context.resources.getQuantityString(R.plurals.auto_backup_home_items, it, it)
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
