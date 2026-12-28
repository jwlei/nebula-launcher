package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.CornerCut
import com.supernova.launcher.data.DrawerGroupType
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.data.SmartCategory
import com.supernova.launcher.gesture.Gesture
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.ui.BadgePosition
import com.supernova.launcher.ui.BadgeStyle
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.DrawerSort
import com.supernova.launcher.ui.DrawerTabBar
import com.supernova.launcher.ui.FolderMode
import com.supernova.launcher.ui.FolderBehindParts
import com.supernova.launcher.ui.FolderPreviewStyle
import com.supernova.launcher.ui.FolderScroll
import com.supernova.launcher.ui.DrawerStyle
import com.supernova.launcher.ui.HomeOrientation
import com.supernova.launcher.ui.IndicatorStyle
import com.supernova.launcher.ui.LabelFont
import com.supernova.launcher.ui.LetterPlace
import com.supernova.launcher.ui.AnimationSpeed
import com.supernova.launcher.ui.LaunchAnimation
import com.supernova.launcher.ui.PopupExtraRow
import com.supernova.launcher.ui.ReturningHome
import com.supernova.launcher.ui.ScrollEffect
import com.supernova.launcher.ui.NavBarButtons
import com.supernova.launcher.ui.StatusBarIcons
import com.supernova.launcher.ui.WallpaperScrollMode
import com.supernova.launcher.data.IconGlass
import com.supernova.launcher.data.ReshapeLegacy
import com.supernova.launcher.data.ThemedIconLook
import com.supernova.launcher.ui.SearchBarPlacement
import com.supernova.launcher.ui.theme.AccentColor
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.ThemeMode
import com.supernova.launcher.widget.FolderWidgetSettings.HeaderAt

// User-facing labels for data-layer enums. The whens are exhaustive on
// purpose: a new enum constant fails compilation here until it gets a
// localizable string, and the data layer stays resource-free.
object EnumLabels {

    @StringRes
    fun of(gesture: Gesture): Int = when (gesture) {
        Gesture.SWIPE_UP -> R.string.gesture_swipe_up
        Gesture.SWIPE_DOWN -> R.string.gesture_swipe_down
        Gesture.DOUBLE_TAP -> R.string.gesture_double_tap
        Gesture.PINCH_IN -> R.string.gesture_pinch_in
        Gesture.PINCH_OUT -> R.string.gesture_pinch_out
        Gesture.TWO_FINGER_SWIPE_UP -> R.string.gesture_two_finger_swipe_up
        Gesture.TWO_FINGER_SWIPE_DOWN -> R.string.gesture_two_finger_swipe_down
        Gesture.SWIPE_LEFT -> R.string.gesture_swipe_left
        Gesture.SWIPE_RIGHT -> R.string.gesture_swipe_right
        Gesture.DOUBLE_TAP_SWIPE_UP -> R.string.gesture_double_tap_swipe_up
        Gesture.DOUBLE_TAP_SWIPE_DOWN -> R.string.gesture_double_tap_swipe_down
        Gesture.TWO_FINGER_ROTATE_CW -> R.string.gesture_rotate_cw
        Gesture.TWO_FINGER_ROTATE_CCW -> R.string.gesture_rotate_ccw
    }

    @StringRes
    fun of(action: GestureAction): Int = when (action) {
        GestureAction.NONE -> R.string.action_none
        GestureAction.SEARCH_QUERY -> R.string.action_open_search
        GestureAction.OPEN_DRAWER -> R.string.action_open_drawer
        GestureAction.EXPAND_NOTIFICATIONS -> R.string.action_open_notifications
        GestureAction.OPEN_SETTINGS -> R.string.action_open_settings
        GestureAction.LOCK_SCREEN -> R.string.action_lock_screen
        GestureAction.DEFAULT_PAGE -> R.string.action_default_page
        GestureAction.OPEN_SEARCH -> R.string.action_open_search
        GestureAction.INDEX_SEARCH -> R.string.action_index_search
        GestureAction.RECENTS -> R.string.action_recents
        GestureAction.QUICK_SETTINGS -> R.string.action_quick_settings
        GestureAction.ASSISTANT -> R.string.action_assistant
        GestureAction.LAUNCH_APP -> R.string.action_launch_app
        GestureAction.LAUNCH_SHORTCUT -> R.string.action_launch_shortcut
        GestureAction.LAUNCH_FOLDER_ITEM -> R.string.action_first_item_in_folder
        GestureAction.OPEN_FOLDER -> R.string.open_folder
        GestureAction.TOGGLE_STATUS_BAR -> R.string.action_show_hide_status_bar
        GestureAction.TOGGLE_DOCK -> R.string.action_show_hide_dock
        GestureAction.JUMP_TO_PAGE -> R.string.action_jump_to_page
        GestureAction.DESKTOP_PREVIEWS -> R.string.page_overview
        GestureAction.OPEN_FEED -> R.string.action_open_the_feed
        GestureAction.VOICE_SEARCH -> R.string.action_voice_search
        GestureAction.PRIVATE_SPACE -> R.string.action_private_space
        GestureAction.LAUNCH_INTENT -> R.string.action_launch_shortcut
        // Nebula: the phone's own controls.
        GestureAction.FLASHLIGHT,
        GestureAction.SCREENSHOT,
        GestureAction.POWER_MENU,
        GestureAction.OPEN_CAMERA,
        GestureAction.MEDIA_PLAY_PAUSE,
        GestureAction.MEDIA_NEXT,
        GestureAction.MEDIA_PREVIOUS,
        GestureAction.VOLUME_PANEL,
        GestureAction.SHOW_ALARMS,
        GestureAction.LOCKED_APPS -> com.supernova.launcher.ui.DeviceActionRunner.label(action)
    }

