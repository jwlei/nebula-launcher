package com.jwlei.nebula.ui

import android.graphics.drawable.Drawable
import com.jwlei.nebula.ui.theme.AccentTheme
import android.view.View
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import com.jwlei.nebula.R
import com.jwlei.nebula.data.AppOverride
import com.jwlei.nebula.data.CustomShapeSpec
import com.jwlei.nebula.data.IconShape
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.SheetAppEditBinding
import com.jwlei.nebula.ui.settings.EnumLabels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// What the Edit page holds, and the parts of it that answer at once: the
// preview of the icon as it will look, the style and the row of shapes. Every
// change is told to onChange, which stores it.
internal class AppEditDraft(
    val binding: SheetAppEditBinding,
    private val scope: CoroutineScope,
    private val viewModel: LauncherViewModel,
    // The name with no edit, which "Renamed" is judged against.
    private val defaultLabel: String,
    saved: AppOverride
) {
    // The icon drawn with an edit; null when the item has none to preview.
    var preview: ((AppOverride) -> Drawable?)? = null

    // Nebula: after every change, once the page shows it.
    var onChange: () -> Unit = {}

    // Nebula: the swipe and double tap rows, where the page has them, which
    // Reset clears with the rest.
    var gestures: GestureRows? = null

    var shape: String? = saved.iconShape
    var pack: String? = saved.iconPackPackage
    var icon: String? = saved.iconDrawableName
    var photo: String? = saved.iconBase64
    var variant: String? = saved.iconVariant

    private val context = binding.root.context
    private val style = IconStyleRow(binding) {
        variant = it
        refresh()
    }
    private val prefs: LauncherPrefs = viewModel.state.value.prefs
    private val accent = AccentTheme.color(context, prefs)
    private val swatches = mutableListOf<Pair<IconShape?, ShapeSwatchView>>()
    private var previewJob: Job? = null

    // The edit as it stands. The name is the one typed, kept
    // only when it differs from the default.
    fun edit(): AppOverride {
        val typed = typedLabel
        return AppOverride(
            customLabel = typed.takeIf { it.isNotEmpty() && it != defaultLabel },
            hideLabel = binding.hideLabelSwitch.isChecked,
            iconShape = shape,
            iconPackPackage = if (icon != null) pack else null,
            iconDrawableName = icon,
            iconBase64 = photo,
            iconVariant = variant
        )
    }

    // The name goes back to the default, the label shows, and the icon fields
    // take `icon`'s (a placed copy's are the drawer's, which it follows with no
    // edit of its own). Nebula: the gestures, where shown, go back to nothing.
    // Returns what puts all of it back.
    fun reset(icon: AppOverride): () -> Unit {
        val before = edit()
        val picks = gestures?.held()
        gestures?.clear()
        show(icon.copy(customLabel = null, hideLabel = false))
        return {
            picks?.let { gestures?.restore(it) }
            show(before)
        }
    }

    // All of it at once: one change, not one for each view it is set in.
    private fun show(edit: AppOverride) {
        val told = onChange
        onChange = {}
        shape = edit.iconShape
        pack = edit.iconPackPackage
        icon = edit.iconDrawableName
        photo = edit.iconBase64
        variant = edit.iconVariant
        binding.editLabel.setText(edit.customLabel ?: defaultLabel)
        binding.hideLabelSwitch.isChecked = edit.hideLabel
        style.show(variant)
        onChange = told
        refresh()
    }

    val typedLabel: String get() = binding.editLabel.text?.toString().orEmpty().trim()

    // Wires the live parts; call once the name field and switch hold the
    // saved values.
    fun bind() {
        style.show(variant)
        bindShapes()
        binding.editLabel.doAfterTextChanged { refresh() }
        binding.hideLabelSwitch.setOnCheckedChangeListener { _, _ -> refresh() }
        refresh()
    }

    fun refresh() {
        showIconRow(drawn = binding.iconValueImage.drawable != null)
        binding.shapeValue.text = shapeLabel(shape?.let(IconShape::fromName))
        style.show(variant)
        swatches.forEach { (option, view) ->
            val picked = option?.name == shape
            // Nebula: the pick in view as the sheet opens and after a reset.
            if (picked && !view.isSelected) binding.shapeStrip.reveal(view)
            view.isSelected = picked
            view.fillColor = if (view.isSelected) accent else context.getColor(R.color.textSecondary)
            view.invalidate()
        }
        val hidden = binding.hideLabelSwitch.isChecked
        binding.previewLabel.text = typedLabel.ifEmpty { defaultLabel }
        // Where the place shows no names there is none to hide (EditPreviewLook).
        if (binding.previewLabel.visibility != View.GONE) {
            binding.previewLabel.visibility = if (hidden) View.INVISIBLE else View.VISIBLE
        }
        renderPreview()
        onChange()
    }

    private fun renderPreview() {
        val draw = preview ?: return
        val draft = edit()
        previewJob?.cancel()
        previewJob = scope.launch {
            val drawn = withContext(Dispatchers.Default) { draw(draft) }
            binding.previewIcon.setImageDrawable(drawn)
            binding.iconValueImage.setImageDrawable(drawn?.let { IconRowValue.backed(binding, it.ownCopy()) })
            showIconRow(drawn = drawn != null)
        }
    }

    // Nebula: the icon itself in the Icon row, for its name in the pack.
    private fun showIconRow(drawn: Boolean) =
        IconRowValue.show(binding, viewModel, FolderEditSheet.IconChoice(pack, icon, photo, raw = false), drawn)

    // Default first, drawn as an outline of the launcher's own shape, then
    // every shape.
    private fun bindShapes() {
        val custom = CustomShapeSpec.decode(prefs.icons.iconShapeCustom)
        val size = (SWATCH_DP * context.resources.displayMetrics.density).toInt()
        (listOf<IconShape?>(null) + IconShape.entries).forEach { option ->
            val view = ShapeSwatchView(context).apply {
                shape = option ?: prefs.icons.iconShape
                this.custom = custom
                outlined = option == null
                ringColor = accent
                contentDescription = shapeLabel(option)
                tooltipText = shapeLabel(option)
                isClickable = true
                isFocusable = true
                foreground = PressScale.ripple(
                    context.getColor(R.color.textPrimary), SWATCH_CORNER_DP * resources.displayMetrics.density
                )
                PressScale.attach(this)
                setOnClickListener {
                    this@AppEditDraft.shape = option?.name
                    refresh()
                }
            }
            // Nebula: the row makes the gaps, by its width (SwatchStrip).
            binding.shapeSwatches.addView(view, LinearLayout.LayoutParams(size, size))
            swatches += option to view
        }
    }

    private fun shapeLabel(option: IconShape?): String =
        option?.let { context.getString(EnumLabels.of(it)) } ?: context.getString(R.string.edit_shape_default)

    companion object {
        const val SWATCH_DP = 52
        // ShapeSwatchView's ring.
        const val SWATCH_CORNER_DP = 14
    }
}
