package com.supernova.launcher.modes

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.gesture.Gesture
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.gesture.GestureDefaults
import com.supernova.launcher.gesture.HomeButtonAction
import kotlinx.serialization.Serializable

// One launcher style's gestures, stored as the grid's are. Set on the Gestures
// page while the style is on the home screen.
@Serializable
data class ModeGestures(
    // Off, the ones all styles share hold. What was set here is kept for next time.
    val own: Boolean = false,
    val bindings: Set<String> = emptySet(),
    // Pressing Home with nothing to go back from; "" until one is picked.
    val home: String = "",
    // Only on the home page, and Return to default page: in the list, on and
    // to its favorites. Null until set.
    val homeOnMain: Boolean? = null,
    val returnHome: Boolean? = null
)

// Reads and writes them. The home screen never asks here: it is given
// settings with the style's gestures in place (HomeScreens.onHome).
object StyleGestures {

    fun of(prefs: LauncherPrefs, mode: LauncherMode): ModeGestures =
        HomeScreens.of(prefs).gestures[mode.name] ?: ModeGestures()

    fun bindings(prefs: LauncherPrefs, mode: LauncherMode): Map<Gesture, GestureBinding> =
        GestureDefaults.decode(of(prefs, mode).bindings)

    // Home brings the A-Z list back to its favorites. There, it does nothing
    // more until it is given something, whatever it does on the standard home
    // screen, where the app drawer it opens is not the list itself.
    fun home(prefs: LauncherPrefs, mode: LauncherMode): GestureBinding {
        val own = of(prefs, mode).home
        return when {
            own.isNotEmpty() -> GestureDefaults.decodeBinding(own)
            mode == LauncherMode.LIST -> GestureBinding(GestureAction.NONE)
            else -> HomeButtonAction.effective(prefs.homeButtonAction, prefs.homeSearch)
        }
    }

    // prefs as the style's home screen runs them.
    fun onHome(prefs: LauncherPrefs, mode: LauncherMode): LauncherPrefs {
        val gestures = of(prefs, mode)
        return prefs.copy(
            gestureBindings = if (gestures.own) gestures.bindings else prefs.gestureBindings,
            homeButtonAction = GestureDefaults.encodeBinding(home(prefs, mode)),
            homeButtonOnMainPage = gestures.homeOnMain ?: (mode == LauncherMode.LIST || prefs.homeButtonOnMainPage),
            homeReturnToDefaultPage = gestures.returnHome ?: prefs.homeReturnToDefaultPage
        )
    }

    // Turned on the first time, they start as the shared ones.
    fun withOwn(prefs: LauncherPrefs, mode: LauncherMode, own: Boolean): LauncherPrefs = edited(prefs, mode) {
        copy(own = own, bindings = if (own) bindings.ifEmpty { prefs.gestureBindings } else bindings)
    }

    fun with(prefs: LauncherPrefs, mode: LauncherMode, gesture: Gesture, binding: GestureBinding): LauncherPrefs =
        edited(prefs, mode) {
            val others = bindings.filterNot { it.startsWith("${gesture.name}:") }
            copy(bindings = others.toSet() + GestureDefaults.encode(gesture, binding))
        }

    fun withHome(prefs: LauncherPrefs, mode: LauncherMode, binding: GestureBinding): LauncherPrefs =
        edited(prefs, mode) { copy(home = GestureDefaults.encodeBinding(binding)) }

    fun withHomeOnMain(prefs: LauncherPrefs, mode: LauncherMode, on: Boolean): LauncherPrefs =
        edited(prefs, mode) { copy(homeOnMain = on) }

    fun withReturnHome(prefs: LauncherPrefs, mode: LauncherMode, on: Boolean): LauncherPrefs =
        edited(prefs, mode) { copy(returnHome = on) }

    private fun edited(
        prefs: LauncherPrefs, mode: LauncherMode, change: ModeGestures.() -> ModeGestures
    ): LauncherPrefs {
        val screens = HomeScreens.of(prefs)
        val gestures = screens.gestures + (mode.name to of(prefs, mode).change())
        return prefs.copy(homeScreens = screens.copy(gestures = gestures).encode())
    }
}
