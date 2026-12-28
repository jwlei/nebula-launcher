package com.supernova.launcher.ui.settings.preview

import android.content.Context
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.Animations

// Nebula: how fast a picker's preview plays an animation that is the
// launcher's alone (the drawer, a folder, Returning home): as it really plays
// on this phone, or at normal speed by the pill (SpeedPill). Each number is
// how long it takes against its tuned length: 0.5 is twice as fast, 0 is not
// at all. App animation is partly the system's and has LaunchPreviewTime.
internal class PreviewSpeed(
    // The Animation speed pref's factor.
    private val set: Float,
    // The system's animator scale, which stretches every animator by itself.
    private val system: Float
) {
    var normal = false

    private val yours = set * system

    val offersNormal: Boolean get() = yours != NORMAL

    // For a preview that draws each frame by the wall's clock.
    val shown: Float get() = if (normal) NORMAL else yours

    // For one that runs real animators: the system's scale comes on top. With
    // that at 0 no animator plays, whatever length it is given.
    val forAnimators: Float
        get() = when {
            !normal -> set
            system > 0f -> NORMAL / system
            else -> NORMAL
        }

    companion object {
        private const val NORMAL = 1f

        fun of(context: Context, prefs: LauncherPrefs) =
            PreviewSpeed(prefs.animationSpeed.factor, Animations.systemScale(context))
    }
}
