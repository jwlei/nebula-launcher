package com.supernova.launcher.ui.settings

import android.app.WallpaperManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.supernova.launcher.R
import com.supernova.launcher.databinding.SheetStylePickerBinding
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.Steppers
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.textSizeOf
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula's part of the Style sheet (StylePickerSheet): the sheet in the
// settings pages' own colour, its sample standing on the wallpaper as the
// surface does (the picture Backdrop keeps, else the wallpaper's colours),
// and a Blur bar under Opacity for a surface that blurs, live on the sample.
class StyleSheetBackdrop(
    private val context: Context,
    private val binding: SheetStylePickerBinding,
    private val viewModel: LauncherViewModel,
    private val surface: SurfaceId
) {

    private val pref = BackdropStrength.pref(surface)?.takeIf { Backdrop.supported() }
    private var blur = BackdropStrength.of(viewModel.state.value.prefs, surface)
    private val value = TextView(context)

    init {
        stage()
        if (pref != null) addBlurRow()
    }

    // The sheet as the settings pages are: their colour, solid.
    fun paintSheet(dialog: BottomSheetDialog) {
        val prefs = viewModel.state.value.prefs
        val page = ColorUtils.compositeColors(
            Styles.resolve(context, prefs).of(SurfaceId.SETTINGS).surface,
            context.getColor(R.color.background) or OPAQUE
        )
        dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
            ?.backgroundTintList = ColorStateList.valueOf(page)
    }

    // After the sample takes its colour: the same shape, with the blurred
    // wallpaper under it at the bar's strength.
    fun decorate() {
        val plain = binding.stripSurface.background as? GradientDrawable ?: return
        binding.stripSurface.background = BackdropDrawable.from(plain, surface).also { it.strength = blur }
    }

    // The sample moves into a frame that shows the wallpaper round it.
    private fun stage() {
        val strip = binding.stripSurface
        val parent = strip.parent as ViewGroup
        val index = parent.indexOfChild(strip)
        val params = strip.layoutParams as ViewGroup.MarginLayoutParams
        parent.removeView(strip)
        val inset = context.dp(STAGE_INSET_DP)
        val stage = FrameLayout(context).apply {
            // Rounded by its first layer's outline, the picture clipped to it.
            background = LayerDrawable(arrayOf(fallback(), wallpaper()))
            setPadding(inset, inset, inset, inset)
            clipToOutline = true
        }
        stage.addView(strip, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, params.height))
        parent.addView(
            stage, index,
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
                .apply { topMargin = params.topMargin }
        )
    }

    // The wallpaper as taken, unblurred.
    private fun wallpaper() = BackdropDrawable(SurfaceId.HOME, clearToo = true, unblurred = true).apply {
        setColor(Color.TRANSPARENT)
        strength = 0
    }

    // Before there is a picture: the wallpaper's own colours, top to bottom.
    private fun fallback(): GradientDrawable {
        val colors = WallpaperManager.getInstance(context).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        val top = colors?.primaryColor?.toArgb() ?: context.getColor(R.color.background)
        val bottom = colors?.secondaryColor?.toArgb() ?: top
        return GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(top, bottom)).apply {
            cornerRadius = context.dp(STAGE_RADIUS_DP).toFloat()
        }
    }

    // Blur, under Opacity and built as it is: a label with its value, and the
    // bar between minus and plus.
    private fun addBlurRow() {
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
        val seek = SeekBar(context).apply {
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
        val parent = binding.opacityRow.parent as ViewGroup
        parent.addView(
            row, parent.indexOfChild(binding.opacityRow) + 1,
            LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = context.dp(SPACE_MS_DP) }
        )
        show(blur)
    }

    private fun stepper(seek: SeekBar, delta: Int, icon: Int, description: Int) = ImageButton(context).apply {
        setBackgroundResource(R.drawable.bg_step_circle)
        setImageResource(icon)
        scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        val pad = context.dp(SPACE_MS_DP)
        setPadding(pad, pad, pad, pad)
        contentDescription = context.getString(description)
        layoutParams = LinearLayout.LayoutParams(context.dp(STEPPER_DP), context.dp(STEPPER_DP))
        Steppers.bar(this, seek, delta, ::save) { show(seek.progress * STEP) }
    }

    private fun show(strength: Int) {
        blur = strength
        value.text = BackdropSettings.label(context, strength)
        (binding.stripSurface.background as? BackdropDrawable)?.strength = strength
    }

    private fun save() {
        val spec = pref ?: return
        if (BackdropStrength.of(viewModel.state.value.prefs, surface) != blur) viewModel.set(spec, blur)
    }

    private companion object {
        const val OPAQUE = 0xFF shl 24
        const val STEP = 5
        const val STAGE_INSET_DP = 16
        const val STAGE_RADIUS_DP = 20
        const val STEPPER_DP = 40
        const val SPACE_XS_DP = 4
        const val SPACE_SM_DP = 8
        const val SPACE_MS_DP = 12
        const val WRAP = LinearLayout.LayoutParams.WRAP_CONTENT
        const val MATCH = LinearLayout.LayoutParams.MATCH_PARENT
    }
}
