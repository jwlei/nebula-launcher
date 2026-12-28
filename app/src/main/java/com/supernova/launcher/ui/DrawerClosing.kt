package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.SettingEnumSerializer
import com.supernova.launcher.ui.DrawerMotion.mix

// Nebula: how the app drawer goes (DrawerExtras.drawerClosing), whatever way
// it came. SAME is the opening run backwards. New ones go at the end; the
// pictures are DrawerLeaving's.
// ms: before the Animation speed pref; SAME's is the opening's own.
@kotlinx.serialization.Serializable(with = DrawerClosing.Names::class)
enum class DrawerClosing(val ms: Long) {
    SAME(0L),

    // Sinks a little and is gone, the home screen back from the start.
    DROP_AWAY(DrawerOpenCurve.DROP_MS),
    INTO_DOCK(DrawerOpenCurve.INTO_DOCK_MS),
    FADE_OUT(DrawerOpenCurve.FADE_OUT_MS);

    // What plays after this opening: None closes at once.
    fun after(opening: DrawerTransition): DrawerClosing = if (opening == DrawerTransition.NONE) SAME else this

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<DrawerClosing>("DrawerClosing", entries, SAME)

    companion object {
        fun offered(prefs: LauncherPrefs): Boolean = prefs.drawerTransition != DrawerTransition.NONE

        fun of(prefs: LauncherPrefs): DrawerClosing = DrawerExtras.of(prefs).drawerClosing.after(prefs.drawerTransition)
    }
}

// Nebula: each closing as arithmetic: how far along it is, 0 to 1, gives the
// picture. It starts from the one the drawer was in (from): open, still
// opening, or where a finger let go of it.
internal object DrawerLeaving {
    private const val DROP_DP = 120f
    private const val DROP_FADED = 0.7f
    private const val HOME_FROM = 0.97f

    // Into the dock: the contents are gone by the first, the card goes from
    // the second and the home screen comes from the third.
    private const val CONTENT_GONE = 0.35f
    private const val CARD_GOES = 0.7f
    private const val HOME_COMES = 0.4f

    fun at(closing: DrawerClosing, from: DrawerPose, q: Float, room: DrawerRoom, out: DrawerPose) {
        out.set(from)
        homeBack(from.home, q, out.home)
        when (closing) {
            DrawerClosing.DROP_AWAY -> {
                out.y = from.y + DROP_DP * room.density * q
                out.alpha = from.alpha * (1f - part(q, 0f, DROP_FADED))
                // Only one that can't be seen yet: a home screen half back
                // would jump.
                val start = if (from.home.alpha == 0f) HOME_FROM else from.home.scale
                out.home.scale = mix(start, 1f, q)
            }
            DrawerClosing.INTO_DOCK -> {
                out.x = mix(from.x, 0f, q)
                out.y = mix(from.y, 0f, q)
                out.scale = mix(from.scale, 1f, q)
                out.rise = mix(from.rise, 0f, q)
                out.window.between(from.window, room.dock, q)
                out.alpha = from.alpha * (1f - part(q, CARD_GOES, 1f))
                val contents = 1f - part(q, 0f, CONTENT_GONE)
                out.content = from.content * contents
                out.field = from.field * contents
                out.home.alpha = mix(from.home.alpha, 1f, part(q, HOME_COMES, 1f))
            }
            DrawerClosing.FADE_OUT, DrawerClosing.SAME -> out.alpha = from.alpha * (1f - q)
        }
    }

    // An open that catches it on the way: from there to the open drawer.
    // under: how it would be without the closing, at rest for an open and
    // where the finger has it for a pull.
    fun back(from: DrawerPose, under: DrawerPose, q: Float, room: DrawerRoom, out: DrawerPose) {
        out.x = mix(from.x, under.x, q)
        out.y = mix(from.y, under.y, q)
        out.alpha = mix(from.alpha, under.alpha, q)
        out.scale = mix(from.scale, under.scale, q)
        out.content = mix(from.content, under.content, q)
        out.field = mix(from.field, under.field, q)
        out.rise = mix(from.rise, under.rise, q)
        out.window.opened(from.window, room, q)
        out.window.on = from.window.on && q < 1f
        out.home.alpha = mix(from.home.alpha, under.home.alpha, q)
        out.home.x = mix(from.home.x, under.home.x, q)
        out.home.y = mix(from.home.y, under.home.y, q)
        out.home.scale = mix(from.home.scale, under.home.scale, q)
    }

    // In its place from the start, unless it can already be seen elsewhere.
    private fun homeBack(from: DrawerHomeLook, q: Float, out: DrawerHomeLook) {
        val hidden = from.alpha == 0f
        out.alpha = mix(from.alpha, 1f, q)
        out.x = if (hidden) 0f else mix(from.x, 0f, q)
        out.y = if (hidden) 0f else mix(from.y, 0f, q)
        out.scale = if (hidden) 1f else mix(from.scale, 1f, q)
    }

    // Where q is between start and end, 0 to 1.
    private fun part(q: Float, start: Float, end: Float): Float = ((q - start) / (end - start)).coerceIn(0f, 1f)
}
