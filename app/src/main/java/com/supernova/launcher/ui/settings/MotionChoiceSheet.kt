package com.supernova.launcher.ui.settings

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Outline
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.RadioGroup
import androidx.core.graphics.drawable.toBitmap
import androidx.core.widget.TextViewCompat
import com.google.android.material.radiobutton.MaterialRadioButton
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.databinding.SheetMotionChoiceBinding
import com.supernova.launcher.ui.Animations
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.OpenFromIcon
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.SettingsContext
import com.supernova.launcher.ui.Sheets
import com.supernova.launcher.ui.settings.preview.DrawerPreviewView
import com.supernova.launcher.ui.settings.preview.FolderPreviewView
import com.supernova.launcher.ui.settings.preview.LaunchPreviewTime
import com.supernova.launcher.ui.settings.preview.LaunchPreviewView
import com.supernova.launcher.ui.settings.preview.MotionPreviewParts
import com.supernova.launcher.ui.settings.preview.PageEffectPreviewView
import com.supernova.launcher.ui.settings.preview.SpeedPill
import com.supernova.launcher.ui.settings.preview.SpeedPreview
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId

// The picker for a motion setting (#260, #294): the option in force plays on a
// loop in a mini home screen above the list, and a tap on another option
// picks it and plays it there, the sheet staying up to try the next. A tap
// on the preview plays it again from the start. Nebula: a page of its own in
// the settings pages' colours, as the colour pickers are (StyleStage.paintSheet),
// its options on a card.
object MotionChoiceSheet {

    // The catalogue's rows for a motion setting: as its plain choice rows,
    // but the pick opens as this sheet.
    class Rows(
        private val context: android.content.Context,
        private val viewModel: LauncherViewModel,
        private val pickChoice: (Choice) -> Unit
    ) {
        fun <T> choice(
            @androidx.annotation.StringRes title: Int,
            preview: ChoicePreview<T>,
            current: (com.supernova.launcher.data.LauncherPrefs) -> T,
            label: (T) -> Int,
            onPick: (T) -> Unit
        ): SettingItem.Row = SettingItem.Row(
            title,
            subtitle = { context.getString(label(current(it))) },
            onClick = {
                val values = preview.values
                val selected = values.indexOf(current(viewModel.state.value.prefs))
                val labels = values.map { context.getString(label(it)) }
                pickChoice(Choice(title, labels, selected, { onPick(values[it]) }, preview = preview))
            }
        ).apply { resettable(RowReset({ a, b -> current(a) != current(b) }) { onPick(current(it)) }) }
    }

    private const val ROWS = 3
    private const val MIN_COLUMNS = 4
    private const val MAX_COLUMNS = 5
    private const val CORNER_DP = 20f
    private const val ROW_HEIGHT_DP = 48f
    private const val ROW_SIDE_DP = 12f
    private const val SAMPLE_SIZE = 64

