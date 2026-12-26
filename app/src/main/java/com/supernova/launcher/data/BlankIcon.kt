package com.supernova.launcher.data

import android.content.res.Resources
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable

// Nebula: "Transparent" in the icon picker (#21): nothing drawn where the icon
// is, and the place still taken, tapped and held as ever. Kept the way an
// AppIconSource pick is, under a pack name no installed package can have. No
// shape, glass or shadow is drawn for it.
object BlankIcon {

    const val PACK = "supernova:blank"
    const val NAME = "blank"

    fun isBlank(pack: String?): Boolean = pack == PACK

    // Its size is only what is told of it: every place draws an icon to fit.
    fun drawable(resources: Resources): Drawable = createBitmap(SIZE_PX, SIZE_PX).toDrawable(resources)

    private const val SIZE_PX = 48
}
