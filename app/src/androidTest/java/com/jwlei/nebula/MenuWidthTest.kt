package com.jwlei.nebula

import android.content.Intent
import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.MenuPlace
import com.jwlei.nebula.ui.NebulaPopupMenu
import com.jwlei.nebula.ui.PopupMenuStyle
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: what parts a menu's groups of rows, a line or a gap, leaves the menu
// as wide as its widest row (#53).
@RunWith(AndroidJUnit4::class)
class MenuWidthTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun aDividerOrGapDoesNotWidenTheMenu() {
        val settings = Intent(context, SettingsActivity::class.java)
        ActivityScenario.launch<SettingsActivity>(settings).use { scenario ->
            scenario.onActivity { activity ->
                PopupMenuStyle.entries.forEach { style ->
                    val parted = menu(activity, style, MenuPlace.CONTEXT)
                    val whole = menu(activity, style, MenuPlace.ACTION)
                    assertTrue("$style has nothing between its groups", parted.measuredHeight > whole.measuredHeight)
                    assertEquals("$style", whole.measuredWidth, parted.measuredWidth)
                }
            }
        }
    }

    // Two rows, measured as the menu is when it opens. place: the first one's,
    // which CONTEXT parts from the second.
    private fun menu(activity: SettingsActivity, style: PopupMenuStyle, place: MenuPlace): View {
        val surface = Styles.resolve(activity, LauncherPrefs()).of(SurfaceId.POPUP)
        val menu = NebulaPopupMenu(activity, surface, speed = 0f, style = style)
        menu.addRow("Pin", R.drawable.ic_menu_add, place) {}
        menu.addRow("Edit", R.drawable.ic_menu_edit) {}
        val screen = activity.resources.displayMetrics
        return menu.previewView().apply {
            measure(
                View.MeasureSpec.makeMeasureSpec(screen.widthPixels, View.MeasureSpec.AT_MOST),
                View.MeasureSpec.makeMeasureSpec(screen.heightPixels, View.MeasureSpec.AT_MOST)
            )
        }
    }
}
