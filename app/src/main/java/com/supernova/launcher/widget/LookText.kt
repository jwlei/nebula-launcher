package com.supernova.launcher.widget

import android.content.Context
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.ui.theme.ContrastRatio
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.widget.own.OwnWidget
import java.util.concurrent.ConcurrentHashMap

// Nebula: what the content colour of a widget's look
// (BlurPanelConfig.contentColor) goes on, by the kind of widget.
enum class LookText {
    // Its words, which also wear the text colour of wherever the look takes
    // its colours from: a Clock and an open folder. A Blur panel, which has
    // no words, is kept as these are.
    WORN,

    // Its words alone, and only the colour picked for them: Nebula's other
    // widgets that have any. Their pictures and their panel keep theirs.
    OWN,

    // All it shows, as a tint: another app's widget, whose words can't be
    // reached one by one, and a Photo frame, which has none.
    TINT;

    companion object {

        // provider: "package/class", as a placed widget keeps it.
        fun of(provider: String?, packageName: String): LookText {
            val name = provider?.substringAfter('/').orEmpty()
            return when {
                provider?.substringBefore('/') != packageName -> TINT
                name in WORDED -> OWN
                ClockWidgetProvider.isClock(name) || FolderWidgetProvider.isFolder(provider) ||
                    BlurPanels.isPanel(provider) -> WORN
                else -> TINT
            }
        }

        private val WORDED: Set<String> =
            (OwnWidget.entries - OwnWidget.PHOTO).map { it.provider.name }.toSet() +
                CalendarWidgetProvider::class.java.name
    }
}

// Nebula: the text colour picked for one of Nebula's own widgets
// (LookText.OWN), as its drawing takes it. The widget draws itself, on a
// thread of its own and with no launcher to ask, so it reads the colour from
// its look, and is drawn again when that moves.
object LookInk {

    // The colour each was last asked to be drawn in, "" for its own.
    private val asked = ConcurrentHashMap<Int, String>()

    // The widget's text colours with the one picked for it, own without one.
    fun on(context: Context, widgetId: Int, own: WidgetTheme.Text): WidgetTheme.Text {
        val look = BlurPanels.takeIf { it.has(context, widgetId) }?.of(context, widgetId)
        val picked = look?.contentColor?.let(HexColor::parse) ?: return own
        return WidgetTheme.Text(over(own.main, picked), over(own.secondary, picked))
    }

    // From the view that shows it (WidgetLooks.apply), each time its look is
    // put on: drawn again only for another colour.
    fun follow(context: Context, widgetId: Int, provider: String?, look: BlurPanelConfig?) {
        val next = look?.contentColor.orEmpty()
        if (asked.put(widgetId, next).orEmpty() == next) return
        OwnWidget.of(context, provider)?.redraw(context, widgetId) ?: CalendarWidgetProvider.redraw(context, widgetId)
    }

    // The picked colour over the text's own, as strong as its opacity says,
    // and the text as see-through as it was: what a tint made of the text,
    // so a colour picked as one still reads the same on it.
    internal fun over(own: Int, picked: Int): Int =
        ColorUtils.setAlphaComponent(ContrastRatio.over(picked, own), own ushr ALPHA_SHIFT)

    private const val ALPHA_SHIFT = 24
}