    @StringRes
    fun of(speed: AnimationSpeed): Int = when (speed) {
        AnimationSpeed.RELAXED -> R.string.anim_speed_relaxed
        AnimationSpeed.FAST -> R.string.anim_speed_fast
    }

    @StringRes
    fun of(animation: LaunchAnimation): Int = when (animation) {
        LaunchAnimation.SYSTEM -> R.string.anim_system
        LaunchAnimation.ADAPTIVE_ICON -> R.string.anim_adaptive_icon
        LaunchAnimation.CIRCLE -> R.string.anim_circle
        LaunchAnimation.REVEAL -> R.string.anim_reveal
        LaunchAnimation.SLIDE_UP -> R.string.anim_slide_up
        LaunchAnimation.ZOOM -> R.string.anim_zoom
        LaunchAnimation.SLIDE_LEFT -> R.string.anim_slide_left
        LaunchAnimation.ICON_CARD -> R.string.anim_icon_card
        LaunchAnimation.RISING_CARD -> R.string.anim_rising_card
        LaunchAnimation.NEIGHBOURS_PART -> R.string.anim_neighbours_part
    }

    fun of(returning: ReturningHome): Int = when (returning) {
        ReturningHome.NONE -> R.string.option_none
        ReturningHome.ICONS_SETTLE -> R.string.returning_icons_settle
        ReturningHome.ROWS_RISE -> R.string.returning_rows_rise
    }

    // LIGHT means the light-bar appearance flag (dark icons) and vice versa;
    // labels speak the user's language, not the flag's.
    @StringRes
    fun of(icons: StatusBarIcons): Int = when (icons) {
        StatusBarIcons.AUTO -> R.string.status_icons_auto
        StatusBarIcons.WALLPAPER -> R.string.status_icons_wallpaper
        StatusBarIcons.LIGHT -> R.string.status_icons_dark
        StatusBarIcons.DARK -> R.string.status_icons_light
    }

    @StringRes
    fun of(buttons: NavBarButtons): Int = when (buttons) {
        NavBarButtons.STATUS_BAR -> R.string.nav_buttons_status_bar
        NavBarButtons.AUTO -> R.string.status_icons_auto
        NavBarButtons.WALLPAPER -> R.string.status_icons_wallpaper
        NavBarButtons.LIGHT -> R.string.status_icons_dark
        NavBarButtons.DARK -> R.string.status_icons_light
    }

    @StringRes
    fun of(chip: com.supernova.launcher.search.SearchChip): Int = when (chip) {
        com.supernova.launcher.search.SearchChip.PLAY_STORE -> R.string.chip_play_store
        com.supernova.launcher.search.SearchChip.MAPS -> R.string.chip_maps
        com.supernova.launcher.search.SearchChip.YOUTUBE -> R.string.chip_youtube
        com.supernova.launcher.search.SearchChip.WIKIPEDIA -> R.string.chip_wikipedia
        com.supernova.launcher.search.SearchChip.SPOTIFY -> R.string.chip_spotify
        com.supernova.launcher.search.SearchChip.GOOGLE -> R.string.chip_google
    }

    @StringRes
    fun of(shade: com.supernova.launcher.ui.EdgeShade): Int = when (shade) {
        com.supernova.launcher.ui.EdgeShade.NONE -> R.string.option_none
        com.supernova.launcher.ui.EdgeShade.TOP -> R.string.tab_bar_top
        com.supernova.launcher.ui.EdgeShade.BOTTOM -> R.string.tab_bar_bottom
        com.supernova.launcher.ui.EdgeShade.BOTH -> R.string.edge_shade_both
    }

