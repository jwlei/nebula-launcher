package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.ui.settings.HowToRow.HowTo
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import kotlin.test.Test
import kotlin.test.assertEquals
import org.w3c.dom.Element

// What Settings says about the menus on the home screen names their rows as
// the menus do: a row given a new name would leave its how-to wrong.
class HowToRowTest {

    private val main = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }
    private val names = R.string::class.java.fields.associate { it.getInt(null) to it.name }

    private fun texts(folder: String): Map<String, String> =
        File(main, "res/$folder").listFiles { file -> file.extension == "xml" }.orEmpty().flatMap { file ->
            val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
                .getElementsByTagName("string")
            (0 until nodes.length).map { nodes.item(it) as Element }.map { it.getAttribute("name") to it.textContent }
        }.toMap()

    // Each text, and the menu rows, buttons and groups it names.
    private val named = mapOf(
        HowTo.APP.how to listOf(R.string.edit, R.string.icon_row, R.string.edit_name, R.string.hide_label),
        HowTo.ICON_SIZE.how to listOf(R.string.widget_resize, R.string.edit, R.string.tile_background),
        HowTo.ICON_GESTURES.how to listOf(R.string.edit, R.string.gesture_double_tap),
        HowTo.WIDGET.how to listOf(R.string.your_widgets, R.string.widget_style, R.string.widget_resize),
        HowTo.STACK.how to listOf(R.string.stack_add),
        HowTo.ADD_WIDGET.how to listOf(R.string.edit_widgets_shortcuts_short),
        HowTo.FOLDER.how to listOf(R.string.group_appearance, R.string.folder_style),
        HowTo.HOME_PAGE.how to listOf(R.string.edit_all_pages, R.string.previews_make_home),
        R.string.your_widgets_none to listOf(R.string.edit_widgets_shortcuts_short)
    )

    @Test
    fun everyHowToNamesItsRowsAsTheMenusDo() {
        val languages = File(main, "res").list().orEmpty().filter { it.startsWith("values-") }
        for (texts in listOf(texts("values")) + languages.map { texts("values") + texts(it) }) {
            fun text(id: Int) = texts.getValue(names.getValue(id))
            val wrong = named.flatMap { (how, rows) ->
                rows.map(::text).filter { it !in text(how) }.map { "$it: ${text(how)}" }
            }
            assertEquals(emptyList(), wrong)
        }
        assertEquals(HowTo.entries.map { it.how }.toSet(), named.keys - R.string.your_widgets_none)
    }
}
