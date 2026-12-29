package com.jwlei.nebula.data

import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.modes.HomeScreens
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.modes.ModeGestures

// Nebula: Jump to page keeps the number of its page, so one made for page 3
// opened whatever became page 3 as pages were moved, put in front of it or
// taken away. This gives each one the number its page has now, and the name
// the page picker gave it with it. Pure, for tests.
// pages: how many there are to jump to; a number past them is no page's, and
// stays. moved: a page's new number. holder: what keeps the target, the same
// each time, so that an Undo knows it again (RemovedPage).
internal class PageTargets(
    private val pages: Int,
    private val pageName: (page: Int) -> String,
    private val moved: (holder: String, page: Int) -> Int
) {

    // What the icons of the home screen that shows in model open: a Jump to
    // page placed as an icon, and the icons' gestures.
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

    // The settings', where the home screen in mode has those pages: that
    // style's own gestures, the ones all styles share where it runs those
    // (StyleGestures.onHome), and the drawer dock's.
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

    private fun followed(holder: String, bound: GestureBinding): GestureBinding {
        val page = bound.payload?.takeIf { bound.action == GestureAction.JUMP_TO_PAGE }?.toIntOrNull()
        if (page == null || page !in 0 until pages) return bound
        val to = moved(holder, page)
        // One renamed by hand keeps its name.
        val label = if (bound.label == pageName(page)) pageName(to) else bound.label
        return if (to == page) bound else bound.copy(payload = to.toString(), label = label)
    }
}
