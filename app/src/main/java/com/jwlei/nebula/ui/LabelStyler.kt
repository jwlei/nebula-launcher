package com.jwlei.nebula.ui

import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.widget.TextView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.data.SettingEnumSerializer
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId
import java.util.EnumMap

@kotlinx.serialization.Serializable(with = LabelFont.Names::class)
enum class LabelFont {
    DEFAULT,
    CONDENSED,
    SERIF,
    MONOSPACE,
    // Nebula: the user's own file (OwnFont).
    OWN;

    // Its name in the store and in a backup, read back leniently.
    object Names : SettingEnumSerializer<LabelFont>("LabelFont", entries, DEFAULT)

    companion object {
        fun fromName(name: String): LabelFont = Names.parse(name)
    }
}

// Applies the label-appearance prefs (size, color, shadow, font) to any icon
// label. Visibility stays a per-surface decision at the call site.
object LabelStyler {

    // Typeface.create walks font families; resolve each font exactly once.
    private val typefaces = EnumMap<LabelFont, Typeface>(LabelFont::class.java)

    // Nebula: LabelTypefaces, past a phone that swaps them; the first run's
    // samples are drawn in them too.
    internal fun typefaceFor(font: LabelFont): Typeface =
        // Kept by OwnFont, which knows when its file changes.
        if (font == LabelFont.OWN) LabelTypefaces.of(font) else typefaces.getOrPut(font) { LabelTypefaces.of(font) }

    // The font a surface's labels are in (its own, else the desktop's).
    fun typeface(prefs: LauncherPrefs, context: LabelContext): Typeface =
        typefaceFor(
            LabelConfig.decode(
                prefs.labels.labelConfig
            ).drawn(context).font?.let(LabelFont::fromName) ?: prefs.labels.labelFont
        )

