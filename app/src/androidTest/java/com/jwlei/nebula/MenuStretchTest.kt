package com.jwlei.nebula

import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.View
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.MenuPlace
import com.jwlei.nebula.ui.MenuZone
import com.jwlei.nebula.ui.NebulaPopupMenu
import com.jwlei.nebula.ui.PopupMenuStyle
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: no mix of rows and menu settings makes a long-press menu take the
// room it is given (#53, #59): offered three screens' width it is as wide as
// when offered one.
@RunWith(AndroidJUnit4::class)
class MenuStretchTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private data class Look(
        val style: PopupMenuStyle, val card: Boolean, val tiles: Boolean, val icons: Boolean,
        val zone: MenuZone, val divider: Boolean
    )

    private enum class Part { NOTIFICATIONS, SHORTCUTS, MORE_SHORTCUTS, HELD_ROW, ADD_TO, ACTIONS }

    @Test
    fun noMixOfRowsAndSettingsStretchesTheMenu() {
        val stretched = mutableListOf<String>()
        var tried = 0
        val settings = Intent(context, SettingsActivity::class.java)
        ActivityScenario.launch<SettingsActivity>(settings).use { scenario ->
            looks().chunked(LOOKS_AT_ONCE).forEach { some ->
                scenario.onActivity { activity ->
                    some.forEach { look ->
                        contents().forEach { parts ->
                            val menu = menu(activity, look, parts)
                            val width = activity.resources.displayMetrics.widthPixels
                            val offered = menu.widthIn(width)
                            tried++
                            if (menu.widthIn(width * 3) != offered || offered >= width) stretched += "$look $parts"
                        }
                    }
                }
            }
        }
        assertEquals("${stretched.size} of $tried stretch: ${stretched.take(5)}", 0, stretched.size)
        assertEquals(looks().size * contents().size, tried)
    }

    private fun looks(): List<Look> {
        val either = listOf(false, true)
        return PopupMenuStyle.entries.flatMap { style ->
            either.flatMap { card -> either.flatMap { tiles -> either.flatMap { icons ->
                MenuZone.entries.flatMap { zone -> either.map { Look(style, card, tiles, icons, zone, it) } }
            } } }
        }
    }

    // Every set of parts but the empty one.
    private fun contents(): List<Set<Part>> = (1 until (1 shl Part.entries.size)).map { bits ->
        Part.entries.filter { bits and (1 shl it.ordinal) != 0 }.toSet()
    }

    private fun menu(activity: SettingsActivity, look: Look, parts: Set<Part>): View {
        val surface = Styles.resolve(activity, LauncherPrefs()).of(SurfaceId.POPUP)
        val menu = NebulaPopupMenu(activity, surface, 0f, look.card, look.style, look.tiles)
        menu.actionIcons = look.icons
        menu.zone = look.zone
        menu.zoneDivider = look.divider
        val icon = ColorDrawable(Color.RED)
        if (Part.NOTIFICATIONS in parts) repeat(2) { menu.addNotification("Ann", "Hi") {} }
        if (Part.SHORTCUTS in parts) repeat(2) { menu.addShortcut("New tab", icon) {} }
        if (Part.MORE_SHORTCUTS in parts) {
            menu.foldShortcuts("More", List(2) { NebulaPopupMenu.Shortcut("Start", { icon }, null) {} })
        }
        if (Part.HELD_ROW in parts) menu.addRow("Move to Home", R.drawable.ic_menu_add, MenuPlace.CONTEXT) {}
        if (Part.ADD_TO in parts) {
            menu.addFold("Add to", R.drawable.ic_menu_add) {
                add("Home", R.drawable.ic_menu_add) {}
                add("Dock", R.drawable.ic_menu_add) {}
            }
        }
        if (Part.ACTIONS in parts) {
            menu.addRow("Edit", R.drawable.ic_menu_edit) {}
            menu.addRow("Remove", R.drawable.ic_menu_edit, MenuPlace.REMOVE) {}
        }
        return menu.previewView()
    }

    private fun View.widthIn(room: Int): Int {
        val height = View.MeasureSpec.makeMeasureSpec(resources.displayMetrics.heightPixels, View.MeasureSpec.AT_MOST)
        measure(View.MeasureSpec.makeMeasureSpec(room, View.MeasureSpec.AT_MOST), height)
        return measuredWidth
    }

    private companion object {
        const val LOOKS_AT_ONCE = 4
    }
}