    @StringRes
    fun of(row: PopupExtraRow): Int = when (row) {
        PopupExtraRow.HIDE -> R.string.hide_app
        PopupExtraRow.UNINSTALL -> R.string.uninstall
        PopupExtraRow.PLAY_STORE -> R.string.popup_row_store
        PopupExtraRow.CLOSE_APP -> R.string.popup_row_close_app
        PopupExtraRow.RELAUNCH -> R.string.popup_row_relaunch
        PopupExtraRow.SAVE_APK -> R.string.popup_row_save_apk
        PopupExtraRow.DRAWER_GROUPS -> R.string.drawer_tabs_folders
        PopupExtraRow.SHORTCUTS -> R.string.popup_row_shortcuts
        PopupExtraRow.LOCK -> R.string.lock_app
        PopupExtraRow.FAVORITES_ROW -> R.string.top_row_pin
    }

    @StringRes
    fun of(shape: IconShape): Int = when (shape) {
        IconShape.SYSTEM -> R.string.shape_system
        IconShape.CIRCLE -> R.string.shape_circle
        IconShape.SQUIRCLE -> R.string.shape_squircle
        IconShape.ROUNDED_SQUARE -> R.string.shape_rounded_square
        IconShape.SQUARE -> R.string.shape_square
        IconShape.TEARDROP -> R.string.shape_teardrop
        IconShape.HEXAGON -> R.string.shape_hexagon
        IconShape.PEBBLE -> R.string.shape_pebble
        IconShape.VESSEL -> R.string.shape_vessel
        IconShape.PENTAGON -> R.string.shape_pentagon
        IconShape.HEXAGON_ROUNDED -> R.string.shape_hexagon_rounded
        IconShape.HEPTAGON -> R.string.shape_heptagon
        IconShape.OCTAGON -> R.string.shape_octagon
        IconShape.CROP -> R.string.shape_crop
        IconShape.FLOWER -> R.string.shape_flower
        IconShape.PLATFORM -> R.string.shape_platform
        IconShape.CUSTOM -> R.string.shape_custom
    }

    @StringRes
    fun of(cut: CornerCut): Int = when (cut) {
        CornerCut.ROUND -> R.string.corner_round
        CornerCut.SQUIRCLE -> R.string.corner_squircle
        CornerCut.CUT -> R.string.corner_cut
    }

    @StringRes
    fun of(style: BadgeStyle): Int = when (style) {
        BadgeStyle.DOTS -> R.string.badge_style_dots
        BadgeStyle.NUMERIC -> R.string.badge_style_number
        BadgeStyle.DYNAMIC -> R.string.badge_style_sender
    }

    @StringRes
    fun of(mode: ThemeMode): Int = when (mode) {
        ThemeMode.SYSTEM -> R.string.theme_system
        ThemeMode.LIGHT -> R.string.theme_light
        ThemeMode.DARK -> R.string.theme_dark
        ThemeMode.AUTO -> R.string.theme_auto
        ThemeMode.SCHEDULE -> R.string.theme_schedule
    }

    @StringRes
    fun of(accent: AccentColor): Int = when (accent) {
        AccentColor.BLUE -> R.string.accent_blue
        AccentColor.INDIGO -> R.string.accent_indigo
        AccentColor.PURPLE -> R.string.accent_purple
        AccentColor.PINK -> R.string.accent_pink
        AccentColor.RED -> R.string.accent_red
        AccentColor.ORANGE -> R.string.accent_orange
        AccentColor.AMBER -> R.string.accent_amber
        AccentColor.GREEN -> R.string.accent_green
        AccentColor.TEAL -> R.string.accent_teal
        AccentColor.CYAN -> R.string.accent_cyan
        AccentColor.SYSTEM -> R.string.accent_system
        AccentColor.CUSTOM -> R.string.accent_custom
    }

    @StringRes
    fun of(position: BadgePosition): Int = when (position) {
        BadgePosition.TOP_RIGHT -> R.string.pos_top_right
        BadgePosition.TOP_LEFT -> R.string.pos_top_left
        BadgePosition.BOTTOM_RIGHT -> R.string.pos_bottom_right
        BadgePosition.BOTTOM_LEFT -> R.string.pos_bottom_left
    }

