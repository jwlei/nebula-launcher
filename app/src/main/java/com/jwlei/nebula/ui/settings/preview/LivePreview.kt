package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.settings.Measure

// Nebula: a preview that follows a slider as it moves (PreviewController): a
// page's (OnPage) or a whole screen in small (ScreenSample).
internal interface LivePreview {
    // Whether it is on the screen now.
    val isThere: Boolean

    // Draws prefs, which nothing has saved yet.
    fun tick(prefs: LauncherPrefs)

    // Marks the stretch of the screen the slider sets, as prefs has it, and
    // lets go of it again.
    fun measuring(measure: Measure, prefs: LauncherPrefs)
    fun measured(prefs: LauncherPrefs)

    class OnPage(private val view: SettingsPreviewView) : LivePreview {
        override val isThere: Boolean get() = view.isAttachedToWindow
        override fun tick(prefs: LauncherPrefs) = view.tick(prefs)
        override fun measuring(measure: Measure, prefs: LauncherPrefs) = view.measuring(measure, prefs)
        override fun measured(prefs: LauncherPrefs) = view.measured(prefs)
    }
}
