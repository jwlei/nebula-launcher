package com.jwlei.nebula.ui

import androidx.annotation.IdRes
import androidx.annotation.StringRes
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import com.jwlei.nebula.R
import com.jwlei.nebula.databinding.SheetAppEditBinding

// Nebula: an app's icon style in its Edit: the row says which one it has, and a
// tap opens the choice under it. Default (null) follows the launcher.
internal class IconStyleRow(private val binding: SheetAppEditBinding, private val onPick: (String?) -> Unit) {

    private class Style(val stored: String?, @IdRes val button: Int, @StringRes val name: Int, @StringRes val hint: Int)

    init {
        open(false)
        binding.variantHead.setOnClickListener { open(!binding.variantBody.isVisible) }
        binding.variantGroup.addOnButtonCheckedListener { _, id, checked ->
            if (checked) onPick(STYLES.first { it.button == id }.stored)
        }
    }

    fun show(variant: String?) {
        val style = STYLES.firstOrNull { it.stored == variant } ?: STYLES.first()
        binding.variantValue.setText(style.name)
        binding.variantHint.setText(style.hint)
        if (binding.variantGroup.checkedButtonId != style.button) binding.variantGroup.check(style.button)
    }

    private fun open(open: Boolean) {
        binding.variantBody.isVisible = open
        binding.variantValue.isActivated = open
        ViewCompat.setStateDescription(
            binding.variantHead,
            binding.root.context.getString(if (open) R.string.a11y_expanded else R.string.a11y_collapsed)
        )
    }

    private companion object {
        val STYLES = listOf(
            Style(null, R.id.variantDefault, R.string.variant_default, R.string.variant_default_hint),
            Style("THEMED", R.id.variantThemed, R.string.variant_themed, R.string.variant_themed_note),
            Style("ORIGINAL", R.id.variantOriginal, R.string.variant_original, R.string.variant_original_hint)
        )
    }
}