    @StringRes
    fun of(style: FolderPreviewStyle): Int = when (style) {
        FolderPreviewStyle.GRID -> R.string.preview_grid
        FolderPreviewStyle.STACK -> R.string.preview_stack
        FolderPreviewStyle.FAN -> R.string.preview_fan
        FolderPreviewStyle.LINE -> R.string.preview_line
        FolderPreviewStyle.RADIAL -> R.string.preview_radial
        FolderPreviewStyle.RADIAL_DENSE -> R.string.preview_radial_dense
        FolderPreviewStyle.GRID_3X3 -> R.string.preview_grid_3x3
        FolderPreviewStyle.FIRST_IN_FRONT -> R.string.folder_icon_first_front
        FolderPreviewStyle.GRID_AUTO -> R.string.folder_icon_grid_auto
        FolderPreviewStyle.FIRST_ABOVE -> R.string.folder_icon_first_above
        FolderPreviewStyle.RING_FIVE -> R.string.folder_icon_ring_five
        else -> LATER_FOLDER_STYLES.getValue(style)
    }

    // Nebula: the rest of them (a test holds that none is missing); one when
    // is too long for them all.
    private val LATER_FOLDER_STYLES = mapOf(
        FolderPreviewStyle.FIRST_BESIDE to R.string.folder_icon_first_beside,
        FolderPreviewStyle.FIRST_CORNER to R.string.folder_icon_first_corner,
        FolderPreviewStyle.FIRST_ARC to R.string.folder_icon_first_arc,
        FolderPreviewStyle.HALO to R.string.folder_icon_halo,
        FolderPreviewStyle.FIRST_BADGE to R.string.folder_icon_first_badge,
        FolderPreviewStyle.TWO_OVER_THREE to R.string.folder_icon_two_over_three,
        FolderPreviewStyle.CAROUSEL to R.string.folder_icon_carousel,
        FolderPreviewStyle.PILE to R.string.folder_icon_pile,
        FolderPreviewStyle.TRAIL to R.string.folder_icon_trail,
        FolderPreviewStyle.GRID_NESTED to R.string.folder_icon_grid_nested
    )

    @StringRes
    fun of(apps: com.supernova.launcher.data.FolderArrangement): Int =
        if (apps.firstLarger) R.string.folder_icon_first_larger else of(apps.style)

    @StringRes
    fun of(icon: com.supernova.launcher.data.SwipeIcon): Int = when (icon) {
        com.supernova.launcher.data.SwipeIcon.FIRST_APP -> R.string.swipe_icon_first
        com.supernova.launcher.data.SwipeIcon.PREVIEW -> R.string.swipe_icon_preview
    }

    @StringRes
    fun of(mode: FolderMode): Int = when (mode) {
        FolderMode.WINDOW -> R.string.folder_mode_window
        FolderMode.IMMERSIVE -> R.string.folder_mode_immersive
    }

    @StringRes
    fun of(scroll: FolderScroll): Int = when (scroll) {
        FolderScroll.VERTICAL -> R.string.folder_scroll_vertical
        FolderScroll.HORIZONTAL -> R.string.folder_scroll_horizontal
    }

    // Nebula: Folders' Behind folders.
    @StringRes
    fun of(parts: FolderBehindParts): Int = when (parts) {
        FolderBehindParts.NOTHING -> R.string.folder_behind_nothing
        FolderBehindParts.DARKEN -> R.string.folder_behind_darken
        FolderBehindParts.BLUR -> R.string.folder_behind_blurred
        FolderBehindParts.DARKEN_AND_BLUR -> R.string.folder_behind_darken_blur
    }

    @StringRes
    fun of(bar: DrawerTabBar): Int = when (bar) {
        DrawerTabBar.TOP -> R.string.tab_bar_top
        DrawerTabBar.BOTTOM -> R.string.tab_bar_bottom
        DrawerTabBar.NONE -> R.string.tab_bar_none
    }

    @StringRes
    fun of(style: com.supernova.launcher.ui.DrawerTabStyle): Int = when (style) {
        com.supernova.launcher.ui.DrawerTabStyle.CLASSIC -> R.string.tab_style_classic
        com.supernova.launcher.ui.DrawerTabStyle.BUBBLE -> R.string.tab_style_bubble
        com.supernova.launcher.ui.DrawerTabStyle.LINE -> R.string.indicator_line
    }

    @StringRes
    fun of(content: com.supernova.launcher.ui.DrawerTabContent): Int = when (content) {
        com.supernova.launcher.ui.DrawerTabContent.LABEL -> R.string.tab_content_label
        com.supernova.launcher.ui.DrawerTabContent.ICON -> R.string.tab_content_icon
        com.supernova.launcher.ui.DrawerTabContent.LABEL_AND_ICON -> R.string.tab_content_both
    }

