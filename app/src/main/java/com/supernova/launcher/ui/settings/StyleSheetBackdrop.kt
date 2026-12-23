package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.supernova.launcher.R
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.WindowBlur
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.color.PickerRows
import com.supernova.launcher.ui.settings.preview.SettingsWindowPreview
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula's part of the Style sheet (StylePickerSheet): the sheet in the
// settings pages' own colour, its sample standing on the wallpaper as the
// surface does (the picture Backdrop keeps, else the wallpaper's colours),
// and a Blur bar under Opacity for a surface that blurs, live on the sample.
// A surface with a page preview (the home screen, the dock, folders, the
// search bars) shows that preview in place of the sample, so the colours,
// opacity and blur land where they will be: the home screen's blur over
// the whole wallpaper, the folder's on its window.
class StyleSheetBackdrop(
    private val context: Context,
    private val binding: SheetStylePickerBinding,
    private val viewModel: LauncherViewModel,
    private val surface: SurfaceId,
    // Nebula: a blur the sheet keeps with the rest of the style (a general
    // style's, Search by index's): where it starts, and where a change
    // goes. Null for one kept in the surface's pref.
    private val styleBlur: StyleBlur? = null,
    // Nebula: what the sheet edits besides the surface's own style
    // (StylePickerSheet.Edited): a kind's general style, on its sample
    // surface, or one folder's or widget's own colours, shown on that one.
    edited: StylePickerSheet.Edited? = null
) {
    private val general = edited is StylePickerSheet.General
    private val item = (edited as? StylePickerSheet.OwnStyle)?.preview

    // shown: each step of the bar's drag, before save has it.
    class StyleBlur(val start: Int, val shown: (Int) -> Unit = {}, val save: (Int) -> Unit)

    private val pref = BackdropStrength.pref(surface)
    // The drawer's blur is the window's (WindowBlur): no Blur bar, and none
    // shown on the sample, where the phone can't blur behind a window.
    private val drawerUnblurred = surface == SurfaceId.DRAWER && !general && !WindowBlur.isSupported(context)
    private val blurs = Backdrop.supported() && (styleBlur != null || pref != null) && !drawerUnblurred
    private var blur = stored()
    private val openedBlur = blur
    // The Blur row, once placed under Opacity (placeBlur), and its bar.
    private var blurRow: PickerRows.Seek? = null

    // The page's preview standing in for the sample (SheetPreview), and the
    // prefs it shows: the sheet's edit as it stands (StylePickerSheet).
    private var preview: SheetPreview? = null
    private var window: SettingsWindowPreview? = null
    var livePrefs: (() -> com.supernova.launcher.data.LauncherPrefs)? = null
    // The part of the screen the stage stands for: the dock's foot, the
    // middle for the rest.
    private val stageMap =
        if (surface == SurfaceId.DOCK) BackdropDrawable.StageMap.BOTTOM else BackdropDrawable.StageMap.CENTER
    // The sample on the wallpaper (StyleStage). Why a blur can't show the
    // wallpaper is said once, on the Settings home page
    // (BackdropSettings.warning), not here.
    private val stage = StyleStage(context, binding, stageMap)
    init {
        preview = SheetPreview.over(stage.view, surface, viewModel, general = general, item = item)
        // Nebula: Settings' own sheet shows a Settings window, not a strip
        // on the wallpaper it never stands on.
        if (!general && surface == SurfaceId.SETTINGS) {
            window = SettingsWindowPreview.over(stage.view) { livePrefs?.invoke() ?: viewModel.state.value.prefs }
        }
    }

    // The Blur row under anchor, the picker's Opacity: the picker is built
    // after this, so the sheet places it.
    fun placeBlur(anchor: View) {
        if (!blurs || blurRow != null) return
        addBlurRow(anchor)
        Backdrop.warm(context)
    }

    // Nebula: whether the Blur bar is off the value the sheet opened on,
    // and what to tell when it moves, so the sheet's Revert shows for a
    // blur kept in the surface's pref too, which no style change carries.
    val blurMoved: Boolean get() = !drawerUnblurred && blur != openedBlur
    var onMoved: () -> Unit = {}

    // Revert: the blur the sheet opened on. One kept in the style is
    // stored with the rest of it, by the sheet.
    fun revertBlur() {
        if (drawerUnblurred) return
        blurRow?.show(BackdropSettings.percent(openedBlur))
        show(openedBlur)
        if (styleBlur == null) save()
    }

    // A blur copied from another surface, saved as the bar's own is; or with
    // keep off only shown: what the surfaces have anyway.
    fun takeBlur(strength: Int, keep: Boolean = true) {
        if (!blurs) return
        blurRow?.show(BackdropSettings.percent(strength))
        show(strength)
        if (keep) save()
    }

    // Blur is the background's, so it shows on the Background slot only.
    var blurShown: Boolean = true
        set(shown) {
            field = shown
            blurRow?.view?.visibility = if (shown) View.VISIBLE else View.GONE
        }

    // The sheet as the settings pages are: their colour, solid.
    fun paintSheet(dialog: BottomSheetDialog) {
        StyleStage.paintSheet(context, dialog, viewModel.state.value.prefs)
    }

    // After the sample takes its colour: the same shape, with the blurred
    // wallpaper under it at the bar's strength.
    fun decorate() {
        val plain = binding.stripSurface.background as? GradientDrawable
        if (plain != null) binding.stripSurface.background = stage.backdrop(BackdropDrawable.from(plain, surface))
        show(if (drawerUnblurred) 0 else blur)
        window?.refresh()
    }



    // Blur, under Opacity and in its look (PickerRows): its name and value
    // over the bar between minus and plus.
    private fun addBlurRow(anchor: View) {
        val range = PickerRows.Range(
            R.string.backdrop_style, BackdropSettings.FULL_PERCENT, BackdropSettings.percent(blur)
        )
        val row = PickerRows.seek(
            context, range, label = { BackdropSettings.label(context, BackdropSettings.strength(it)) }
        ) { percent, live ->
            // An item's own look first, so the preview below draws it.
            if (live) styleBlur?.shown?.invoke(BackdropSettings.strength(percent))
            show(BackdropSettings.strength(percent))
            if (!live) save()
            onMoved()
        }
        val parent = anchor.parent as ViewGroup
        parent.addView(
            row.view, parent.indexOfChild(anchor) + 1,
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = context.dp(SPACE_MS_DP) }
        )
        blurRow = row
        show(blur)
    }

    // Nebula: the page's preview built again from the sheet's edit: a
    // widget's colours were saved, which no prefs carry.
    fun redraw() {
        val strength = if (drawerUnblurred) 0 else blur
        livePrefs?.invoke()?.let { preview?.rebuild(BackdropStrength.shown(it, surface, strength)) }
    }

    private fun show(strength: Int) {
        blur = strength
        (binding.stripSurface.background as? BackdropDrawable)?.strength = strength
        // The page's preview, from the sheet's edit with this blur.
        livePrefs?.invoke()?.let { preview?.show(BackdropStrength.shown(it, surface, strength)) }
    }

    // The style's, or the surface's own.
    private fun stored(): Int = styleBlur?.start ?: BackdropStrength.own(viewModel.state.value.prefs, surface)

    private fun save() {
        when {
            styleBlur != null -> styleBlur.save(blur)
            pref != null && stored() != blur -> viewModel.set(pref, blur)
        }
    }

    private companion object {
        const val SPACE_MS_DP = 12
        const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
    }
}
