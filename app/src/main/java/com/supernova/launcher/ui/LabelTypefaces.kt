package com.supernova.launcher.ui

import android.graphics.Paint
import android.graphics.Typeface
import java.io.File

// Nebula: the letterings a label can be in. Some phones draw every one of
// the system's fonts as their own (OxygenOS puts OPPO's sans in place of
// them as a Paint is given one, and keeps only the weight), so Narrow, Serif
// and Mono all came out the same there. A font read from its file is left
// alone. The file is only used where the swap is seen: elsewhere the
// system's family is the better one, with its other weights and scripts.
object LabelTypefaces {

    private const val SAMPLE = "Hamburgefonstiv 0123"
    private const val SAMPLE_SIZE = 100f

    // A family, its file on Android's own system image, and that file's axes
    // for it (Narrow is Roboto at three quarters of its width).
    private class Source(val family: String, val file: String, val axes: String? = null)

    private val CONDENSED = Source("sans-serif-condensed", "/system/fonts/Roboto-Regular.ttf", "'wdth' 75")
    private val SERIF = Source("serif", "/system/fonts/NotoSerif-Regular.ttf")
    private val MONOSPACE = Source("monospace", "/system/fonts/DroidSansMono.ttf")

    fun of(font: LabelFont): Typeface = when (font) {
        LabelFont.DEFAULT -> Typeface.SANS_SERIF
        LabelFont.CONDENSED -> drawn(CONDENSED)
        LabelFont.SERIF -> drawn(SERIF)
        LabelFont.MONOSPACE -> drawn(MONOSPACE)
        LabelFont.OWN -> OwnFont.typeface() ?: Typeface.SANS_SERIF
    }

    private fun drawn(source: Source): Typeface {
        val system = Typeface.create(source.family, Typeface.NORMAL)
        return if (isSwapped(system)) fromFile(source) ?: system else system
    }

    // As wide as the plain font to the pixel: it is the plain font.
    private fun isSwapped(font: Typeface): Boolean = width(font) == width(Typeface.SANS_SERIF)

    private fun width(font: Typeface): Float = Paint().run {
        textSize = SAMPLE_SIZE
        typeface = font
        measureText(SAMPLE)
    }

    // Null where the phone has no such file, or one that can't be read.
    private fun fromFile(source: Source): Typeface? {
        val file = File(source.file)
        if (!file.canRead()) return null
        val builder = Typeface.Builder(file).setFallback(source.family)
        source.axes?.let(builder::setFontVariationSettings)
        return builder.build()
    }
}