    fun show(activity: Activity, viewModel: LauncherViewModel, choice: Choice) {
        val preview = choice.preview ?: return
        val colors = SettingsContext.of(activity, viewModel.state.value.prefs)
        val binding = SheetMotionChoiceBinding.inflate(LayoutInflater.from(colors))
        val sheet = Sheets.open(colors)
        val density = activity.resources.displayMetrics.density
        binding.motionTitle.setText(choice.title)

        val columns = viewModel.state.value.prefs.gridCols.coerceIn(MIN_COLUMNS, MAX_COLUMNS)
        val icons = MotionPreviewParts.sampleIcons(activity, viewModel, columns * ROWS).map { it.second }
        val box = binding.motionPreview
        box.background = MotionPreviewParts.wallpaperBackground(activity, CORNER_DP * density)
        box.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) =
                outline.setRoundRect(0, 0, view.width, view.height, CORNER_DP * density)
        }
        box.clipToOutline = true

        // Which option to play: by index into the same order as the labels.
        val (view, play, replay) = previewFor(activity, viewModel, preview, icons, columns)
        box.addView(view, fill())
        (view as? SpeedPreview)?.let { SpeedPill.addTo(box, it) }
        box.setOnClickListener { replay() }

        val group = binding.motionOptions
        // The option in force marked as a choice menu marks it (ChoiceMenu):
        // its label in the accent and a tick at the end, not a radio dot.
        val accent = PickerLook.of(activity, viewModel.state.value.prefs).accent
        fun checkedOr(other: Int) = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()), intArrayOf(accent, other)
        )
        choice.labels.forEachIndexed { index, label ->
            val row = MaterialRadioButton(colors).apply {
                id = View.generateViewId()
                text = label
                buttonDrawable = null
                setCompoundDrawablesRelativeWithIntrinsicBounds(0, 0, R.drawable.ic_check, 0)
                TextViewCompat.setCompoundDrawableTintList(this, checkedOr(Color.TRANSPARENT))
                setTextColor(checkedOr(colors.getColor(R.color.textPrimary)))
                setTextSize(TypedValue.COMPLEX_UNIT_PX, activity.resources.getDimension(R.dimen.text_body))
                val side = (ROW_SIDE_DP * density).toInt()
                setPaddingRelative(side, 0, side, 0)
                minHeight = (ROW_HEIGHT_DP * density).toInt()
                isChecked = index == choice.selected
            }
            group.addView(
                row, RadioGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            )
        }
        group.setOnCheckedChangeListener { _, checkedId ->
            val index = (0 until group.childCount).firstOrNull { group.getChildAt(it).id == checkedId }
            if (index != null) {
                choice.onPick(index)
                play(index)
            }
        }
        play(choice.selected.coerceAtLeast(0))

        sheet.setContentView(binding.root)
        StyleStage.paintSheet(colors, sheet, viewModel.state.value.prefs)
        sheet.show()
    }

    // The preview view for `preview`, how to play an option on it (by
    // index) and how to play it again.
    private fun previewFor(
        activity: Activity,
        viewModel: LauncherViewModel,
        preview: ChoicePreview<*>,
        icons: List<android.graphics.drawable.Drawable>,
        columns: Int
    ): Triple<View, (Int) -> Unit, () -> Unit> = when (preview) {
        is ChoicePreview.PageEffect -> {
            val view = PageEffectPreviewView(activity, icons, columns)
            Triple(view, { i: Int -> ChoicePreview.PageEffect.values.getOrNull(i)?.let(view::show) }, view::replay)
        }
        is ChoicePreview.Launch -> {
            // None when the icon has no colour of its own: Circle fills
            // white then, as the launcher does.
            val color = icons.getOrNull(1)?.let { icon ->
                val copy = icon.constantState?.newDrawable(activity.resources)?.mutate() ?: icon
                viewModel.appCatalog().dominantColorOf(copy.toBitmap(SAMPLE_SIZE, SAMPLE_SIZE))
            }
            // As an open plays on this phone: the system's scales too.
            val speeds = LaunchPreviewTime.Speeds.of(
                Animations.factor(viewModel.state.value.prefs),
                Animations.systemScale(activity), Animations.transitionScale(activity)
            )
            val view = LaunchPreviewView(activity, icons, columns, color, speeds)
            view.openFromIcon = OpenFromIcon.isOn(viewModel.state.value.prefs)
            view.homeStepsBack = com.supernova.launcher.ui.HomeStepsBack.isOn(viewModel.state.value.prefs)
            Triple(view, { i: Int -> ChoicePreview.Launch.values.getOrNull(i)?.let(view::show) }, view::replay)
        }
        is ChoicePreview.DrawerPage -> {
            // Drawer pages on the drawer's surface; following the home
            // screen, they play its effect.
            val prefs = viewModel.state.value.prefs
            val surface = Styles.resolve(activity, prefs).of(SurfaceId.DRAWER).surface
            val view = PageEffectPreviewView(activity, icons, columns, surface)
            val play: (Int) -> Unit = { i ->
                ChoicePreview.DrawerPage.values.getOrNull(i)?.let { view.show(it.own ?: prefs.scrollEffect) }
            }
            Triple(view, play, view::replay)
        }
        is ChoicePreview.Drawer -> {
            val prefs = viewModel.state.value.prefs
            val view = DrawerPreviewView(activity, prefs, icons, columns)
            val closing = DrawerExtras.of(prefs).drawerClosing
            val play: (Int) -> Unit = { i -> ChoicePreview.Drawer.values.getOrNull(i)?.let { view.show(it, closing) } }
            Triple(view, play, view::replay)
        }
        is ChoicePreview.DrawerShut -> {
            val prefs = viewModel.state.value.prefs
            val view = DrawerPreviewView(activity, prefs, icons, columns)
            val play: (Int) -> Unit = { i ->
                ChoicePreview.DrawerShut.values.getOrNull(i)?.let { view.show(prefs.drawerTransition, it) }
            }
            Triple(view, play, view::replay)
        }
        is ChoicePreview.Folder -> {
            val view = FolderPreviewView(activity, viewModel.state.value.prefs, icons, columns)
            Triple(view, { i: Int -> ChoicePreview.Folder.values.getOrNull(i)?.let(view::show) }, view::replay)
        }
        is ChoicePreview.Return -> {
            val view = com.supernova.launcher.ui.settings.preview.ReturnPreviewView(
                activity, viewModel.state.value.prefs, icons, columns
            )
            Triple(view, { i: Int -> ChoicePreview.Return.values.getOrNull(i)?.let(view::show) }, view::replay)
        }
    }

    private fun fill() =
        ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
}
