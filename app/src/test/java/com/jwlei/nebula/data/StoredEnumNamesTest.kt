package com.jwlei.nebula.data

import com.jwlei.nebula.feed.FeaturedType
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.modes.EditAction
import com.jwlei.nebula.modes.HomePiece
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.modes.LetterScroll
import com.jwlei.nebula.modes.ListGrow
import com.jwlei.nebula.modes.RowSwipe
import com.jwlei.nebula.search.SearchChip
import com.jwlei.nebula.ui.BadgeStyle
import com.jwlei.nebula.ui.DragWaits
import com.jwlei.nebula.ui.DrawerBarPlacement
import com.jwlei.nebula.ui.DrawerClosing
import com.jwlei.nebula.ui.DrawerGrow
import com.jwlei.nebula.ui.DrawerSortSide
import com.jwlei.nebula.ui.DrawerTabFit
import com.jwlei.nebula.ui.FolderAnimation
import com.jwlei.nebula.ui.HomeOrientation
import com.jwlei.nebula.ui.IndexButtonPlace
import com.jwlei.nebula.ui.IndexFill
import com.jwlei.nebula.ui.LetterPlace
import com.jwlei.nebula.ui.MenuAnimation
import com.jwlei.nebula.ui.MenuHintLook
import com.jwlei.nebula.ui.MenuZone
import com.jwlei.nebula.ui.PopupExtraRow
import com.jwlei.nebula.ui.ReturningHome
import com.jwlei.nebula.ui.SearchAppTab
import com.jwlei.nebula.ui.SearchBarChip
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.SearchWindowAnimation
import com.jwlei.nebula.ui.WallpaperScrollMode
import com.jwlei.nebula.ui.theme.BorderSides
import com.jwlei.nebula.ui.theme.BorderType
import com.jwlei.nebula.ui.theme.ColorPreset
import com.jwlei.nebula.ui.theme.PaletteRole
import com.jwlei.nebula.ui.theme.ShadowDirection
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.widget.ClockStyle
import com.jwlei.nebula.widget.FolderWidgetSettings
import com.jwlei.nebula.widget.own.BatterySettings
import com.jwlei.nebula.widget.own.GlanceSettings
import com.jwlei.nebula.widget.own.MediaSettings
import com.jwlei.nebula.widget.own.PhotoSettings
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: an enum value is stored and backed up as its name, so one renamed
// or removed loses the setting of everyone who chose it, and in some of the
// JSON settings all that is stored beside it.
//
// Both lists were taken from Nebula 0.3.6.1, 26 December 2026. A release that
// adds a value adds its name here; none is ever taken out or changed. A
// setting's value folded into another moves to PrefRegistryTest's MERGED; one
// in the JSON settings needs a test of its own that the old name is read.
class StoredEnumNamesTest {

    private fun assertKept(where: String, stored: List<String>, now: Collection<Enum<*>>) {
        val names = now.map { it.name }
        stored.forEach { assertTrue("$where lost the value $it", it in names) }
    }

    @Test
    fun `every name stored for an enum setting since 0_1_8 is still that value`() {
        val current = Pref.all.filterIsInstance<ChoicePref<*>>().associate { it.key.name to it.choices }
        NAMES_STORED_BY_0_3_6_1.trim().split(Regex("\\s+")).forEach { entry ->
            val (key, names) = entry.split(':')
            val choices = checkNotNull(current[key]) { "$key is no longer an enum setting" }
            assertKept(key, names.split(','), choices)
        }
    }

    @Test
    fun `every enum name stored anywhere else is still that value`() {
        storedElsewhere.forEach { (now, names) -> assertKept(now.first().javaClass.name, names.split(' '), now) }
    }

