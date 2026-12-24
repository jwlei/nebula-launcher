package com.supernova.launcher.ui.settings

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.ImageSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import com.supernova.launcher.AppFormat
import com.supernova.launcher.R
import com.supernova.launcher.data.AutoBackupName
import com.supernova.launcher.databinding.ItemAutoBackupBinding
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.preview.BackupHomeView

// Nebula: one automatic backup's card (AutoBackupsSheet). When and why it was
// taken, which its file's name says, is there at once; a picture of its home
// page and what it holds come once it is read (show), or a line that it can't
// be (showUnreadable).
internal class AutoBackupCard(
    private val look: PickerLook,
    parent: ViewGroup,
    private val name: String,
    onRestore: () -> Unit
) {
    private val context: Context = look.context
    private val binding = ItemAutoBackupBinding.inflate(LayoutInflater.from(context), parent, false)
    private val home = BackupHomeView(context, look)

    val root: View get() = binding.root

    init {
        val time = AutoBackupLabels.time(context, name)
        binding.root.background = look.plate(look.card, CARD_RADIUS_DP)
        binding.autoBackupTime.text = time
        binding.autoBackupTime.setTextColor(look.ink)
        listOf(binding.autoBackupWhy, binding.autoBackupNote).forEach { it.setTextColor(look.muted) }
        line(binding.autoBackupWhy, joined(ago(), AutoBackupLabels.cause(context, name)))
        line(binding.autoBackupNote, context.getString(R.string.auto_backup_reading))
        binding.autoBackupBody.orientation = if (narrow()) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        binding.autoBackupHome.addView(home, homeSize())
        binding.autoBackupRestore.apply {
            contentDescription = context.getString(R.string.auto_backup_restore_from, time)
            setTextColor(look.onAccent)
            backgroundTintList = ColorStateList.valueOf(look.accent)
            setOnClickListener {
                // The question comes once the file is read again: one for a
                // double tap.
                isEnabled = false
                postDelayed({ isEnabled = true }, ASKING_MS)
                onRestore()
            }
        }
    }

    fun show(details: AutoBackupFacts.Details) {
        home.picture = details.picture
        binding.autoBackupHome.isVisible = details.picture != null
        details.facts.forEach { binding.autoBackupFacts.addView(fact(it)) }
        line(binding.autoBackupNote, details.changes?.let { AutoBackupFacts.comparison(context, it) }.orEmpty())
    }

    // Its file is damaged, or from a build this one can't read: a restore
    // couldn't either.
    fun showUnreadable() {
        binding.autoBackupBody.isVisible = false
        binding.autoBackupRestore.isVisible = false
        val unread = context.getString(R.string.auto_backup_unreadable)
        val items = AutoBackupLabels.homeItems(context, name)
        line(binding.autoBackupNote, listOfNotNull(items, unread).joinToString("\n"))
    }

    private fun ago(): String? =
        AutoBackupName.time(name)?.let { AppFormat.ago(context, it, System.currentTimeMillis()) }

    private fun joined(vararg parts: String?): String =
        parts.filterNotNull().joinToString(context.getString(R.string.separator))

    private fun line(view: TextView, text: String) {
        view.text = text
        view.isVisible = text.isNotEmpty()
    }

    // What it is, small, and under it what the backup has there: one text, so
    // a screen reader reads the two together.
    private fun fact(fact: AutoBackupFacts.Fact) = TextView(context).apply {
        val label = context.getString(fact.label)
        val caption = resources.getDimensionPixelSize(R.dimen.text_caption)
        text = SpannableStringBuilder(label).apply {
            setSpan(AbsoluteSizeSpan(caption), 0, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(look.muted), 0, label.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            append("\n")
            fact.dot?.let { color ->
                append(" ", ImageSpan(dot(color), ImageSpan.ALIGN_BASELINE), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                append(" ")
            }
            append(fact.text)
        }
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.text_secondary))
        setTextColor(look.ink)
        setPadding(0, 0, 0, context.dp(FACT_GAP_DP))
    }

    // Ringed, as an accent can be the card's own colour.
    private fun dot(color: Int) = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(color)
        setStroke(context.dp(1), look.muted)
        setBounds(0, 0, context.dp(DOT_DP), context.dp(DOT_DP))
    }

    // Too little room beside the picture for the facts, in a narrow window or
    // at a large text size: they go under it.
    private fun narrow(): Boolean =
        context.resources.configuration.run { screenWidthDp / fontScale } < BESIDE_MIN_DP

    // In the screen's own shape, held upright.
    private fun homeSize(): ViewGroup.LayoutParams {
        val screen = context.resources.configuration
        val sides = listOf(screen.screenWidthDp, screen.screenHeightDp).sorted()
        val shape = (sides.last() / sides.first().coerceAtLeast(1).toFloat()).coerceIn(SHAPE_MIN, SHAPE_MAX)
        return ViewGroup.LayoutParams(context.dp(HOME_WIDTH_DP), context.dp((HOME_WIDTH_DP * shape).toInt()))
    }

    private companion object {
        const val CARD_RADIUS_DP = 20
        const val HOME_WIDTH_DP = 124
        const val SHAPE_MIN = 1.3f
        const val SHAPE_MAX = 2.1f
        const val BESIDE_MIN_DP = 320
        const val FACT_GAP_DP = 8
        const val DOT_DP = 11
        const val ASKING_MS = 1000L
    }
}
