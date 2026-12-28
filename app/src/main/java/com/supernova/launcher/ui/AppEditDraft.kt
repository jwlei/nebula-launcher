package com.supernova.launcher.ui

import android.graphics.drawable.Drawable
import com.supernova.launcher.ui.theme.AccentTheme
import android.view.View
import android.widget.LinearLayout
import androidx.core.widget.doAfterTextChanged
import com.supernova.launcher.R
import com.supernova.launcher.data.AppOverride
import com.supernova.launcher.data.CustomShapeSpec
import com.supernova.launcher.data.IconShape
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.databinding.SheetAppEditBinding
import com.supernova.launcher.ui.settings.EnumLabels
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// What the Edit sheet holds until Save, and the parts of it that answer at
// once: the preview of the icon as it will look, the chips naming what
// differs from the default, the style switch, the row of shapes, and Save's
// count of what changed since the sheet opened.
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

    // Nebula: the swipe and double tap rows, where the sheet has them; their
    // picks wait for Save, count and reset with the rest.
    var gestures: GestureRows? = null

    var shape: String? = saved.iconShape
    var pack: String? = saved.iconPackPackage
    var icon: String? = saved.iconDrawableName
    var photo: String? = saved.iconBase64
    var variant: String? = saved.iconVariant

    private val context = binding.root.context
    private val prefs: LauncherPrefs = viewModel.state.value.prefs
    private val accent = AccentTheme.color(context, prefs)
    private val swatches = mutableListOf<Pair<IconShape?, ShapeSwatchView>>()
    private var savedEdit: AppOverride? = null
    private var previewJob: Job? = null

    // The edit the sheet would save now. The name is the one typed, kept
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

    // Reset only clears the draft: the name goes back to the default, the
    // label shows, and the icon fields take `icon`'s (a placed copy's are
    // the drawer's, which it follows with no edit of its own). Nebula: the
    // gestures, where shown, go back to nothing. Save stores it.
    fun reset(icon: AppOverride) {
        shape = icon.iconShape
        pack = icon.iconPackPackage
        this.icon = icon.iconDrawableName
        photo = icon.iconBase64
        variant = icon.iconVariant
        binding.editLabel.setText(defaultLabel)
        binding.hideLabelSwitch.isChecked = false
        binding.variantGroup.check(VARIANT_IDS[variant] ?: R.id.variantDefault)
        gestures?.clear()
        refresh()
    }

    val typedLabel: String get() = binding.editLabel.text?.toString().orEmpty().trim()

    // Wires the live parts; call once the name field and switch hold the
    // saved values.
    fun bind() {
        bindVariants()
        bindShapes()
        binding.editLabel.doAfterTextChanged { refresh() }
        binding.hideLabelSwitch.setOnCheckedChangeListener { _, _ -> refresh() }
        savedEdit = edit()
        refresh()
    }

    fun refresh() {
        showIconRow(drawn = binding.iconValueImage.drawable != null)
        binding.shapeValue.text = shapeLabel(shape?.let(IconShape::fromName))
        binding.variantHint.setText(
            when (variant) {
                THEMED -> R.string.variant_themed_note
                ORIGINAL -> R.string.variant_original_hint
                else -> R.string.variant_default_hint
            }
        )
        swatches.forEach { (option, view) ->
            view.isSelected = option?.name == shape
            view.fillColor = if (view.isSelected) accent else context.getColor(R.color.textSecondary)
            view.invalidate()
        }
        val hidden = binding.hideLabelSwitch.isChecked
        binding.previewLabel.text = typedLabel.ifEmpty { defaultLabel }
        // Where the place shows no names there is none to hide (EditPreviewLook).
        if (binding.previewLabel.visibility != View.GONE) {
            binding.previewLabel.visibility = if (hidden) View.INVISIBLE else View.VISIBLE
        }
        renderSave()
        renderPreview()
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

    // Save counts what changed since the sheet opened: name, hidden name,
    // icon, style, shape, and each gesture.
    private fun renderSave() {
        val before = savedEdit ?: return
        val now = edit()
        val gesturesChanged = gestures?.changes()?.size ?: 0
        val count = gesturesChanged + listOf(
            now.customLabel != before.customLabel,
            now.hideLabel != before.hideLabel,
            now.iconPackPackage != before.iconPackPackage || now.iconDrawableName != before.iconDrawableName ||
                now.iconBase64 != before.iconBase64,
            now.iconVariant != before.iconVariant,
            now.iconShape != before.iconShape
        ).count { it }
        binding.saveButton.text = if (count == 0) {
            context.getString(R.string.save)
        } else {
            context.resources.getQuantityString(R.plurals.save_changes, count, count)
        }
    }

    private fun bindVariants() {
        val ids = VARIANT_IDS
        binding.variantGroup.check(ids[variant] ?: R.id.variantDefault)
        binding.variantGroup.addOnButtonCheckedListener { _, id, checked ->
            if (!checked) return@addOnButtonCheckedListener
            variant = ids.entries.firstOrNull { it.value == id }?.key
            refresh()
        }
    }

    // Default first, drawn as an outline of the launcher's own shape, then
    // every shape.
    private fun bindShapes() {
        val custom = CustomShapeSpec.decode(prefs.iconShapeCustom)
        val size = (SWATCH_DP * context.resources.displayMetrics.density).toInt()
        val gap = (SWATCH_GAP_DP * context.resources.displayMetrics.density).toInt()
        (listOf<IconShape?>(null) + IconShape.entries).forEach { option ->
            val view = ShapeSwatchView(context).apply {
                shape = option ?: prefs.iconShape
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
            val params = LinearLayout.LayoutParams(size, size).apply {
                marginStart = gap
                marginEnd = gap
            }
            binding.shapeSwatches.addView(view, params)
            swatches += option to view
        }
    }

    private fun shapeLabel(option: IconShape?): String =
        option?.let { context.getString(EnumLabels.of(it)) } ?: context.getString(R.string.edit_shape_default)

    companion object {
        const val THEMED = "THEMED"
        const val ORIGINAL = "ORIGINAL"
        val VARIANT_IDS = mapOf(
            null to R.id.variantDefault,
            THEMED to R.id.variantThemed,
            ORIGINAL to R.id.variantOriginal
        )
        const val SWATCH_DP = 52
        const val SWATCH_GAP_DP = 4
        // ShapeSwatchView's ring.
        const val SWATCH_CORNER_DP = 14
    }
}