    @StringRes
    fun of(align: com.supernova.launcher.ui.DrawerTabAlign): Int = when (align) {
        com.supernova.launcher.ui.DrawerTabAlign.START -> R.string.tab_align_start
        com.supernova.launcher.ui.DrawerTabAlign.CENTER -> R.string.tab_align_center
    }

    @StringRes
    fun of(fit: com.supernova.launcher.ui.DrawerTabFit): Int = when (fit) {
        com.supernova.launcher.ui.DrawerTabFit.SWIPE -> R.string.tab_fit_swipe
        com.supernova.launcher.ui.DrawerTabFit.ROWS -> R.string.tab_fit_rows
    }

    @StringRes
    fun of(style: com.supernova.launcher.ui.DrawerScrollStyle): Int = when (style) {
        com.supernova.launcher.ui.DrawerScrollStyle.SCROLLBAR -> R.string.scroll_style_bar
        com.supernova.launcher.ui.DrawerScrollStyle.ALPHABET -> R.string.scroll_style_alphabet
    }

    fun of(side: com.supernova.launcher.ui.DrawerScrollSide): Int = when (side) {
        com.supernova.launcher.ui.DrawerScrollSide.RIGHT -> R.string.side_right
        com.supernova.launcher.ui.DrawerScrollSide.LEFT -> R.string.side_left
    }

    fun of(button: com.supernova.launcher.ui.DrawerIndexButton): Int = when (button) {
        com.supernova.launcher.ui.DrawerIndexButton.OFF -> R.string.mode_off
        com.supernova.launcher.ui.DrawerIndexButton.START -> R.string.index_button_start
        com.supernova.launcher.ui.DrawerIndexButton.END -> R.string.index_button_end
    }

    @StringRes
    fun of(group: com.supernova.launcher.ui.theme.SurfaceGroup): Int = when (group) {
        com.supernova.launcher.ui.theme.SurfaceGroup.PANELS -> R.string.general_panels
        com.supernova.launcher.ui.theme.SurfaceGroup.WINDOWS -> R.string.general_windows
        com.supernova.launcher.ui.theme.SurfaceGroup.BARS -> R.string.general_bars
    }

    // The surfaces a general style covers, for its row's subtitle.
    @StringRes
    fun membersOf(group: com.supernova.launcher.ui.theme.SurfaceGroup): Int = when (group) {
        com.supernova.launcher.ui.theme.SurfaceGroup.PANELS -> R.string.general_panels_members
        com.supernova.launcher.ui.theme.SurfaceGroup.WINDOWS -> R.string.general_windows_members
        com.supernova.launcher.ui.theme.SurfaceGroup.BARS -> R.string.general_bars_members
    }

    @StringRes
    fun of(style: com.supernova.launcher.ui.IndexTileStyle): Int = when (style) {
        com.supernova.launcher.ui.IndexTileStyle.FILLED -> R.string.index_tile_filled
        com.supernova.launcher.ui.IndexTileStyle.OUTLINED -> R.string.index_tile_outlined
        com.supernova.launcher.ui.IndexTileStyle.PLAIN -> R.string.index_tile_plain
    }

    @StringRes
    fun of(fill: com.supernova.launcher.ui.IndexFill): Int = when (fill) {
        com.supernova.launcher.ui.IndexFill.TOP -> R.string.tab_bar_top
        com.supernova.launcher.ui.IndexFill.CENTER -> R.string.tab_align_center
        com.supernova.launcher.ui.IndexFill.BOTTOM -> R.string.tab_bar_bottom
    }

    fun of(shape: com.supernova.launcher.ui.IndexTileShape): Int = when (shape) {
        com.supernova.launcher.ui.IndexTileShape.ROUNDED -> R.string.index_tile_rounded
        com.supernova.launcher.ui.IndexTileShape.CIRCLE -> R.string.index_tile_circle
        com.supernova.launcher.ui.IndexTileShape.SQUARE -> R.string.index_tile_square
    }

    @StringRes
    fun of(category: SmartCategory): Int = when (category) {
        SmartCategory.GAMES -> R.string.category_games
        SmartCategory.ENTERTAINMENT -> R.string.category_entertainment
        SmartCategory.IMAGE -> R.string.category_image
        SmartCategory.SOCIAL -> R.string.category_social
        SmartCategory.NEWS -> R.string.category_news
        SmartCategory.MAPS -> R.string.category_maps
        SmartCategory.PRODUCTIVITY -> R.string.category_productivity
        SmartCategory.FINANCE -> R.string.category_finance
        SmartCategory.SHOPPING -> R.string.category_shopping
        SmartCategory.HEALTH -> R.string.category_health
        SmartCategory.TOOLS -> R.string.category_tools
    }