    private val storedElsewhere: List<Pair<List<Enum<*>>, String>> = listOf(
        // DrawerExtras, with a folder's own look and the drawer dock's gestures.
        FolderWidgetSettings.HeaderAt.entries to
            "TOP_START TOP_CENTER TOP_END BOTTOM_START BOTTOM_CENTER BOTTOM_END",
        FolderAnimation.entries to "GROW FLY UNFOLD FAN",
        FolderOpen.entries to "WINDOW FULL_SCREEN STATIC SAME_ROW IMMERSIVE",
        FolderDirection.entries to "UP DOWN ON_ICON AWAY",
        FolderGrow.entries to "TOP CENTER BOTTOM",
        SwipeIcon.entries to "FIRST_APP PREVIEW",
        DrawerClosing.entries to "SAME DROP_AWAY INTO_DOCK FADE_OUT",
        DrawerGrow.entries to "TOP BOTTOM",
        TopRowPlace.entries to "TOP BOTTOM",
        com.jwlei.nebula.ui.EdgeShade.entries to "NONE TOP BOTTOM BOTH",
        DrawerTabFit.entries to "SWIPE ROWS",
        DrawerSortSide.entries to "START END BAR_START BAR_BESIDE_END BAR_END",
        LetterPlace.entries to "TOP CENTER BOTTOM",
        MenuAnimation.entries to "GROW ROWS UNROLL",
        MenuHintLook.entries to "SOFT_EDGE SOFT_ARROW ARROW_STRIP SCROLLBAR CUT_ROW",
        MenuZone.entries to "TOP BOTTOM",
        ReturningHome.entries to "NONE ICONS_SETTLE ROWS_RISE",
        IconGesture.entries to "UP DOWN LEFT RIGHT DOUBLE_TAP",
        // HomeScreens; a style's gestures are stored as the grid's are.
        LauncherMode.entries to "GRID LIST INDEX",
        ListGrow.entries to "TOP CENTER BOTTOM",
        LetterScroll.entries to "SNAP SMOOTH",
        RowSwipe.entries to "NONE MENU FAVORITE APP_INFO HIDE",
        EditAction.entries to "WIDGETS WALLPAPERS SETTINGS LOCK PAGES",
        Gesture.entries to
            "SWIPE_UP SWIPE_DOWN DOUBLE_TAP PINCH_IN PINCH_OUT TWO_FINGER_SWIPE_UP TWO_FINGER_SWIPE_DOWN " +
            "SWIPE_LEFT SWIPE_RIGHT DOUBLE_TAP_SWIPE_UP DOUBLE_TAP_SWIPE_DOWN TWO_FINGER_ROTATE_CW " +
            "TWO_FINGER_ROTATE_CCW",
        GestureAction.entries to
            "NONE OPEN_DRAWER EXPAND_NOTIFICATIONS OPEN_SETTINGS LOCK_SCREEN DEFAULT_PAGE OPEN_SEARCH " +
            "INDEX_SEARCH RECENTS QUICK_SETTINGS ASSISTANT LAUNCH_APP LAUNCH_SHORTCUT LAUNCH_FOLDER_ITEM " +
            "OPEN_FOLDER TOGGLE_STATUS_BAR TOGGLE_DOCK JUMP_TO_PAGE DESKTOP_PREVIEWS OPEN_FEED VOICE_SEARCH " +
            "PRIVATE_SPACE LAUNCH_INTENT SEARCH_QUERY FLASHLIGHT SCREENSHOT POWER_MENU OPEN_CAMERA " +
            "MEDIA_PLAY_PAUSE MEDIA_NEXT MEDIA_PREVIOUS VOLUME_PANEL SHOW_ALARMS LOCKED_APPS EXPAND_DOCK " +
            "LONG_PRESS OPEN_CHOSEN_FOLDER",
        DragWaits.entries to "QUICK NORMAL SLOW",
        NewAppDot.entries to "HOUR DAY WEEK NEVER",
        // SearchBarConfig
        SearchBarPlacement.entries to "NONE DOCK_ABOVE DOCK_BELOW PERSISTENT TOP WIDGET",
        SearchBarChip.entries to "VOICE ASSISTANT DATE PLAY_STORE SETTINGS LENS",
        DrawerBarPlacement.entries to "TOP BOTTOM HIDDEN",
        DrawerPiece.entries to "SEARCH TABS APPS DOCK",
        IndexButtonPlace.entries to "TABS_START TABS_END BAR_START BAR_BESIDE_END BAR_END",
        SearchWindowAnimation.entries to "FADE BAR",
        // StyleConfig, which a saved theme holds too
        SurfaceId.entries to
            "DRAWER DOCK FOLDER POPUP SEARCH_BAR DRAWER_SEARCH_BAR SETTINGS HOME CARDS INDEX INDEX_TILE " +
            "LETTERS LIST_PANEL LIST_APPS DRAWER_DOCK WIDGETS",
        SurfaceGroup.entries to "PANELS WINDOWS BARS",
        PaletteRole.entries to "PRIMARY SECONDARY NEUTRAL NEUTRAL_VARIANT",
        ColorPreset.entries to
            "DEFAULT SOFT_BLUR MATERIAL_SOLID MATERIAL_HAZE BLACK_GRAPHITE GRAPHITE_GLASS CLEAR_GLASS",
        BorderSides.entries to "ALL TOP BOTTOM TOP_BOTTOM LEFT_RIGHT",
        BorderType.entries to "LINE FADE",
        IndexFill.entries to "TOP CENTER BOTTOM",
        ShadowDirection.entries to "DOWN DOWN_RIGHT RIGHT UP_RIGHT UP UP_LEFT LEFT DOWN_LEFT AROUND",
        // ThemedIconLook and CustomShapeSpec
        ThemedIconLook.Source.entries to "THEME SYSTEM WALLPAPER OWN WHITE BLACK",
        CornerCut.entries to "ROUND SQUIRCLE CUT",
        // The layout: its items, a widget stack and the feed's cards
        ItemType.entries to "APP FOLDER WIDGET SHORTCUT",
        ContainerType.entries to "WORKSPACE DOCK FOLDER",
        StackStyle.Indicator.entries to "DOTS DOTS_TOP NONE",
        FeaturedType.entries to "APP SHORTCUT WIDGET",
        // Nebula's own widgets
        ClockStyle.DatePlace.entries to "BELOW ABOVE BESIDE HIDDEN",
        ClockStyle.DateStyle.entries to "FULL SHORT SHORT_WEEKDAY DAY_MONTH WEEKDAY NUMERIC WITH_YEAR",
        ClockStyle.Align.entries to "START CENTER END",
        ClockStyle.Font.entries to "REGULAR LIGHT THIN MEDIUM BLACK CONDENSED SERIF MONO",
        FolderWidgetSettings.Kind.entries to "HOME DRAWER OWN",
        MediaSettings.Art.entries to "THUMBNAIL BACKGROUND HIDDEN",
        BatterySettings.Style.entries to "RING BAR NUMBER",
        GlanceSettings.Align.entries to "START CENTER END",
        PhotoSettings.Shape.entries to "ROUNDED SQUARE CIRCLE",
        PhotoSettings.Every.entries to "NEVER HALF_HOUR HOUR DAY",
        PhotoSettings.Tap.entries to "NEXT CHOOSE NOTHING",
        // Settings that keep the name as plain text
        BadgeStyle.entries to "DOTS NUMERIC DYNAMIC",
        ReshapeLegacy.entries to "OFF AUTO ON",
        WallpaperScrollMode.entries to "ON OFF REVERSE",
        HomeOrientation.entries to "DEFAULT AUTO_ROTATE PORTRAIT LANDSCAPE",
        PopupExtraRow.entries to
            "HIDE UNINSTALL PLAY_STORE CLOSE_APP RELAUNCH SAVE_APK DRAWER_GROUPS SHORTCUTS LOCK FAVORITES_ROW " +
                "NOTIFICATIONS DRAWER_LOCK APP_INFO REMOVE RESIZE WIDGETS SHARE",
        SearchChip.entries to "PLAY_STORE MAPS YOUTUBE WIKIPEDIA SPOTIFY GOOGLE",
        DrawerGroupType.entries to "TAB FOLDER",
        SearchAppTab.entries to "FREQUENT RECENT NEW_UPDATED",
        // In the layout, as a piece's provider and id
        HomePiece.entries to "LIST LETTERS SEARCH INDEX BAR"
    )

