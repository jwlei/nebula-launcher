package com.supernova.launcher.widget

import android.graphics.Color
import com.supernova.launcher.ui.theme.HexColor

// Nebula: any widget's own look, kept as a Blur panel's is (BlurPanels, by
// widget id): a background of tint and blurred wallpaper behind it, padding
// between that and the widget, and a tint and a blur on the widget's content.
// A widget with none stored has none of it, and is drawn as it always was.
// Set in the widget's Style screen (ui/WidgetStyleScreen).
object WidgetLooks {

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
        // gives them back); anything else wears it as a tint.
        val clock = ClockDecor.isClock(context, host.appWidgetInfo)
        host.contentTint = look?.contentColor?.let(HexColor::parse)?.takeIf { Color.alpha(it) > 0 && !clock }
        if (clock) ClockWidgetProvider.update(context, id)
        host.contentBlurPx = (look?.contentBlur ?: 0) * BlurPanelConfig.CONTENT_BLUR_MAX_DP * density /
            BlurPanelConfig.BLUR_MAX
        host.lookCornerPx = look?.takeUnless { panel }?.let { it.cornerDp * density }
    }
}