    @StringRes
    fun of(style: DrawerStyle): Int = when (style) {
        DrawerStyle.VERTICAL_GRID -> R.string.style_vertical_grid
        DrawerStyle.PAGED_GRID -> R.string.style_paged_grid
        DrawerStyle.VERTICAL_LIST -> R.string.style_vertical_list
    }

    @StringRes
    fun of(transition: com.supernova.launcher.ui.DrawerTransition): Int = when (transition) {
        com.supernova.launcher.ui.DrawerTransition.SLIDE_UP -> R.string.transition_slide_up
        com.supernova.launcher.ui.DrawerTransition.ZOOM -> R.string.transition_zoom
        com.supernova.launcher.ui.DrawerTransition.FADE -> R.string.transition_fade
        com.supernova.launcher.ui.DrawerTransition.NONE -> R.string.effect_none
        com.supernova.launcher.ui.DrawerTransition.ROWS_RISE -> R.string.drawer_opening_rows
        com.supernova.launcher.ui.DrawerTransition.CIRCLE -> R.string.drawer_opening_circle
        com.supernova.launcher.ui.DrawerTransition.FROM_DOCK -> R.string.drawer_opening_dock
        com.supernova.launcher.ui.DrawerTransition.FROM_SIDE -> R.string.drawer_opening_side
    }

    @StringRes
    fun of(closing: com.supernova.launcher.ui.DrawerClosing): Int = when (closing) {
        com.supernova.launcher.ui.DrawerClosing.SAME -> R.string.drawer_closing_same
        com.supernova.launcher.ui.DrawerClosing.DROP_AWAY -> R.string.drawer_closing_drop
        com.supernova.launcher.ui.DrawerClosing.INTO_DOCK -> R.string.drawer_closing_dock
        com.supernova.launcher.ui.DrawerClosing.FADE_OUT -> R.string.drawer_closing_fade
    }

    // Nebula: how a floating search window comes.
    @StringRes
    fun of(animation: com.supernova.launcher.ui.SearchWindowAnimation): Int = when (animation) {
        com.supernova.launcher.ui.SearchWindowAnimation.FADE -> R.string.search_window_animation_fade
        com.supernova.launcher.ui.SearchWindowAnimation.BAR -> R.string.search_window_animation_bar
    }

    // Nebula: how a folder's window opens and closes.
    @StringRes
    fun of(animation: com.supernova.launcher.ui.FolderAnimation): Int = when (animation) {
        com.supernova.launcher.ui.FolderAnimation.GROW -> R.string.folder_animation_grow
        com.supernova.launcher.ui.FolderAnimation.FLY -> R.string.folder_animation_fly
        com.supernova.launcher.ui.FolderAnimation.UNFOLD -> R.string.folder_animation_unfold
        com.supernova.launcher.ui.FolderAnimation.FAN -> R.string.folder_animation_fan
    }

    // Nebula: where the drawer's folders go in its list.
    @StringRes
    fun of(place: com.supernova.launcher.ui.DrawerFolderPlace): Int = when (place) {
        com.supernova.launcher.ui.DrawerFolderPlace.TOP -> R.string.folder_place_top
        com.supernova.launcher.ui.DrawerFolderPlace.LETTER_FIRST -> R.string.folder_place_letter_first
        com.supernova.launcher.ui.DrawerFolderPlace.LETTER_SORTED -> R.string.folder_place_letter_sorted
    }

    fun of(sort: DrawerSort): Int = when (sort) {
        DrawerSort.ALPHA -> R.string.sort_alpha
        DrawerSort.ALPHA_REVERSE -> R.string.sort_alpha_reverse
        DrawerSort.INSTALL_DATE -> R.string.sort_install
        DrawerSort.MOST_USED -> R.string.sort_most_used
        DrawerSort.RECENTLY_USED -> R.string.sort_recently_used
        DrawerSort.CUSTOM -> R.string.sort_custom
    }

    @StringRes
    fun of(style: DockBgStyle): Int = when (style) {
        DockBgStyle.NONE -> R.string.dock_bg_none
        DockBgStyle.ROUNDED -> R.string.dock_bg_rounded
        DockBgStyle.SQUARE -> R.string.dock_bg_square
    }

    @StringRes
    fun of(style: IndicatorStyle): Int = when (style) {
        IndicatorStyle.NONE -> R.string.indicator_none
        IndicatorStyle.DOTS -> R.string.indicator_dots
        IndicatorStyle.LINE -> R.string.indicator_line
    }

