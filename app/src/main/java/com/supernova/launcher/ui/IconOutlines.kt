package com.supernova.launcher.ui

import android.graphics.Color
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.core.graphics.drawable.toDrawable
import com.supernova.launcher.data.CustomShapeSpec
import com.supernova.launcher.data.IconShape

// Nebula: an icon shape's path, as a folder's plate is cut to it, and that
// path's outline for FolderIconFit.
internal object IconOutlines {

    // null: a folder's plate with no shape, a rounded square.
    fun path(shape: IconShape?, custom: CustomShapeSpec?, size: Int): Path =
        if (shape == IconShape.SYSTEM) {
            systemMask(size)
        } else {
            shape?.pathFor(size.toFloat(), custom) ?: Path().apply {
                val side = size.toFloat()
                addRoundRect(RectF(0f, 0f, side, side), side * CORNER, side * CORNER, Path.Direction.CW)
            }
        }

    // Read again each time: the system's shape can change while we run.
    fun of(shape: IconShape?, custom: CustomShapeSpec?): FolderIconFit.Outline {
        // Each point as its place along the path, x and y.
        val along = path(shape, custom, SIZE).approximate(ERROR)
        return FolderIconFit.Outline(
            FloatArray(along.size / PER_POINT * 2) {
                along[it / 2 * PER_POINT + 1 + it % 2] / SIZE - MIDDLE
            }
        )
    }

    // The System shape: the platform's own icon mask at this size.
    private fun systemMask(size: Int): Path {
        val icon = AdaptiveIconDrawable(Color.BLACK.toDrawable(), Color.BLACK.toDrawable())
        icon.setBounds(0, 0, size, size)
        return Path(icon.iconMask)
    }

    private const val CORNER = 0.24f
    private const val MIDDLE = 0.5f
    private const val SIZE = 100
    private const val ERROR = 0.1f
    private const val PER_POINT = 3
}
