package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.theme.AccentTheme
import com.supernova.launcher.ui.theme.CustomAccent
import com.supernova.launcher.ui.theme.SettingsColors
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.ThemedColors

// Nebula: a small Settings window, drawn as the pages would be with the
// prefs it is given: the page, a card of rows with their text, hairlines,
// a swatch and switches in the accent. The pill in its corner says whether
// it shows Settings light or dark, and a tap shows the other, so both can
// be judged before anything is kept. Stands in for the plain sample in the
// Settings style sheet and the Settings colors sheet.
class SettingsWindowPreview(context: Context) : View(context) {

    // What Settings would look like, in one mode.
    data class Look(
        val page: Int,
        val card: Int,
        val ink: Int,
        val muted: Int,
        val divider: Int,
        val accent: Int
    )

    // The prefs to draw with, read on each refresh.
    var prefs: () -> LauncherPrefs = { LauncherPrefs() }

    // Starts in the mode Settings is in.
    private var night = ThemedColors.isNight(context)
    private var look: Look? = null

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = context.dp(1).toFloat() }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()
    private val cardRect = RectF()
    private val title = context.getString(R.string.settings)
    private val group = context.getString(R.string.style_group_theme).uppercase()
    private val rows = rowLabels(Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU).map(context::getString)
    private val light = context.getString(R.string.theme_light)
    private val dark = context.getString(R.string.theme_dark)

    init {
        isClickable = true
        isFocusable = true
        setOnClickListener {
            night = !night
            refresh()
        }
    }

    fun refresh() {
        look = look(context, prefs(), night)
        contentDescription = context.getString(R.string.settings_preview_mode, if (night) dark else light)
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), context.dp(HEIGHT_DP))
    }

    override fun onDraw(canvas: Canvas) {
        val look = look ?: return
        val w = width.toFloat()
        val h = height.toFloat()
        val pad = dp(PAD_DP)
        rect.set(0f, 0f, w, h)
        fill.color = look.page
        canvas.drawRoundRect(rect, dp(RADIUS_DP), dp(RADIUS_DP), fill)
        style(look.ink, TITLE_SP, bold = true)
        startText(canvas, title, pad, pad + dp(TITLE_SP))
        drawPill(canvas, look, w - pad, pad)
        style(look.muted, LABEL_SP, bold = false)
        startText(canvas, group, pad, dp(LABEL_TOP_DP))
        cardRect.set(pad, dp(CARD_TOP_DP), w - pad, h - pad)
        drawCard(canvas, look, cardRect)
    }

    // Three rows: the accent's swatch, a switch on and a switch off.
    private fun drawCard(canvas: Canvas, look: Look, card: RectF) {
        fill.color = look.card
        canvas.drawRoundRect(card, dp(CARD_RADIUS_DP), dp(CARD_RADIUS_DP), fill)
        val rowHeight = card.height() / rows.size
        val inset = dp(ROW_INSET_DP)
        rows.forEachIndexed { i, label ->
            val top = card.top + i * rowHeight
            val middle = top + rowHeight / 2
            style(look.ink, ROW_SP, bold = false)
            startText(canvas, label, card.left + inset, middle - (text.ascent() + text.descent()) / 2)
            val end = card.right - inset
            when (i) {
                0 -> {
                    fill.color = look.accent
                    rect.set(end - dp(DOT_DP) * 2, middle - dp(DOT_DP), end, middle + dp(DOT_DP))
                    canvas.drawOval(mirrored(rect), fill)
                }
                else -> drawSwitch(canvas, look, end, middle, on = i == 1)
            }
            if (i < rows.lastIndex) {
                line.color = look.divider
                val y = top + rowHeight
                canvas.drawLine(card.left + inset, y, card.right - inset, y, line)
            }
        }
    }

    // The thumb of one that is on at its end, as Settings mirrors it.
    private fun drawSwitch(canvas: Canvas, look: Look, end: Float, middle: Float, on: Boolean) {
        val half = dp(SWITCH_H_DP) / 2
        rect.set(end - dp(SWITCH_W_DP), middle - half, end, middle + half)
        fill.color = if (on) look.accent else ColorUtils.setAlphaComponent(look.muted, OFF_TRACK_ALPHA)
        val track = mirrored(rect)
        canvas.drawRoundRect(track, half, half, fill)
        fill.color = if (on) Color.WHITE else look.card
        val atEnd = on != (layoutDirection == LAYOUT_DIRECTION_RTL)
        val cx = if (atEnd) track.right - half else track.left + half
        canvas.drawCircle(cx, middle, half - dp(THUMB_GAP_DP), fill)
    }

    // Light | Dark, the one shown marked in the accent; read from the
    // start, so Light comes first in either direction.
    private fun drawPill(canvas: Canvas, look: Look, end: Float, top: Float) {
        style(look.ink, PILL_SP, bold = false)
        val gap = dp(PILL_PAD_DP)
        val lightW = text.measureText(light) + gap * 2
        val darkW = text.measureText(dark) + gap * 2
        val height = dp(PILL_H_DP)
        val radius = height / 2
        rect.set(end - lightW - darkW, top, end, top + height)
        fill.color = look.card
        canvas.drawRoundRect(mirrored(rect), radius, radius, fill)
        val shownLeft = if (night) end - darkW else end - lightW - darkW
        rect.set(shownLeft, top, shownLeft + if (night) darkW else lightW, top + height)
        fill.color = ColorUtils.setAlphaComponent(look.accent, PILL_ALPHA)
        canvas.drawRoundRect(mirrored(rect), radius, radius, fill)
        val baseline = top + height / 2 - (text.ascent() + text.descent()) / 2
        text.color = if (night) look.muted else look.ink
        startText(canvas, light, end - lightW - darkW + gap, baseline)
        text.color = if (night) look.ink else look.muted
        startText(canvas, dark, end - darkW + gap, baseline)
    }

    private fun style(color: Int, sp: Float, bold: Boolean) {
        text.color = color
        text.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics)
        text.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    }

    private fun dp(value: Number) = value.toFloat() * resources.displayMetrics.density

    // Nebula: text that starts at x as laid out left to right, at its
    // mirror image right to left, as the Settings pages are.
    private fun startText(canvas: Canvas, words: String, x: Float, baseline: Float) {
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        text.textAlign = if (rtl) Paint.Align.RIGHT else Paint.Align.LEFT
        canvas.drawText(words, if (rtl) width - x else x, baseline, text)
    }

    // A box laid out left to right, at its mirror image right to left.
    private fun mirrored(box: RectF): RectF {
        if (layoutDirection == LAYOUT_DIRECTION_RTL) box.set(width - box.right, box.top, width - box.left, box.bottom)
        return box
    }

    companion object {
        private const val HEIGHT_DP = 188
        private const val PAD_DP = 16
        private const val RADIUS_DP = 20
        private const val TITLE_SP = 18f
        private const val LABEL_SP = 11f
        private const val LABEL_TOP_DP = 68
        private const val CARD_TOP_DP = 78
        private const val CARD_RADIUS_DP = 14
        private const val ROW_SP = 13f
        private const val ROW_INSET_DP = 14
        private const val DOT_DP = 8
        private const val SWITCH_W_DP = 34
        private const val SWITCH_H_DP = 20
        private const val THUMB_GAP_DP = 3
        private const val OFF_TRACK_ALPHA = 0x59
        private const val PILL_SP = 11f
        private const val PILL_PAD_DP = 10
        private const val PILL_H_DP = 24
        private const val PILL_ALPHA = 0x40
        private const val SECONDARY_ALPHA = 0xB3
        private const val OPAQUE = 0xFF shl 24
        private const val TOP_DP = 12

        // The rows' names: a swatch, a switch on and a switch off. Nebula:
        // Themed icons only where the phone has them (Android 13 and up).
        fun rowLabels(themedIcons: Boolean): List<Int> =
            listOf(
                R.string.accent_color,
                R.string.show_labels,
                if (themedIcons) R.string.themed_icons else R.string.icon_shadow
            )

        // Settings as prefs would draw it in one mode: its colors, then the
        // Settings style over them, as SettingsActivity lays them on.
        fun look(context: Context, prefs: LauncherPrefs, night: Boolean): Look {
            val own = if (ThemedColors.isNight(context) == night) context else ThemedColors.inMode(context, night)
            val scheme = SettingsColors.scheme(own, prefs)
            val resolved = Styles.resolve(own, prefs).of(SurfaceId.SETTINGS)
            val page = ColorUtils.compositeColors(resolved.surface, scheme.page or OPAQUE)
            return Look(
                page = page,
                card = SettingsColors.cardOn(resolved.surface, scheme),
                ink = resolved.text,
                muted = if (resolved.textPicked) {
                    ColorUtils.setAlphaComponent(resolved.text, SECONDARY_ALPHA)
                } else {
                    scheme.inkSecondary
                },
                // As SettingsActivity draws the cards' hairlines: the text, faint.
                divider = ColorUtils.setAlphaComponent(resolved.text, SettingsColors.CARD_DIVIDER_ALPHA),
                accent = AccentTheme.settingsColor(own, prefs)
            )
        }

        // The preview put where sample is, which it hides.
        fun over(sample: View, prefs: () -> LauncherPrefs): SettingsWindowPreview {
            val context = sample.context
            val view = SettingsWindowPreview(context)
            view.prefs = prefs
            val parent = sample.parent as ViewGroup
            parent.addView(
                view, parent.indexOfChild(sample),
                LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = context.dp(TOP_DP) }
            )
            sample.visibility = View.GONE
            view.refresh()
            return view
        }
    }
}
