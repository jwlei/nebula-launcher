package com.jwlei.nebula.ui.settings

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Nebula: every settings row that stores something can say it isn't at its
// default, or Changed settings never lists it and Reset this page leaves it.
// A Toggle and a Slider can by themselves, and so can the catalogue's choice
// and colour rows; a Row or a StyleTarget built by hand has to be given its
// reset (resettable). The catalogue needs a phone to be built, so this goes
// through the sources: each such row has a reset or is listed here, with why.
class ResetCoverageTest {

    private val main = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }
    private val settings = File(main, "java/com/jwlei/nebula/ui/settings")

    // Rows that store nothing: a tap opens, runs or explains something.
    private val storeNothing = setOf(
        "BackdropSettings.kt backdrop_capture",
        "FeedCardRows.kt cards_add",
        "FeedCardRows.kt cards_order_note",
        "FolderOpenRows.kt folder_own_styles_reset",
        "FolderStylePage.kt folder_style_reset",
        "GestureServiceRow.kt gestures_need_accessibility",
        "GlanceAccess.kt title",
        "HiddenAppsPage.kt no_screen_lock",
        "HowToRow.kt title",
        "BadgesPage.kt badge_test",
        "KindStyleRow.kt titleText",
        "LauncherSettingsPage.kt default_launcher",
        "LauncherSettingsPage.kt restart_link",
        "LauncherSettingsPage.kt translation_ai_title",
        "MenuItemsPage.kt popup_menu_rows",
        "NoticeRow.kt titleText",
        "ScreenLayoutRows.kt restart",
        "SeeAlso.kt title",
        "SettingsCatalogue.kt about_feedback",
        "SettingsCatalogue.kt about_license",
        "SettingsCatalogue.kt about_privacy",
        "SettingsCatalogue.kt about_source",
        "SettingsCatalogue.kt about_whats_new",
        "SettingsCatalogue.kt auto_backups",
        "SettingsCatalogue.kt changed_settings",
        "SettingsCatalogue.kt crash_log",
        "SettingsCatalogue.kt dev_builds",
        "SettingsCatalogue.kt export_backup",
        "SettingsCatalogue.kt import_backup",
        "SettingsCatalogue.kt labs_export_icons",
        "SettingsCatalogue.kt permission_asks_reset",
        "SettingsCatalogue.kt quick_start",
        "SettingsCatalogue.kt redraw_icons",
        "SettingsCatalogue.kt reset_colors",
        "SettingsCatalogue.kt reset_custom_icons",
        "SettingsCatalogue.kt reset_hidden_labels",
        "SettingsCatalogue.kt reset_to_default",
        "SettingsCatalogue.kt share_backup",
        // A permission's row, and the one that says what a setting needs.
        "SettingsCatalogue.kt title",
        // The head and the label of a fold.
        "SettingsFold.kt title",
        // Never shown: what the page's rows are nested under.
        "SpacingPage.kt ",
        "WidgetStylePage.kt reset_to_default",
        "YourWidgets.kt titleText"
    )

    // What the user made or picked, which has no default to go back to: a
    // reset would delete it. Or kept by Android, not in the prefs.
    private val contents = setOf(
        "DrawerDockSettings.kt drawer_dock_entries",
        "HiddenAppsPage.kt choose_hidden_apps",
        "HiddenAppsPage.kt choose_private_apps",
        "HomeListPage.kt list_favorites_edit",
        "LauncherSettingsPage.kt app_language",
        "SettingsCatalogue.kt backup_folder",
        "SettingsCatalogue.kt placed_icons",
        "SettingsCatalogue.kt wallpaper_change",
        "StackRows.kt stack_order"
    )

    // Another row lists the change, and its reset takes this one's along.
    private val withAnotherRow = setOf(
        // The border's switch: its reset compares and writes the width.
        "BorderSettings.kt border_thickness",
        // What Default means for every colour is the preset picked last, so
        // a preset, or a theme, is no change of its own.
        "PresetRow.kt presets",
        "PresetRow.kt themes",
        // Part of Search engine's Custom.
        "SettingsCatalogue.kt search_web_custom_url",
        // layered, in the same file, is its reset.
        "ShadowRows.kt shadow_direction",
        // A surface's own colours: its Custom style switch. The two sheets no
        // switch turns on have a reset where they are called (ColorResets).
        "SurfaceRows.kt title",
        // The links on the Theme page to each surface's own page.
        "ThemeCards.kt title"
    )

    // One widget's or one folder's own page: kept with the item, reset there
    // by its own Reset, and not in the settings search.
    private val ofOneItem = setOf(
        "FolderAppearanceRows.kt surface_border_color",
        "FolderAppearanceRows.kt surface_colors",
        "FolderStyleRows.kt title",
        "FolderWidgetRows.kt select_apps",
        "FolderWidgetRows.kt widget_folder_choose",
        "HeldRows.kt title",
        "OwnWidgetRows.kt widget_photo_pick",
        "WidgetEffectRows.kt shadow_direction",
        "WidgetEffectRows.kt widget_look_shadow_color",
        "WidgetLookRows.kt surface_border_color",
        "WidgetLookRows.kt surface_colors",
        "WidgetRoomRows.kt fine_position",
        "WidgetRoomRows.kt title"
    )

    private val without: Set<String> by lazy {
        settings.walk().filter { it.extension == "kt" }.sortedBy { it.name }.flatMap(::unresettable).toSet()
    }

    @Test
    fun `a row that stores something can be listed as changed`() {
        val known = storeNothing + contents + withAnotherRow + ofOneItem
        assertEquals(
            emptyList(), (without - known).sorted(),
            "give the row a reset (resettable), or list it here with why it has none"
        )
    }

    @Test
    fun `every exception is still a row without a reset`() {
        val known = storeNothing + contents + withAnotherRow + ofOneItem
        assertEquals(emptyList(), (known - without).sorted(), "gone, renamed or given a reset: take it off the list")
    }

    @Test
    fun `the scan tells the two apart`() {
        assertTrue(rowsIn(PLAIN).single().reset.not())
        assertTrue(rowsIn(RESET).single().reset)
        assertTrue(rowsIn(RESET_WITHIN).single().reset)
        assertTrue(rowsIn(RESET_OF_ANOTHER).first().reset.not())
    }

    private class Found(val title: String, val reset: Boolean)

    private fun unresettable(file: File): List<String> =
        rowsIn(file.readText()).filterNot { it.reset }.map { "${file.name} ${it.title}" }

    private fun rowsIn(source: String): List<Found> {
        val code = source.replace(TEXT, "\"\"").replace(COMMENT, "")
        return BUILT.findAll(code).map { row ->
            val end = closing(code, row.range.last)
            val title = TITLE.find(code.substring(row.range.last, end))?.value.orEmpty()
            Found(title.substringAfterLast('.'), resets(code, end))
        }.toList()
    }

    // Whether one of the calls made on what ends before from gives it a reset,
    // itself or in its apply.
    private fun resets(code: String, from: Int): Boolean {
        val call = CALL.matchAt(code, from) ?: return false
        val end = closing(code, call.range.last)
        val name = call.groupValues[1]
        val here = name == "resettable" || (name == "apply" && "resettable(" in code.substring(from, end))
        return here || resets(code, LAMBDA.matchAt(code, end)?.let { closing(code, it.range.last) } ?: end)
    }

    // Just past the bracket that closes the one at open.
    private fun closing(code: String, open: Int): Int {
        var depth = 0
        for (at in open until code.length) {
            if (code[at] in "({[") depth++
            if (code[at] in ")}]" && --depth == 0) return at + 1
        }
        error("Nothing closes ${code.substring(open).take(40)}")
    }

    private companion object {
        val TEXT = Regex(""""(?:\\.|[^"\\\n])*"""")
        val COMMENT = Regex("""//[^\n]*|/\*[\s\S]*?\*/""")
        val BUILT = Regex("""SettingItem\.(?:Row|StyleTarget)\(""")
        val TITLE = Regex("""R\.string\.\w+|titles\.\w+|\btitle\w*|\b\w+\.title\b""")
        val CALL = Regex("""\s*\.(\w+)\s*[({]""")
        val LAMBDA = Regex("""[ \t]*\{""")

        const val PLAIN = "SettingItem.Row(R.string.a, onClick = { open(1) }).nested()"
        const val RESET = "SettingItem.Row(\n R.string.a, // ) a note\n onClick = {}\n)\n" +
            " .hiddenWhen { no(it) }\n .resettable(x)"
        const val RESET_WITHIN = "SettingItem.Row(R.string.a).apply { resettable(x) }"
        const val RESET_OF_ANOTHER = "SettingItem.Row(R.string.a), SettingItem.Row(R.string.b).resettable(x)"
    }
}
