package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.appcompat.widget.AppCompatImageView
import androidx.core.view.children
import androidx.core.view.isVisible

// Nebula: the icon in a tile with its label, on the home screen, in the dock
// and in the drawer. A folder's icon is told here how far its apps may reach
// past it (FolderAppSize.room), and how much it is stretched, for its outline:
// only the tile knows the size the icon is shown at and the gaps round it, and
// both can change after the icon was made (a page fits its icons to its
// cells). Told at every draw, as a drawer folder's icon can be in more than
// one tile.
class TileIconView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : AppCompatImageView(context, attrs) {

    override fun onDraw(canvas: Canvas) {
        val shown = drawable
        val icon = if (shown is BadgeDrawable) shown.icon else shown
        if (icon is FolderIconDrawable) {
            roomInTile()?.let { icon.room = it }
            icon.stretch = stretched()
        }
        super.onDraw(canvas)
    }

    private val matrixValues = FloatArray(MATRIX_SIZE)

    private fun stretched(): Float {
        imageMatrix.getValues(matrixValues)
        return matrixValues[Matrix.MSCALE_X]
    }

    private fun roomInTile(): Float? {
        val tile = parent as? ViewGroup ?: return null
        // A label hidden on its own item is laid out unseen: nothing to keep off.
        val label = tile.children.firstOrNull { it is TextView && it.isVisible && it.text.isNotBlank() }
        return FolderAppSize.room(placeOf(this), tile.width, tile.height, label?.let(::placeOf))
    }

    private fun placeOf(view: View) = FolderAppSize.Place(view.left, view.top, view.right, view.bottom)

    private companion object {
        const val MATRIX_SIZE = 9
    }
}
