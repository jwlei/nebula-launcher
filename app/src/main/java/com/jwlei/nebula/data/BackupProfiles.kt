package com.jwlei.nebula.data

import com.jwlei.nebula.feed.FeedCard
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherModes

// Nebula: Nebula's own backup with every app of another phone's work profile
// put in the profile here (ProfileKeys): the icons on every home screen, and
// all the settings keep by app. A setting that names none stays as stored.
internal class BackupProfiles(private val here: ProfileKeys) {

    fun moved(payload: BackupPayload): BackupPayload =
        payload.copy(model = model(payload.model), prefs = prefs(payload.prefs))

    private fun model(model: LauncherModel): LauncherModel =
        LauncherModes.onEvery(model) { layout -> layout.copy(items = layout.items.map(::item)) }.copy(
            appOverrides = model.appOverrides.entries.associate { (app, edit) -> here.key(app) to edited(edit) },
            feedCards = model.feedCards.map(::card)
        )

    private fun item(item: LauncherItem): LauncherItem {
        val placed = item.copy(
            userSerial = here.serial(item.userSerial),
            stacked = item.stacked.map { it.copy(userSerial = here.serial(it.userSerial)) },
            intentUri = item.intentUri?.let(here::target),
            customIconName = here.icon(item.customIconPack, item.customIconName),
            appEdit = item.appEdit?.let(::edited),
            shortcutEdit = item.shortcutEdit?.let(::edited)
        )
        return IconGesture.entries.fold(placed) { now, gesture ->
            now.withGesture(gesture, now.gestureTarget(gesture)?.let(here::target), now.gestureLabel(gesture))
        }
    }

    private fun edited(edit: AppOverride): AppOverride =
        edit.copy(iconDrawableName = here.icon(edit.iconPackPackage, edit.iconDrawableName))

    // A widget card's target is its id, which names no profile.
    private fun card(card: FeedCard): FeedCard = card.copy(
        featuredTarget = card.featuredTarget?.let(here::target),
        actions = card.actions.map { it.copy(target = here.target(it.target)) }
    )

    private fun prefs(prefs: LauncherPrefs): LauncherPrefs = prefs
        .withPrivacy {
            copy(
                hiddenApps = prefs.privacy.hiddenApps.mapTo(LinkedHashSet(), here::key),
                lockedApps = prefs.privacy.lockedApps.mapTo(LinkedHashSet(), here::key),
                shortcutMenus = ShortcutMenus.moved(prefs.privacy.shortcutMenus, here::key, here::target)
            )
        }
        .withBadge { copy(badgeApps = prefs.badge.badgeApps.mapTo(LinkedHashSet(), here::key)) }
        .withDrawer {
            copy(
                drawerGroups = prefs.drawer.drawerGroups.mapTo(LinkedHashSet(), ::group),
                drawerExtras = extras(prefs.drawer.drawerExtras)
            )
        }
        .withGestures {
            copy(
                gestureBindings = bindings(prefs.gestures.gestureBindings),
                homeButtonAction = here.binding(prefs.gestures.homeButtonAction)
            )
        }
        .withHome { copy(homeScreens = screens(prefs.home.homeScreens)) }

    // Each is "GESTURE:" and its action.
    private fun bindings(stored: Set<String>): Set<String> = stored.mapTo(LinkedHashSet()) {
        if (':' in it) "${it.substringBefore(':')}:${here.binding(it.substringAfter(':'))}" else it
    }

    private fun group(stored: String): String {
        val group = DrawerGroup.decode(stored) ?: return stored
        val moved = group.copy(
            members = group.members.mapTo(LinkedHashSet(), here::key),
            memberOrder = group.memberOrder.map(here::key).distinct(),
            iconName = here.icon(group.iconPack, group.iconName)
        )
        return if (moved == group) stored else moved.encode()
    }

    private fun extras(stored: String): String {
        val extras = DrawerExtras.decode(stored)
        val keyed = extras.withKeysMoved(app = here::key, shortcut = here::key)
        val gestures = keyed.dock.gestures.mapValues { (_, own) ->
            own.mapValues { (_, gesture) -> gesture.copy(target = here.target(gesture.target)) }
        }
        val allTab = keyed.allTab.copy(iconName = here.icon(keyed.allTab.iconPack, keyed.allTab.iconName))
        val moved = keyed.copy(dock = keyed.dock.copy(gestures = gestures), allTab = allTab)
        return if (moved == extras) stored else moved.encode()
    }

    private fun screens(stored: String): String {
        val screens = HomeScreens.decode(stored)
        val favorites = screens.list.favorites?.map { it.copy(app = here.key(it.app), apps = it.apps.map(here::key)) }
        val gestures = screens.gestures.mapValues { (_, own) ->
            own.copy(bindings = bindings(own.bindings), home = here.binding(own.home))
        }
        val moved = screens.copy(list = screens.list.copy(favorites = favorites), gestures = gestures)
        return if (moved == screens) stored else moved.encode()
    }
}