    // Labels drawn over the wallpaper stay light in both themes; labels on an
    // app surface read like the rest of that surface's text, its style's
    // text color and minimum contrast included, which unstyled is the theme's
    // (the dock's, light like the wallpaper's). The dock counts as a surface
    // only while it draws a background. Label color covers the home screen
    // and every surface whose style picks no text color. With neither set,
    // each needs its own default, so the caller says which it is. The context
    // resolves per-surface overrides (labelConfig pref); every unset field
    // inherits the desktop label prefs.
    fun apply(
        view: TextView,
        prefs: LauncherPrefs,
        onWallpaper: Boolean,
        context: LabelContext = LabelContext.DESKTOP,
        // A tile in a grid of rows (drawer, folder), not a list row.
        inGrid: Boolean = true
    ) {
        val override = LabelConfig.decode(prefs.labels.labelConfig).drawn(context)
        val surface = when (context) {
            LabelContext.DRAWER, LabelContext.SEARCH -> SurfaceId.DRAWER
            LabelContext.FOLDER -> SurfaceId.FOLDER
            LabelContext.INDEX -> SurfaceId.INDEX
            LabelContext.DOCK ->
                SurfaceId.DOCK.takeIf { prefs.dock.dockBgStyle != DockBgStyle.NONE }
            LabelContext.DESKTOP -> null
        }
        val look = surface?.let { Styles.resolve(view.context, prefs).of(it) }
        // Nebula: straight on a wallpaper that takes dark text, dark (WallpaperLabels).
        val bare = onWallpaper && look == null
        val dark = WallpaperLabels.on(view.context, prefs, bare)
        val fallback = when {
            look != null -> look.text
            onWallpaper -> WallpaperLabels.color(view.context.getColor(R.color.onWallpaper), dark)
            else -> view.context.getColor(R.color.textPrimary)
        }
        val size = (override.size ?: prefs.labels.labelSize).coerceIn(9, 18)
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, size.toFloat())
        // A text color picked for the surface is the more particular choice:
        // with Label color first, the Text tab never reached the labels (#416).
        view.setTextColor(labelColorOn(fallback, look?.textPicked == true, prefs.labels.labelColor))
        view.typeface = typeface(prefs, context)
        applyLines(view, prefs, context, inGrid)
        // Nebula: dp-sized, and automatic for light labels on a light
        // wallpaper while the pref is off (LabelShadow).
        LabelShadow.follow(prefs)
        LabelShadow.apply(view, override, prefs, bare, dark && prefs.labels.labelColor.isEmpty())
    }

    private fun applyLines(view: TextView, prefs: LauncherPrefs, context: LabelContext, inGrid: Boolean) {
        // Each surface declares its own maxLines in XML; remember that value
        // on the view so single-line can be undone on a recycled bind.
        val surfaceMax = view.getTag(R.id.tag_default_max_lines) as? Int
            ?: view.maxLines.also { view.setTag(R.id.tag_default_max_lines, it) }
        val targetMax = if (singleLineFor(context, prefs)) 1 else surfaceMax
        if (view.maxLines != targetMax) view.maxLines = targetMax
        reserveLines(view, if (inGrid && evenRows(context, prefs)) targetMax else 0)
    }

    // Whether a surface draws its labels on one line. The dock is a row of
    // narrow slots sized to fit however many icons the dockCount pref asks
    // for, so a wrapped label there reads as a broken word ("Chro" over "me")
    // and doubles the dock's height; it defaults to one line while
    // every other surface follows the global labelSingleLine pref. An explicit
    // per-context override still wins over both, so the two-line dock is a
    // switch away. Settings reads the same function, so the toggle it shows is
    // the value the dock actually renders with.
    fun singleLineFor(context: LabelContext, prefs: LauncherPrefs): Boolean =
        LabelConfig.decode(prefs.labels.labelConfig).drawn(context).singleLine
            ?: (context == LabelContext.DOCK || prefs.labels.labelSingleLine)

    // Whether a surface's grid rows keep room for every label line it allows
    // (#347): rows of short names otherwise sit closer together than rows
    // with a wrapped one. Only the drawer, folders, Search by index and
    // search lay labels out in rows of varying height; the desktop and dock
    // place icons by cell. Nebula: one switch on Icons and labels
    // (labelEvenRows), which a page's Custom labels can set otherwise, as
    // Single-line labels is. The switch each page had is carried into that
    // (EvenRowsMove).
    fun evenRows(context: LabelContext, prefs: LauncherPrefs): Boolean = when (context) {
        LabelContext.DESKTOP, LabelContext.DOCK -> false
        else -> LabelConfig.decode(prefs.labels.labelConfig).drawn(context).evenRows ?: prefs.labels.labelEvenRows
    }

    // Holds a label at `lines` lines tall, 0 for its text's own height. A
    // reserved label keeps its text at the top, under the icon, so a short
    // name lines up with a wrapped neighbour's first line.
    // Only undoes a reserve this set, so a label's own minimum stays.
    private fun reserveLines(view: TextView, lines: Int) {
        val old = view.minLines
        if (old == lines || (lines <= 1 && old <= 1)) return
        view.minLines = lines
        val horizontal = view.gravity and Gravity.HORIZONTAL_GRAVITY_MASK
        view.gravity = horizontal or if (lines > 1) Gravity.TOP else Gravity.CENTER_VERTICAL
    }

    // Caps a label at `lines` lines, dropping any reserve above that: a
    // tight tile's single line must not keep a second line's room.
    fun capLines(view: TextView, lines: Int) {
        if (view.maxLines != lines) view.maxLines = lines
        if (view.minLines > lines) reserveLines(view, lines)
    }

    fun parseColor(raw: String, fallback: Int = Color.WHITE): Int =
        if (raw.isEmpty()) fallback else runCatching { Color.parseColor(raw) }.getOrDefault(fallback)
}

// Nebula: a label's colour on a surface whose text is `text`: the Label
// color the person set (`labelColor`, empty for none) over it, unless the
// surface's style picked its text colour, the more particular choice. One
// rule for every surface an app's label stands on: the drawer, its dock,
// Search by index, search's tiles.
fun labelColorOn(text: Int, textPicked: Boolean, labelColor: String): Int =
    if (textPicked) text else LabelStyler.parseColor(labelColor, text)
