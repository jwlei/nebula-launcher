package com.jwlei.nebula.ui.settings

import android.view.View
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.settings.preview.LivePreview
import com.jwlei.nebula.ui.settings.preview.SettingsPreviewView

// Routes uncommitted slider values to whichever Preview header is on screen.
// Ticks mutate the attached view directly - no DataStore write, no adapter
// notify - so a drag never rebuilds the list it is happening inside of.
class PreviewController(private val viewModel: LauncherViewModel) {

    // True while a slider thumb is held. PreviewHolder skips rebinds during a
    // drag so a prefs emission can't clobber the in-flight tick frame.
    var isTracking = false

    // Nebula: a bar taken hold of, stepped or changed by a screen reader, so a
    // folded preview opens to show it (U3, HeldRow): its title's view and its
    // own.
    var onHeld: ((View, View) -> Unit)? = null

    // Kept in sync by the adapter; ticks are computed against the last
    // committed snapshot.
    var latestPrefs = LauncherPrefs()

    // Nebula (F2): the prefs a preview draws from the committed ones: one
    // folder's page shows that folder (FolderStylePage.shown).
    var shown: (LauncherPrefs) -> LauncherPrefs = { it }

    private var attached: LivePreview? = null
    private var attachedKind: PreviewKind? = null

    // The prefs the attached preview now shows, committed or mid-drag, for
    // what the window draws around it (the drawer's Background blur).
    var onShown: ((PreviewKind, LauncherPrefs) -> Unit)? = null

    fun attach(view: SettingsPreviewView, kind: PreviewKind) {
        attached = LivePreview.OnPage(view)
        attachedKind = kind
        val prefs = shown(latestPrefs)
        view.bind(kind, prefs, viewModel)
        onShown?.invoke(kind, prefs)
    }

    // Nebula: one its page draws itself (SpacingPage).
    internal fun attach(preview: LivePreview) {
        attached = preview
        attachedKind = null
    }

    fun onTick(item: SettingItem.Slider, value: Int) {
        item.tick?.invoke(value)
        onTick(item.preview, value)
        measuring(item, value)
    }

    // Nebula: the stretch of the screen a spacing bar sets (Measure) is
    // marked in the preview, at value, while the bar is held. A step or
    // a screen reader's change has no hold: it shows a moment.
    fun measuring(item: SettingItem.Slider, value: Int) {
        val measure = item.measure ?: return
        val prefs = shown(latestPrefs).let { item.preview?.invoke(it, value) ?: it }
        // Not on a preview that has left the screen: its mark would show on its return.
        attached?.takeIf { it.isThere }?.measuring(measure, prefs)
        if (!isTracking) measured()
    }

    // The bar is let go: the mark fades.
    fun measured() {
        attached?.measured(latestPrefs)
    }

    // For a bar that isn't a Slider row of its own (the Label card's size).
    fun onTick(transform: ((LauncherPrefs, Int) -> LauncherPrefs)?, value: Int) {
        if (transform == null) return
        val prefs = transform(shown(latestPrefs), value)
        attached?.tick(prefs)
        attachedKind?.let { onShown?.invoke(it, prefs) }
    }
}
