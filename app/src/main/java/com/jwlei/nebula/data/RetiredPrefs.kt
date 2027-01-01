package com.jwlei.nebula.data

import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.Preferences
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.ui.BadgeStyle
import com.jwlei.nebula.ui.DrawerPullSearch
import com.jwlei.nebula.ui.HomeOrientation
import com.jwlei.nebula.ui.LockedLook
import com.jwlei.nebula.ui.WallpaperScrollMode
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.intOrNull

// Nebula: settings an earlier version stored that no longer have a field:
// never read, or a flag a newer setting replaced. What one meant is carried
// into the setting that replaced it, once as the store opens (Migration) and
// as a backup is read (fromBackup), so neither changes what is drawn. The
// fields went to make room, while LauncherPrefs was one class at its limit.
object RetiredPrefs {

    private enum class Kind { BOOL, TEXT, INT }

    private val kinds: Map<String, Kind> = mapOf(
        // Never read by anything.
        "search_query_shortcuts" to Kind.BOOL,
        "feed_show_frequent" to Kind.BOOL,
        "feed_show_shortcuts" to Kind.BOOL,
        "feed_shortcut_rows" to Kind.INT,
        "labs_enabled" to Kind.BOOL,
        // Flags a newer setting derived from while that was empty.
        "wallpaper_scroll" to Kind.BOOL,
        "home_rotation" to Kind.BOOL,
        "icon_normalize" to Kind.BOOL,
        "dock_bg_padding" to Kind.BOOL,
        "drawer_isolate_tabs" to Kind.BOOL,
        "badge_counts" to Kind.BOOL,
        "home_search" to Kind.BOOL,
        "popup_locked_rows" to Kind.BOOL,
        "drawer_pull_to_search" to Kind.BOOL,
        // Colours with no row of their own since the style engine.
        "drawer_bg_color" to Kind.TEXT,
        "folder_bg_color" to Kind.TEXT
    )

    // Every retired key, for PrefRegistryTest: keys 0.1.8 stored that Pref
    // may no longer list.
    val keys: Set<String> get() = kinds.keys

    // What the retired settings held, by key: null for nothing stored.
    private class Old(private val read: (String) -> Any?) {
        fun flag(key: String): Boolean? = read(key) as? Boolean
        fun on(key: String): Boolean = flag(key) == true
        fun text(key: String): String? = (read(key) as? String)?.takeIf { it.isNotEmpty() }
    }

