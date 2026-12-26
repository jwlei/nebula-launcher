package com.supernova.launcher

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Parcel
import android.os.UserHandle
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.data.BlankIcon
import com.supernova.launcher.data.ProfileBadge
import com.supernova.launcher.ui.BadgeDrawable
import com.supernova.launcher.ui.BadgeSpec
import com.supernova.launcher.ui.BadgeStyle
import com.supernova.launcher.ui.FolderIconDrawable
import com.supernova.launcher.ui.PausedIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: a transparent icon stays one for a work app, and its mark coming and
// going draws only the icons that have one again.
@RunWith(AndroidJUnit4::class)
class BlankIconTest {

    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext
    private val blank: Drawable get() = BlankIcon.drawable(context)
    private val plain: Drawable = ColorDrawable(Color.BLUE)

    // A profile other than ours, whether or not the device has one.
    private val otherUser: UserHandle = Parcel.obtain().run {
        writeInt(OTHER_USER)
        setDataPosition(0)
        UserHandle.readFromParcel(this).also { recycle() }
    }

    private class Counted(context: Context, icon: Drawable) : ImageView(context) {
        var redraws = 0

        init {
            setImageDrawable(icon)
            redraws = 0
        }

        override fun invalidate() {
            super.invalidate()
            redraws++
        }
    }

    @Test
    fun aWorkAppsTransparentIconHasNoBadge() {
        val icon = blank
        assertSame(icon, ProfileBadge(context).on(icon, otherUser))
    }

    @Test
    fun itIsFoundUnderWhatIsDrawnOverIt() {
        val badge = BadgeDrawable(blank, 1, BadgeSpec(BadgeStyle.DOTS), density = 1f)
        assertTrue(BlankIcon.isIn(badge))
        assertTrue(BlankIcon.isIn(PausedIcon.of(badge, paused = true)))
        assertTrue(BlankIcon.isIn(FolderIconDrawable(listOf(plain, blank), SIZE)))
        assertFalse(BlankIcon.isIn(FolderIconDrawable(listOf(plain), SIZE)))
        assertFalse(BlankIcon.isIn(null))
    }

    @Test
    fun aDragDrawsOnlyTheTransparentOnesAgain() = instrumentation.runOnMainSync {
        val transparent = Counted(context, blank)
        val other = Counted(context, plain)
        val root = FrameLayout(context).apply { listOf<View>(transparent, other).forEach(::addView) }
        BlankIcon.Marks.show(false, root)
        BlankIcon.Marks.duringDrag(true, root)
        BlankIcon.Marks.duringDrag(true, root)
        BlankIcon.Marks.duringDrag(false, root)
        assertEquals(2, transparent.redraws)
        assertEquals(0, other.redraws)
    }

    private companion object {
        const val SIZE = 48
        const val OTHER_USER = 10
    }
}