    @StringRes
    fun of(orientation: HomeOrientation, wide: Boolean = false): Int = when (orientation) {
        HomeOrientation.DEFAULT -> if (wide) R.string.orientation_default_tablet else R.string.orientation_default
        HomeOrientation.AUTO_ROTATE -> R.string.orientation_auto_rotate
        HomeOrientation.PORTRAIT -> R.string.orientation_portrait
        HomeOrientation.LANDSCAPE -> R.string.orientation_landscape
    }

    @StringRes
    fun of(mode: WallpaperScrollMode): Int = when (mode) {
        WallpaperScrollMode.ON -> R.string.mode_on
        WallpaperScrollMode.OFF -> R.string.mode_off
        WallpaperScrollMode.REVERSE -> R.string.wallpaper_scroll_reverse
    }

    @StringRes
    fun of(glass: IconGlass): Int = when (glass) {
        IconGlass.OFF -> R.string.mode_off
        IconGlass.FROSTED -> R.string.icon_glass_frosted
        IconGlass.CLEAR -> R.string.icon_glass_clear
        IconGlass.SMOKED -> R.string.icon_glass_smoked
    }

    @StringRes
    fun of(mode: ReshapeLegacy): Int = when (mode) {
        ReshapeLegacy.OFF -> R.string.old_style_as_is
        ReshapeLegacy.AUTO -> R.string.old_style_same_size
        ReshapeLegacy.ON -> R.string.old_style_plate
    }

    // Nebula: where the themed icons' colours come from (ThemedIconRows).
    @StringRes
    fun of(source: ThemedIconLook.Source): Int = when (source) {
        ThemedIconLook.Source.THEME -> R.string.themed_icon_from_theme
        ThemedIconLook.Source.SYSTEM -> R.string.palette_phone
        ThemedIconLook.Source.WALLPAPER -> R.string.palette_from_wallpaper
        ThemedIconLook.Source.OWN -> R.string.palette_one_color
        ThemedIconLook.Source.WHITE -> R.string.color_white
        ThemedIconLook.Source.BLACK -> R.string.color_black
    }

    @StringRes
    fun of(style: com.supernova.launcher.ui.PopupMenuStyle): Int = when (style) {
        com.supernova.launcher.ui.PopupMenuStyle.BLOCK -> R.string.popup_shape_panel
        com.supernova.launcher.ui.PopupMenuStyle.PILLS -> R.string.popup_shape_pills
        com.supernova.launcher.ui.PopupMenuStyle.ANDROID12 -> R.string.popup_shape_roomy
    }

    @StringRes
    fun of(surface: SurfaceId): Int = when (surface) {
        SurfaceId.DRAWER -> R.string.settings_section_drawer
        SurfaceId.DOCK -> R.string.settings_section_dock
        SurfaceId.FOLDER -> R.string.settings_section_folders
        SurfaceId.POPUP -> R.string.style_popup
        SurfaceId.SEARCH_BAR -> R.string.desktop_search_bar
        SurfaceId.DRAWER_SEARCH_BAR -> R.string.drawer_search_bar
        SurfaceId.SETTINGS -> R.string.settings
        SurfaceId.HOME -> R.string.settings_section_home
        SurfaceId.CARDS -> R.string.surface_feed_cards
        SurfaceId.INDEX -> R.string.action_index_search
        SurfaceId.INDEX_TILE -> R.string.index_tiles
        SurfaceId.DRAWER_DOCK -> R.string.drawer_dock
        SurfaceId.WIDGETS, SurfaceId.LETTERS, SurfaceId.LIST_PANEL, SurfaceId.LIST_APPS -> ofList(surface)
    }

    // The A-Z list's own surfaces.
    private fun ofList(surface: SurfaceId): Int = when (surface) {
        SurfaceId.WIDGETS -> R.string.widgets_page
        SurfaceId.LIST_PANEL -> R.string.list_panel_named
        SurfaceId.LIST_APPS -> R.string.list_container_named
        else -> R.string.list_letters
    }

