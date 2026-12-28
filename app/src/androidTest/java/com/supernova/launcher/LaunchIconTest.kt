package com.supernova.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.view.View
import android.view.View.MeasureSpec
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.drawToBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.modes.AppRow
import com.supernova.launcher.ui.BadgeDrawable
import com.supernova.launcher.ui.BadgeSpec
import com.supernova.launcher.ui.BadgeStyle
import com.supernova.launcher.ui.LaunchIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: the icon an app opens out of, and its colour: found in every kind of
// row and tile, and never coloured by a badge.
@RunWith(AndroidJUnit4::class)
class LaunchIconTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext

    private fun grey(): Drawable =
        createBitmap(SIZE, SIZE).apply { eraseColor(Color.DKGRAY) }.toDrawable(context.resources)

    private fun laidOut(view: View) = view.apply {
        val exactly = MeasureSpec.makeMeasureSpec(SIZE * 2, MeasureSpec.EXACTLY)
        measure(exactly, exactly)
        layout(0, 0, SIZE * 2, SIZE * 2)
    }

    private fun tile(id: Int) = FrameLayout(context).apply {
        addView(ImageView(context).apply { this.id = id }, FrameLayout.LayoutParams(SIZE, SIZE))
    }

    private fun colorOf(icon: Drawable, underBadge: (Drawable) -> Int? = { null }): Int? {
        val view = laidOut(ImageView(context).apply { setImageDrawable(icon) })
        val picture: Bitmap = view.drawToBitmap()
        return LaunchIcon.color(view, picture, underBadge)
    }

    @Test
    fun itIsFoundInEveryTileAndRow() = instrumentation.runOnMainSync {
        for (id in listOf(R.id.icon, R.id.appIcon, R.id.resultIcon, R.id.topHitIcon)) {
            val item = laidOut(tile(id))
            assertSame(item.findViewById(id), LaunchIcon.shownIn(item))
        }
    }

    @Test
    fun theListsRowHasItsOwnAndNoneWithIconsOff() = instrumentation.runOnMainSync {
        val row = AppRow(context).apply { icon.minimumWidth = SIZE; icon.minimumHeight = SIZE }
        assertSame(row.icon, LaunchIcon.shownIn(laidOut(row)))
        row.icon.visibility = View.GONE
        assertNull(LaunchIcon.shownIn(laidOut(row)))
    }

    @Test
    fun aRedCountDoesNotColourAGreyIcon() = instrumentation.runOnMainSync {
        val counted = BadgeDrawable(grey(), 1, BadgeSpec(BadgeStyle.NUMERIC), density = 1f)
        assertEquals(Color.DKGRAY, colorOf(counted))
        assertEquals(Color.DKGRAY, colorOf(grey()))
    }

    @Test
    fun aWorkAppsColourIsTheOneFromBeforeItsBadge() = instrumentation.runOnMainSync {
        val icon = grey()
        val counted = BadgeDrawable(icon, 1, BadgeSpec(BadgeStyle.DOTS), density = 1f)
        assertEquals(Color.GREEN, colorOf(counted) { if (it === icon) Color.GREEN else null })
    }

    private companion object {
        const val SIZE = 96
    }
}
