package com.jwlei.nebula

import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.MenuPlace
import com.jwlei.nebula.ui.NebulaPopupMenu
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: Add to with the menu's actions as icons: one + that opens its
// choices as rows under the icons, and closes them again.
@RunWith(AndroidJUnit4::class)
class MenuIconFoldTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun onePlusOpensItsChoicesAsTextAndClosesThem() {
        val settings = Intent(context, SettingsActivity::class.java)
        ActivityScenario.launch<SettingsActivity>(settings).use { scenario ->
            scenario.onActivity { activity ->
                val surface = Styles.resolve(activity, LauncherPrefs()).of(SurfaceId.POPUP)
                val menu = NebulaPopupMenu(activity, surface, speed = 0f)
                menu.actionIcons = true
                var picked = ""
                menu.addFold("Add to", R.drawable.ic_menu_add) {
                    add("Home", R.drawable.ic_menu_add, "Add to Home") { picked = "home" }
                    add("Tab", R.drawable.ic_menu_add, "Move to tab") { picked = "tab" }
                }
                menu.addRow("Edit", R.drawable.ic_menu_edit) {}
                val view = menu.previewView()

                val plus = view.all().single { it.contentDescription == "Add to" }
                assertEquals(2, (plus.parent as ViewGroup).childCount)
                assertEquals(emptyList<String>(), view.words())
                assertEquals(activity.getString(R.string.a11y_collapsed), ViewCompat.getStateDescription(plus))

                plus.performClick()
                assertEquals(listOf("Add to Home", "Move to tab"), view.words())
                assertEquals(activity.getString(R.string.a11y_expanded), ViewCompat.getStateDescription(plus))

                plus.performClick()
                assertEquals(emptyList<String>(), view.words())

                plus.performClick()
                view.all().single { it.contentDescription == "Move to tab" }.performClick()
                assertEquals("tab", picked)
            }
        }
    }

    // Asked for twice, the menu has the divider it had, and no other.
    @Test
    fun theDividersAreDrawnOnce() {
        val settings = Intent(context, SettingsActivity::class.java)
        ActivityScenario.launch<SettingsActivity>(settings).use { scenario ->
            scenario.onActivity { activity ->
                val surface = Styles.resolve(activity, LauncherPrefs()).of(SurfaceId.POPUP)
                val menu = NebulaPopupMenu(activity, surface, speed = 0f)
                menu.addRow("Pin", R.drawable.ic_menu_add, place = MenuPlace.CONTEXT) {}
                menu.addRow("Edit", R.drawable.ic_menu_edit) {}
                val once = menu.previewView().all().size
                assertEquals(once, menu.previewView().all().size)
            }
        }
    }

    // The words of the rows that show.
    private fun View.words(): List<String> = all().filterIsInstance<TextView>()
        .filter { (it.parent as View).isVisible }.map { it.text.toString() }

    private fun View.all(): List<View> =
        listOf(this) + ((this as? ViewGroup)?.children?.flatMap { it.all() }?.toList().orEmpty())
}