    @StringRes
    fun of(effect: ScrollEffect): Int = when (effect) {
        ScrollEffect.NONE -> R.string.effect_none
        ScrollEffect.SIMPLE -> R.string.effect_simple
        ScrollEffect.ZOOM -> R.string.effect_zoom
        ScrollEffect.ACCORDION -> R.string.effect_accordion
        ScrollEffect.FLIP -> R.string.effect_flip
        ScrollEffect.DEPTH -> R.string.effect_depth
        ScrollEffect.CUBE -> R.string.effect_cube
        ScrollEffect.CARD_STACK -> R.string.effect_card_stack
        ScrollEffect.TABLET -> R.string.effect_tablet
        ScrollEffect.REVOLVING_DOOR -> R.string.effect_revolving_door
        ScrollEffect.FLIP_VERTICAL -> R.string.effect_flip_vertical
        ScrollEffect.IN_AND_OUT -> R.string.effect_in_and_out
        ScrollEffect.GLASS -> R.string.effect_glass
        ScrollEffect.WIPE -> R.string.effect_wipe
        ScrollEffect.ZOOM_FADE -> R.string.effect_zoom_fade
        ScrollEffect.THROW -> R.string.effect_throw
        ScrollEffect.WHEEL -> R.string.effect_wheel
        ScrollEffect.COLUMNS -> R.string.effect_columns
        ScrollEffect.SWAP -> R.string.effect_swap
    }

    @StringRes
    fun of(placement: SearchBarPlacement): Int = when (placement) {
        SearchBarPlacement.NONE -> R.string.mode_off
        SearchBarPlacement.DOCK_ABOVE -> R.string.search_bar_above_dock
        SearchBarPlacement.DOCK_BELOW -> R.string.search_bar_below_dock
        SearchBarPlacement.PERSISTENT -> R.string.search_bar_persistent
        SearchBarPlacement.TOP -> R.string.search_bar_top
        SearchBarPlacement.WIDGET -> R.string.search_bar_widget
    }

    // Nebula: as Settings names it: Top and Bottom as the drawer's bar has
    // them, Placed freely, and a bar still stored as Below dock is Bottom
    // (SearchBarPlacement.offered).
    @StringRes
    fun offered(placement: SearchBarPlacement): Int = when (placement.offered) {
        SearchBarPlacement.TOP -> R.string.tab_bar_top
        SearchBarPlacement.PERSISTENT -> R.string.tab_bar_bottom
        // The bar itself on the page, as its menu's Place freely puts it:
        // "widget" is the one that can stand in for the bar.
        SearchBarPlacement.WIDGET -> R.string.search_bar_free
        else -> of(placement)
    }

    @StringRes
    fun of(font: LabelFont): Int = when (font) {
        LabelFont.DEFAULT -> R.string.font_default
        LabelFont.CONDENSED -> R.string.font_condensed
        LabelFont.SERIF -> R.string.font_serif
        LabelFont.MONOSPACE -> R.string.font_monospace
        LabelFont.OWN -> R.string.font_custom
    }

    @StringRes
    fun of(place: LetterPlace): Int = when (place) {
        LetterPlace.TOP -> R.string.folder_place_top
        LetterPlace.CENTER -> R.string.letter_place_middle
        LetterPlace.BOTTOM -> R.string.letter_place_bottom
    }

    // Nebula: the long-press menu's scroll hint.
    @StringRes
    fun of(look: com.supernova.launcher.ui.MenuHintLook): Int = when (look) {
        com.supernova.launcher.ui.MenuHintLook.SOFT_EDGE -> R.string.menu_hint_soft_edge
        com.supernova.launcher.ui.MenuHintLook.SOFT_ARROW -> R.string.menu_hint_soft_arrow
        com.supernova.launcher.ui.MenuHintLook.ARROW_STRIP -> R.string.menu_hint_arrow_strip
        com.supernova.launcher.ui.MenuHintLook.SCROLLBAR -> R.string.menu_hint_scrollbar
        com.supernova.launcher.ui.MenuHintLook.CUT_ROW -> R.string.menu_hint_cut_row
    }

    // Nebula: how the long-press menu opens.
    @StringRes
    fun of(animation: com.supernova.launcher.ui.MenuAnimation): Int = when (animation) {
        com.supernova.launcher.ui.MenuAnimation.GROW -> R.string.menu_animation_grow
        com.supernova.launcher.ui.MenuAnimation.ROWS -> R.string.menu_animation_rows
        com.supernova.launcher.ui.MenuAnimation.UNROLL -> R.string.menu_animation_unroll
    }

    // Nebula: a Folder widget's header, and the name on an open folder's card.
    @StringRes
    fun of(at: HeaderAt): Int = when (at) {
        HeaderAt.TOP_START -> R.string.widget_folder_top_start
        HeaderAt.TOP_CENTER -> R.string.widget_folder_top_center
        HeaderAt.TOP_END -> R.string.widget_folder_top_end
        HeaderAt.BOTTOM_START -> R.string.widget_folder_bottom_start
        HeaderAt.BOTTOM_CENTER -> R.string.widget_folder_bottom_center
        HeaderAt.BOTTOM_END -> R.string.widget_folder_bottom_end
    }
}