    private companion object {
        // key:NAME,NAME as PrefRegistryTest's NAMES_STORED_BY_0_1_8 has them,
        // and only what that list lacks.
        const val NAMES_STORED_BY_0_3_6_1 = """
        scroll_effect:WHEEL,COLUMNS,SWAP
        unlock_lasts:LEAVE_HOME,MINUTE,FIVE_MINUTES,EVERY_TIME
        drawer_page_effect:SAME_AS_HOME,WHEEL,COLUMNS,SWAP
        drawer_transition:NONE,ROWS_RISE,CIRCLE,FROM_DOCK,FROM_SIDE
        drawer_tab_content:LABEL,ICON,LABEL_AND_ICON
        drawer_tab_align:START,CENTER
        drawer_index_button:OFF,START,END
        drawer_search_show:BAR,INDEX,BOTH
        index_tile_style:FILLED,OUTLINED,PLAIN
        index_tile_shape:ROUNDED,CIRCLE,SQUARE
        drawer_pull_search:OFF,TYPE,INDEX
        drawer_scroll_style:SCROLLBAR,ALPHABET
        drawer_scroll_side:RIGHT,LEFT
        drawer_sort:RECENTLY_USED,CUSTOM
        folder_preview_style:FIRST_IN_FRONT,GRID_AUTO,FIRST_ABOVE,RING_FIVE,FIRST_BESIDE,FIRST_CORNER
        folder_preview_style:FIRST_ARC,HALO,FIRST_BADGE,TWO_OVER_THREE,CAROUSEL,PILE,TRAIL,GRID_NESTED
        folder_glass:OFF,FROSTED,CLEAR,SMOKED
        settings_colors:THEME,NEBULA,BLACK,SYSTEM
        accent_color:SYSTEM,CUSTOM
        label_font:OWN
        search_window_mode:WINDOW_LOW
        launch_animation:ICON_CARD,RISING_CARD,NEIGHBOURS_PART
        dark_status_icons:WALLPAPER
        nav_bar_buttons:STATUS_BAR,AUTO,WALLPAPER,LIGHT,DARK
"""
    }
}
