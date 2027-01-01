package com.jwlei.nebula.data

import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.modes.ModeGestures

// Nebula: everything that keeps an action with a target (Jump to page's page,
// a folder to open), gone through as that target changes: the home screen's
// icons and their gestures, and the settings'. followed says what each comes
// to. Pure, for tests.
internal abstract class BoundTargets {

    // holder: what keeps the target, the same each time.
    protected abstract fun followed(holder: String, bound: GestureBinding): GestureBinding

    // What the icons of the home screen that shows in model open: an action
    // placed as an icon, and the icons' gestures.
    fun on(model: LauncherModel): LauncherModel = model.copy(items = model.items.map(::item))

    private fun item(item: LauncherItem): LauncherItem {
        val opens = followed(item.id, GesturePick(item.intentUri, item.label))
        val placed = item.copy(intentUri = opens.target, label = opens.label ?: item.label)
        return IconGesture.entries.fold(placed) { now, gesture ->
            val pick = followed(
                "${item.id}/${gesture.name}", GesturePick(now.gestureTarget(gesture), now.gestureLabel(gesture))
            )
            now.withGesture(gesture, pick.target, pick.label)
        }
    }

    // The settings', as far as they are the home screen's in mode: that
    // style's own gestures, the ones all styles share where it runs those
    // (StyleGestures.onHome), the drawer dock's, and the shortcuts added to apps' menus.
    fun settings(prefs: LauncherPrefs, mode: LauncherMode): LauncherPrefs {
        val own = ownGestures(HomeScreens.of(prefs), mode)
        val runsSharedHome = own.home.isEmpty() && mode != LauncherMode.LIST
        return prefs
            .withGestures {
                copy(
                    gestureBindings = if (own.own) prefs.gestures.gestureBindings else bindings(
                        "", prefs.gestures.gestureBindings
                    ),
                    homeButtonAction = if (runsSharedHome) binding(
                        "/home", prefs.gestures.homeButtonAction
                    ) else prefs.gestures.homeButtonAction
                )
            }
            .withHome { copy(homeScreens = screens(prefs.home.homeScreens, mode)) }
            .withDrawer { copy(drawerExtras = extras(prefs.drawer.drawerExtras)) }
            .withPrivacy { copy(shortcutMenus = ShortcutMenus.followed(prefs.privacy.shortcutMenus, ::followed)) }
    }

    private fun ownGestures(screens: HomeScreens, mode: LauncherMode): ModeGestures =
        screens.gestures[mode.name].takeIf { mode != LauncherMode.GRID } ?: ModeGestures()

    private fun screens(stored: String, mode: LauncherMode): String {
        val screens = HomeScreens.decode(stored)
        val own = ownGestures(screens, mode)
        val next = own.copy(bindings = bindings(mode.name, own.bindings), home = binding("${mode.name}/home", own.home))
        return if (next == own) stored else screens.copy(gestures = screens.gestures + (mode.name to next)).encode()
    }

    private fun extras(stored: String): String {
        val extras = DrawerExtras.decode(stored)
        val gestures = extras.dock.gestures.mapValues { (entry, own) ->
            own.mapValues { (gesture, it) ->
                val pick = followed("$entry/$gesture", GesturePick(it.target, it.label))
                it.copy(target = pick.target ?: it.target, label = pick.label)
            }
        }
        val same = gestures == extras.dock.gestures
        return if (same) stored else extras.copy(dock = extras.dock.copy(gestures = gestures)).encode()
    }

    // Each is "GESTURE:" and its action.
    private fun bindings(holder: String, stored: Set<String>): Set<String> = stored.mapTo(LinkedHashSet()) {
        val gesture = it.substringBefore(':')
        if (':' in it) "$gesture:${binding("$holder/$gesture", it.substringAfter(':'))}" else it
    }

    // A gesture's action as GestureDefaults.encodeBinding stores it.
    private fun binding(holder: String, stored: String): String {
        val bound = GestureDefaults.decodeBinding(stored)
        val next = followed(holder, bound)
        return if (next == bound) stored else GestureDefaults.encodeBinding(next)
    }

    // An icon's: the launcher action is in an address (ActionShortcut).
    private fun followed(holder: String, pick: GesturePick): GesturePick {
        val bound = ActionShortcut.decode(pick.target)?.copy(label = pick.label) ?: return pick
        val next = followed(holder, bound)
        return if (next == bound) pick else GesturePick(ActionShortcut.encode(next.action, next.payload), next.label)
    }
}
