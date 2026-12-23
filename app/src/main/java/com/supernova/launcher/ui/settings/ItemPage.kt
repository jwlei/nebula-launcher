package com.supernova.launcher.ui.settings

import android.content.Context
import android.view.View
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: the page for one thing on the home screen, opened from its own
// menu: one folder (FolderStylePage) or one widget (WidgetStylePage). Its
// section joins the catalogue's while it is open, kept out of search and the
// main list; the page menu's reset is its own, and its preview draws it.
internal interface ItemPage {
    val section: SettingsSection

    // The toolbar's title: "Folders · Work", "Widgets · Clock".
    fun title(): String

    // What the preview draws, from the committed prefs.
    fun shown(prefs: LauncherPrefs): LauncherPrefs

    // The page menu's Reset.
    fun offerReset(anchor: View)

    // For the intent that opens it and the state a recreate keeps.
    fun key(): String

    // Nebula: the widget its preview shows in place of the sample; none
    // but on a widget's page.
    val widget: com.supernova.launcher.ui.settings.preview.ShownWidget? get() = null

    // Nebula: the folder its preview shows in place of the sample, as it is
    // now; none but on a folder's page.
    fun folder(): com.supernova.launcher.ui.settings.preview.ShownFolder? = null

    // Nebula: Settings is in front again, maybe back from a system screen
    // that gave an access the page asked for.
    fun resumed() = Unit

    // What SettingsActivity hands a page: refresh shows the rows and the
    // preview again after a change kept outside the prefs (a widget's look).
    class Host(
        val context: Context,
        val viewModel: LauncherViewModel,
        val actions: SettingsCatalogue.Actions,
        val resets: SettingsResets,
        val refresh: () -> Unit
    )

    companion object {
        // The page a key names, null for none or one of no page.
        fun of(key: String?, host: Host): ItemPage? {
            WidgetTarget.fromKey(key)?.let { return WidgetStylePage(host, it) }
            return FolderTarget.fromKey(key)?.let {
                FolderStylePage(host.context, host.viewModel, host.actions, it, host.resets)
            }
        }
    }
}
