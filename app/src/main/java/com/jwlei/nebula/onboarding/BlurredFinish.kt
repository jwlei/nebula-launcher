package com.jwlei.nebula.onboarding

import com.jwlei.nebula.data.GlassPrefs
import com.jwlei.nebula.data.IconGlass
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PaneGlass
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite

// Nebula: the first run's Blurred finish: the Glass finish frosted, and
// blur behind all that opens over the home screen that can have it with no
// permission: the app drawer, folders and the feed, which Android blurs for
// the window (WindowBlur). The dock's and the menus' blur needs a picture of
// the wallpaper, and so the accessibility service: Settings offers those.
internal object BlurredFinish {

    const val FROST = 75
    // In tenths of a dp, as every blur (BlurTenths): three quarters of the most.
    const val BLUR = Pref.BG_BLUR_MAX * 3 / 4
    const val DRAWER_OPACITY = 0.6f

    private val plain = LauncherPrefs()

    fun isOn(prefs: LauncherPrefs): Boolean = GlassPrefs.icons(prefs)?.frost == FROST

    // The frost a pane gets with a finish picked: this one's, or its own,
    // clear again if it was this one's.
    fun frost(stored: PaneGlass.Stored, on: Boolean): Int? = when {
        on -> FROST
        stored.frost == FROST -> 0
        else -> null
    }

    // What lies behind the surfaces. Another finish takes off only the blur
    // this one put there; one set in Settings stays.
    fun writes(prefs: LauncherPrefs, on: Boolean): List<PrefWrite<*>> =
        if (on) drawer(BLUR, DRAWER_OPACITY) + folder(IconGlass.CLEAR, BLUR) + feed(BLUR) else takenOff(prefs)

    private fun takenOff(prefs: LauncherPrefs): List<PrefWrite<*>> = buildList {
        if (prefs.drawer.drawerBgBlur == BLUR && prefs.drawer.drawerBgOpacity == DRAWER_OPACITY) {
            addAll(drawer(plain.drawer.drawerBgBlur, plain.drawer.drawerBgOpacity))
        }
        if (prefs.folders.folderGlass == IconGlass.CLEAR && prefs.folders.folderGlassBlur == BLUR) {
            addAll(folder(plain.folders.folderGlass, plain.folders.folderGlassBlur))
        }
        if (prefs.feed.feedBgBlur == BLUR) addAll(feed(plain.feed.feedBgBlur))
    }

    private fun drawer(blur: Int, opacity: Float) =
        listOf(PrefWrite(Pref.drawerBgBlur, blur), PrefWrite(Pref.drawerBgOpacity, opacity))

    private fun folder(glass: IconGlass, blur: Int) =
        listOf(PrefWrite(Pref.folderGlass, glass), PrefWrite(Pref.folderGlassBlur, blur))

    private fun feed(blur: Int) = listOf(PrefWrite(Pref.feedBgBlur, blur))
}
