package com.supernova.launcher

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.children
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.MenuPlace
import com.supernova.launcher.ui.NotificationLine
import com.supernova.launcher.ui.SupernovaPopupMenu
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: a folder's long-press menu (#39): its apps' notifications on top,
// each with its app's icon, and the next one's in a cleared one's place.
@RunWith(AndroidJUnit4::class)
class FolderMenuNotificationsTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val chat = NotificationLine.App("Chat", ColorDrawable(Color.RED))
    private val mail = NotificationLine.App("Mail", ColorDrawable(Color.BLUE))

    @Test
    fun theyTopTheMenuAndAClearedOneGivesWayToTheNext() {
        val settings = Intent(context, SettingsActivity::class.java)
        ActivityScenario.launch<SettingsActivity>(settings).use { scenario ->
            scenario.onActivity { activity ->
                val surface = Styles.resolve(activity, LauncherPrefs()).of(SurfaceId.POPUP)
                val menu = SupernovaPopupMenu(activity, surface, speed = 0f)
                var cleared = 0
                menu.addNotification(NotificationLine("Ann", "Hi", { cleared++ }, {}, chat))
                menu.addRow("Edit", R.drawable.ic_menu_edit) {}
                menu.addRow("Move to Home", R.drawable.ic_menu_add, MenuPlace.CONTEXT) {}
                menu.nextNotification = { NotificationLine("Offer", "New", null, {}, mail) }
                val view = menu.previewView()

                assertEquals(listOf("Ann  —  Hi", "Move to Home", "Edit"), view.texts().map { it.text.toString() })
                val row = view.texts().first().parent as ViewGroup
                assertSame(chat.icon, (row.getChildAt(0) as ImageView).drawable)
                assertEquals("Chat, Ann  —  Hi", row.contentDescription)

                val clear = row.createAccessibilityNodeInfo().actionList
                    .first { it.label == activity.getString(R.string.remove) }
                row.performAccessibilityAction(clear.id, null)

                assertEquals(1, cleared)
                assertEquals(listOf("Offer  —  New", "Move to Home", "Edit"), view.texts().map { it.text.toString() })
                assertSame(mail.icon, (row.getChildAt(0) as ImageView).drawable)
                assertEquals("Mail, Offer  —  New", row.contentDescription)
            }
        }
    }

    private fun View.texts(): List<TextView> = when (this) {
        is TextView -> listOf(this)
        is ViewGroup -> children.flatMap { it.texts() }.toList()
        else -> emptyList()
    }
}
