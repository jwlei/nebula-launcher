package com.supernova.launcher

import android.graphics.Color
import android.graphics.Rect
import android.view.View.MeasureSpec
import android.widget.ImageView
import androidx.appcompat.app.AppCompatDialog
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.data.IconGesture
import com.supernova.launcher.databinding.SheetAppEditBinding
import com.supernova.launcher.ui.GestureRows
import com.supernova.launcher.ui.TargetIcon
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class GestureRowIconTest {
    // Nebula (#12): the catalog hands every view the same instance of an app's
    // icon, and the row's small size went to the icon on the home screen too.
    @Test
    fun anAppPickedForAGestureKeepsItsSizeOnTheHomeScreen() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync {
            // Never shown: its inflater makes the sheet's buttons Material ones,
            // as an activity's does.
            val dialog = AppCompatDialog(instrumentation.targetContext, R.style.Theme_Supernova).apply { create() }
            val context = dialog.context
            val shared = createBitmap(ICON_PX, ICON_PX).apply { eraseColor(Color.RED) }.toDrawable(context.resources)
            val home = ImageView(context).apply { setImageDrawable(shared) }
            val exactly = MeasureSpec.makeMeasureSpec(ICON_PX, MeasureSpec.EXACTLY)
            home.measure(exactly, exactly)
            home.layout(0, 0, ICON_PX, ICON_PX)

            val sheet = SheetAppEditBinding.inflate(dialog.layoutInflater)
            GestureRows(
                sheet,
                labelOf = { "Camera" },
                onEdit = { _, _ -> },
                targetOf = { gesture -> "camera/.Main@0".takeIf { gesture == IconGesture.UP } },
                iconOf = { target -> shared.takeIf { target != null } }
            ).show(true)

            val small = TargetIcon.sizeFor(sheet.swipeUpValue.textSize)
            assertEquals("in the row", Rect(0, 0, small, small), sheet.swipeUpValue.compoundDrawablesRelative[0].bounds)
            assertEquals("on the home screen", Rect(0, 0, ICON_PX, ICON_PX), home.drawable.bounds)
        }
    }

    private companion object {
        const val ICON_PX = 144
    }
}
