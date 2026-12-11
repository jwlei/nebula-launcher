package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.supernova.launcher.R
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.Steppers
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.preview.SettingsWindowPreview
import com.supernova.launcher.ui.textSizeOf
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
    // Nebula: a general style's blur (StyleConfig.general), which the sheet
    // keeps with the rest of that style: where it starts, and where a
    // change goes. Null for the surface's own, kept in its pref.
    private val general: GeneralBlur? = null
) {

    class GeneralBlur(val start: Int, val save: (Int) -> Unit)


    private val pref = BackdropStrength.pref(surface)?.takeIf { Backdrop.supported() }
    private var blur = stored()
    private val value = TextView(context)
    // The Blur row, once placed under Opacity (placeBlur), and its bar.
    private var blurRow: View? = null
    private var blurBar: SeekBar? = null

    // The page's preview standing in for the sample (SheetPreview), and the
    // prefs it shows: the sheet's edit as it stands (StylePickerSheet).
    private var preview: SheetPreview? = null
    private var window: SettingsWindowPreview? = null
    var livePrefs: (() -> com.supernova.launcher.data.LauncherPrefs)? = null
    // The part of the screen the stage stands for: the dock's foot, the
    // middle for the rest.
    private val stageMap =
        if (surface == SurfaceId.DOCK) BackdropDrawable.StageMap.BOTTOM else BackdropDrawable.StageMap.CENTER
    private lateinit var stage: StyleStage
    private var dialog: BottomSheetDialog? = null
    // Under the stage while blur is on and the wallpaper's picture is
    // missing or old: why, and a link that takes it.
    private val prompt = TextView(context).apply {
        setTextColor(context.getColor(R.color.textSecondary))
        textSizeOf(R.dimen.text_secondary)
        movementMethod = android.text.method.LinkMovementMethod.getInstance()
        visibility = View.GONE
    }
    private val refresh: () -> Unit = { showPrompt() }

    init {
        stage()
        if (general == null) preview = SheetPreview.over(stage.view, surface, viewModel)
        // Nebula: Settings' own sheet shows a Settings window, not a strip
        // on the wallpaper it never stands on.
        if (general == null && surface == SurfaceId.SETTINGS) {
            window = SettingsWindowPreview.over(stage.view) { livePrefs?.invoke() ?: viewModel.state.value.prefs }
        }
    }

    // The Blur row under anchor, the picker's Opacity: the picker is built
    // after this, so the sheet places it.
    fun placeBlur(anchor: View) {
        if (pref == null || blurRow != null) return
        addBlurRow(anchor)
    }

    // Blur is the background's, so it shows on the Background slot only.
    var blurShown: Boolean = true
        set(shown) {
            field = shown
            blurRow?.visibility = if (shown) View.VISIBLE else View.GONE
        }

    // The sheet as the settings pages are: their colour, solid.
    fun paintSheet(dialog: BottomSheetDialog) {
        this.dialog = dialog
        StyleStage.paintSheet(context, dialog, viewModel.state.value.prefs)
    }

    // After the sample takes its colour: the same shape, with the blurred
    // wallpaper under it at the bar's strength.
    fun decorate() {
        val plain = binding.stripSurface.background as? GradientDrawable
        if (plain != null) binding.stripSurface.background = stage.backdrop(BackdropDrawable.from(plain, surface))
        show(blur)
        window?.refresh()
    }



    // The sample on the wallpaper (StyleStage), and under it the prompt.
    private fun stage() {
        stage = StyleStage(context, binding, stageMap)
        val parent = stage.view.parent as ViewGroup
        parent.addView(
            prompt, parent.indexOfChild(stage.view) + 1,
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = context.dp(SPACE_SM_DP) }
        )
        // A picture taken while the sheet is up: the prompt goes.
        prompt.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: View) {
                Backdrop.onKept += refresh
            }

            override fun onViewDetachedFromWindow(v: View) {
                Backdrop.onKept -= refresh
            }
        })
    }

    private fun showPrompt() {
        val text = if (pref != null && blur > 0) {
            BackdropSettings.prompt(context) {
                (context as? com.supernova.launcher.SettingsActivity)?.captureWallpaper(listOfNotNull(dialog?.window))
            }
        } else {
            null
        }
        prompt.text = text
        prompt.visibility = if (text == null) View.GONE else View.VISIBLE
    }

    // Blur, under Opacity and built as it is: a label with its value, and the
    // bar between minus and plus.
    private fun addBlurRow(anchor: View) {
        val row = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val label = TextView(context).apply {
            setText(R.string.backdrop_style)
            setTextColor(context.getColor(R.color.textSecondary))
            textSizeOf(R.dimen.text_secondary)
        }
        value.setTextColor(context.getColor(R.color.textSecondary))
        value.textSizeOf(R.dimen.text_secondary)
        val heading = LinearLayout(context).apply {
            addView(label)
            addView(value, LinearLayout.LayoutParams(WRAP, WRAP).apply { marginStart = context.dp(SPACE_SM_DP) })
        }
        val seek = SeekBar(context).also { blurBar = it }.apply {
            max = com.supernova.launcher.data.Pref.BG_BLUR_MAX / STEP
            progress = blur / STEP
            setPadding(context.dp(SPACE_SM_DP), 0, context.dp(SPACE_SM_DP), 0)
            contentDescription = context.getString(R.string.backdrop_style)
        }
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) = show(progress * STEP)

            override fun onStartTrackingTouch(bar: SeekBar) = Unit

            override fun onStopTrackingTouch(bar: SeekBar) = save()
        })
        val bar = LinearLayout(context).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(stepper(seek, -1, R.drawable.ic_step_minus, R.string.stepper_decrease))
            addView(seek, LinearLayout.LayoutParams(0, WRAP, 1f))
            addView(stepper(seek, 1, R.drawable.ic_step_plus, R.string.stepper_increase))
        }
        row.addView(heading)
        row.addView(
            bar,
            LinearLayout.LayoutParams(MATCH, context.dp(STEPPER_DP)).apply { topMargin = context.dp(SPACE_XS_DP) }
        )
        // Under Opacity, built as it is.
        val parent = anchor.parent as ViewGroup
        parent.addView(
            row, parent.indexOfChild(anchor) + 1,
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = context.dp(SPACE_SM_DP) }
        )
        blurRow = row
        show(blur)
    }

    private fun stepper(seek: SeekBar, delta: Int, icon: Int, description: Int) = ImageButton(context).apply {
        setBackgroundResource(R.drawable.bg_step_circle)
        setImageResource(icon)
        scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        val pad = context.dp(SPACE_SM_DP)
        setPadding(pad, pad, pad, pad)
        contentDescription = context.getString(description)
        layoutParams = LinearLayout.LayoutParams(context.dp(STEPPER_DP), context.dp(STEPPER_DP))
        Steppers.bar(this, seek, delta, ::save) { show(seek.progress * STEP) }
    }

    private fun show(strength: Int) {
        blur = strength
        value.text = BackdropSettings.label(context, strength)
        (binding.stripSurface.background as? BackdropDrawable)?.strength = strength
        // The page's preview, from the sheet's edit with this blur.
        livePrefs?.invoke()?.let { preview?.show(BackdropStrength.with(it, surface, strength)) }
        showPrompt()
    }

    // The general style's, or the surface's own.
    private fun stored(): Int = general?.start ?: BackdropStrength.own(viewModel.state.value.prefs, surface)

    private fun save() {
        val spec = pref ?: return
        val toGeneral = general ?: return run { if (stored() != blur) viewModel.set(spec, blur) }
        toGeneral.save(blur)
    }

    private companion object {
        const val STEP = 1
        const val STEPPER_DP = 28
        const val SPACE_XS_DP = 4
        const val SPACE_SM_DP = 8
        const val SPACE_MS_DP = 12
        const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
    }
}
