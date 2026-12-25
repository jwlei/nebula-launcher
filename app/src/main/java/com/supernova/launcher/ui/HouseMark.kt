package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import androidx.annotation.StringRes
import androidx.core.graphics.withTranslation
import com.supernova.launcher.R

// Nebula: the home page's dot in the page indicator: a house, without the door
// edit mode's larger one has (ic_edit_home), which would be a speck here.
internal class HouseMark {
    private val path = Path()
    private var builtFor = 0f

    // Centred on x and y, reaching half to each side.
    fun draw(canvas: Canvas, x: Float, y: Float, half: Float, paint: Paint) {
        if (half != builtFor) build(half)
        canvas.withTranslation(x, y) { drawPath(path, paint) }
    }

    private fun build(half: Float) {
        builtFor = half
        path.rewind()
        OUTLINE.forEachIndexed { at, (x, y) ->
            if (at == 0) path.moveTo(x * half, y * half) else path.lineTo(x * half, y * half)
        }
        path.close()
    }

    private companion object {
        const val TOP = 0.85f
        const val EAVES = 0.05f
        const val WALL = 0.7f
        val OUTLINE = listOf(
            0f to -TOP, 1f to EAVES, WALL to EAVES, WALL to TOP, -WALL to TOP, -WALL to EAVES, -1f to EAVES
        )
    }
}

// What a screen reader says of a page's dot: the home page, the one the Home
// button goes to, is named (Supernova #687). home: null where there is none.
internal fun pageDescription(context: Context, page: Int, pages: Int, home: Int?): String =
    context.getString(pageDescriptionRes(page, home), page + 1, pages)

@StringRes
internal fun pageDescriptionRes(page: Int, home: Int?): Int =
    if (page == home) R.string.page_desc_home else R.string.page_desc
