package com.supernova.launcher.widget

import android.content.Context
import android.graphics.Color
import androidx.core.content.edit
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.ResolvedSurface

// Nebula: any widget's own look, kept as a Blur panel's is (BlurPanels, by
// widget id): a background of tint and blurred wallpaper behind it, padding
// between that and the widget, a tint, a blur and a shadow on the widget's
// content, and a shadow under the background. A widget with none stored has
// none of it, and is drawn as it always was. Set in the widget's Style
// screen (ui/WidgetStyleScreen).
object WidgetLooks {

    // The theme's colours a look that follows the style wears: the Windows
    // and menus kind's cards (Material You's tones while that is on), as
    // drawn now. Kept in shared prefs, for a Clock redrawn with no launcher
    // running to ask (an alarm, midnight).
    data class Followed(val surface: Int, val text: Int)

    private const val FILE = "nebula_widget_follow"
    private const val KEY_SURFACE = "surface"
    private const val KEY_TEXT = "text"

    @Volatile
    private var followed: Followed? = null

    // From WidgetTheme.sync, with each change of settings or wallpaper: the
    // looks that follow the style are drawn again when its colours moved.
    fun follow(context: Context, cards: ResolvedSurface) {
        val next = Followed(cards.surface, cards.text)
        if (next == followedOf(context)) return
        followed = next
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit {
            putInt(KEY_SURFACE, next.surface)
            putInt(KEY_TEXT, next.text)
        }
        BlurPanels.redraw()
        ClockWidgetProvider.updateAll(context)
    }

    private fun followedOf(context: Context): Followed? = followed ?: run {
        val store = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        store.takeIf { it.contains(KEY_SURFACE) }
            ?.let { Followed(it.getInt(KEY_SURFACE, 0), it.getInt(KEY_TEXT, Color.WHITE)) }
            ?.also { followed = it }
    }

    // The look as it is drawn: its own colours, or the theme's while it
    // follows the style (read now, so a theme or wallpaper change carries).
    fun worn(context: Context, look: BlurPanelConfig): BlurPanelConfig =
        if (look.followStyle) worn(look, followedOf(context)) else look

    // The background takes the theme's surface, a Clock's text its text;
    // another widget's content tint stays its own (WidgetLooks.apply reads
    // it from the look as stored). Without the theme known yet, its own.
    internal fun worn(look: BlurPanelConfig, theme: Followed?): BlurPanelConfig =
        if (!look.followStyle || theme == null) {
            look
        } else {
            look.copy(
                color = HexColor.format(theme.surface), gradient = false,
                contentColor = HexColor.format(theme.text), contentGradient = null
            )
        }

    // The look on the host view, again: whenever it changes (BlurPanels
    // redraws the views it tracks) and when the view gets its widget.
    fun apply(host: SupernovaWidgetHostView) {
        val context = host.context
        val id = host.appWidgetId
        val panel = BlurPanels.isPanel(host.appWidgetInfo)
        BlurPanels.track(host, id)
        val look = if (panel || BlurPanels.has(context, id)) BlurPanels.of(context, id) else null
        val background = host.background
        when {
            look == null -> if (background is BlurPanelDrawable) host.background = null
            background is BlurPanelDrawable -> background.refresh()
            else -> host.background = BlurPanelDrawable(host, id)
        }
        val density = context.resources.displayMetrics.density
        val padding = if (panel || look == null) 0 else (look.paddingDp * density).toInt()
        host.setPadding(padding, padding, padding, padding)
        // A Clock takes the content's colour as its text's (ClockDecor), on
        // a fresh update, which sets its own colours first (a look taken off
        // gives them back), and its shadow as its text's; anything else
        // wears them on its content as a whole.
        val clock = ClockDecor.isClock(context, host.appWidgetInfo)
        if (clock) ClockWidgetProvider.update(context, id)
        onContent(host, look, clock || panel, density)
        host.backShadow = look?.takeIf { !panel && it.castsShadow() }?.backShadow
        host.lookCornerPx = look?.takeUnless { panel }?.let { it.cornerDp * density }
    }

    // The tint, blur and shadow on the content. ownText: a Clock's or a
    // panel's, whose text takes the colour and shadow (or has none).
    private fun onContent(host: SupernovaWidgetHostView, look: BlurPanelConfig?, ownText: Boolean, density: Float) {
        host.contentTint = look?.contentColor?.let(HexColor::parse)?.takeIf { Color.alpha(it) > 0 && !ownText }
        host.contentBlurPx = (look?.contentBlur ?: 0) * BlurPanelConfig.CONTENT_BLUR_MAX_DP * density /
            BlurPanelConfig.BLUR_MAX
        host.contentShadow = look?.contentShadow?.takeIf { it.shown && !ownText }
    }
}