    // One per retired setting: the settings with its meaning carried in,
    // unless the setting that replaced it was already chosen.
    private val rules: List<(LauncherPrefs, Old) -> LauncherPrefs> = listOf(
        { p, old ->
            val on = old.flag("wallpaper_scroll")
            if (on == null || WallpaperScrollMode.named(p.home.wallpaperScrollMode) != null) {
                p
            } else {
                p.withHome {
                    copy(wallpaperScrollMode = (if (on) WallpaperScrollMode.ON else WallpaperScrollMode.OFF).name)
                }
            }
        },
        { p, old ->
            if (old.on("home_rotation") && HomeOrientation.named(p.screen.homeOrientation) == null) {
                p.withScreen { copy(homeOrientation = HomeOrientation.AUTO_ROTATE.name) }
            } else {
                p
            }
        },
        { p, old ->
            if (old.on("icon_normalize") && ReshapeLegacy.named(p.icons.reshapeLegacy) == null) {
                p.withIcons { copy(reshapeLegacy = ReshapeLegacy.AUTO.name) }
            } else {
                p
            }
        },
        { p, old ->
            if (old.on("badge_counts") && BadgeStyle.fromName(p.badge.badgeStyle) == null) {
                p.withBadge { copy(badgeStyle = BadgeStyle.NUMERIC.name) }
            } else {
                p
            }
        },
        { p, old ->
            if (old.on("home_search") && p.gestures.homeButtonAction.isEmpty()) {
                p.withGestures {
                    copy(homeButtonAction = GestureDefaults.encodeBinding(GestureBinding(GestureAction.OPEN_SEARCH)))
                }
            } else {
                p
            }
        },
        // Show locked actions off: they are one of its looks now.
        { p, old ->
            if (old.flag("popup_locked_rows") == false) p.withMenu { copy(lockedLook = LockedLook.HIDDEN) } else p
        },
        // The inset switch on: the background stood the side margin in from
        // the screen's sides, which its own margin now says (DockFrame).
        { p, old ->
            if (old.on("dock_bg_padding") && SurfaceSpacing.of(p, SurfaceId.DOCK).bgMarginSide == null) {
                SurfaceSpacing.with(p, SurfaceId.DOCK) { it.copy(bgMarginSide = p.dock.dockMargin) }
            } else {
                p
            }
        },
        // Isolate tabs on: every tab that never chose took its apps out of All.
        { p, old ->
            if (old.on("drawer_isolate_tabs")) {
                p.withDrawer { copy(drawerGroups = p.drawer.drawerGroups.map(::isolated).toSet()) }
            } else {
                p
            }
        },
        { p, old ->
            when (old.flag("drawer_pull_to_search")) {
                null -> p
                false -> p.withDrawer { copy(drawerPullSearch = DrawerPullSearch.OFF) }
                true -> p.takeIf { it.drawer.drawerPullSearch != DrawerPullSearch.OFF }
                    ?: p.withDrawer { copy(drawerPullSearch = DrawerPullSearch.TYPE) }
            }
        },
        { p, old ->
            val bases = listOfNotNull(
                old.text("drawer_bg_color")?.let { SurfaceId.DRAWER to it },
                old.text("folder_bg_color")?.let { SurfaceId.FOLDER to it }
            ).toMap()
            if (bases.isEmpty()) {
                p
            } else {
                val config = StyleConfig.decode(p.colors.styleConfig)
                p.withColors { copy(styleConfig = config.copy(baseColors = bases + config.baseColors).encode()) }
            }
        }
    )

    private fun isolated(raw: String): String {
        val group = DrawerGroup.decode(raw)
        return if (group == null || group.type != DrawerGroupType.TAB || group.keepInMain != null) {
            raw
        } else {
            group.copy(keepInMain = false).encode()
        }
    }

    // old: what the retired settings held by key, null for nothing stored.
    fun carried(prefs: LauncherPrefs, old: (String) -> Any?): LauncherPrefs =
        Old(old).let { held -> rules.fold(prefs) { out, rule -> rule(out, held) } }

    // What a backup's settings held under the retired keys, by key: a
    // backup names them as LauncherPrefs' fields did.
    fun fromBackup(prefs: JsonObject?): (String) -> Any? = { key ->
        val value = prefs?.get(fieldOf(key)) as? JsonPrimitive
        when (kinds[key]) {
            Kind.BOOL -> value?.booleanOrNull
            Kind.INT -> value?.intOrNull
            Kind.TEXT -> value?.takeIf { it.isString }?.content
            null -> null
        }
    }

    // Only what changed is written, so the store holds just what was set.
    fun migrated(values: Preferences): Preferences {
        val stored = values.asMap().mapKeys { it.key.name }
        val before = PrefStoreFormat.read(values)
        val after = carried(before) { stored[it] }
        val target = values.toMutablePreferences()
        if (after != before) {
            val was = androidx.datastore.preferences.core.mutablePreferencesOf()
                .also { PrefStoreFormat.write(it, before) }.asMap()
            val now = androidx.datastore.preferences.core.mutablePreferencesOf()
                .also { PrefStoreFormat.write(it, after) }.asMap()
            now.forEach { (key, value) ->
                if (was[key] != value) Pref.all.first { it.key == key }.store(target, value)
            }
        }
        values.asMap().keys.filter { it.name in kinds }.forEach { target.remove(it) }
        return target
    }

    internal fun fieldOf(key: String): String = key.split('_').let { words ->
        words.first() + words.drop(1).joinToString("") { it.replaceFirstChar(Char::uppercaseChar) }
    }

    object Migration : DataMigration<Preferences> {
        override suspend fun shouldMigrate(currentData: Preferences): Boolean =
            currentData.asMap().keys.any { it.name in kinds }

        override suspend fun migrate(currentData: Preferences): Preferences = migrated(currentData)

        override suspend fun cleanUp() = Unit
    }
}
