package com.supernova.launcher.ui.settings

import android.content.Context
import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderLooks
import com.supernova.launcher.ui.LauncherViewModel
import java.util.IdentityHashMap

// Nebula (F2): the rows of one folder's Folders page. Each reads the
// folder's own value, or the Folders page's with "As in Folder settings";
// a change is the folder's at once, with Undo; a long press puts the row
// back to following the page.
internal class FolderStyleRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val target: FolderTarget,
    private val resets: SettingsResets,
    private val pickChoice: (Choice) -> Unit
) {
    // One setting of a folder's own: what it has (null follows), and the
    // look with another value (null to follow again).
    // gate: what runs a pick (chosen, what was in force, the write), for one
    // that asks first (C3: Custom picks its file).
    class Own<T>(val get: (FolderLook) -> T?, val put: (FolderLook, T?) -> FolderLook) {
        var gate: (T?, T?, () -> Unit) -> Unit = { _, _, write -> write() }
            private set

        fun gated(gate: (T?, T?, () -> Unit) -> Unit): Own<T> = apply { this.gate = gate }
    }

    private val follow: String = context.getString(R.string.folder_look_follow)

    // Each row's own setting, for its long press.
    private val owns = IdentityHashMap<SettingItem, Own<*>>()

    fun look(): FolderLook = target.look(viewModel)

    fun write(look: FolderLook) {
        val before = look()
        if (look == before) return
        target.write(viewModel, look)
        resets.offerUndoOf(context.getString(R.string.folder_style_changed)) { target.write(viewModel, before) }
    }

    fun owns(row: SettingItem): Boolean = row in owns

    // A row's long press: back to the Folders page's value.
    fun offerRow(row: SettingItem, view: View) {
        val own = owns[row] ?: return
        resets.offerOne(view, context.getString(R.string.folder_style_reset_row)) {
            write(own.put(look(), null))
        }
    }

    // A bar: the folder's value, or the page's while it follows.
    fun slider(title: Int, range: IntProgression, own: Own<Int>, page: (LauncherPrefs) -> Int, show: (Int) -> String) =
        owned(
            SettingItem.Slider(
                title, min = range.first, max = range.last, step = range.step,
                get = { own.get(look()) ?: page(it) },
                set = { write(own.put(look(), it)) },
                display = {
                    val follows = own.get(look()) == null && it == page(viewModel.state.value.prefs)
                    if (follows) follow else show(it)
                },
                preview = { p, v -> FolderLooks.prefs(p, own.put(look(), v)) }
            ),
            own
        )

    fun toggle(title: Int, own: Own<Boolean>, page: (LauncherPrefs) -> Boolean) = owned(
        SettingItem.Toggle(
            title,
            get = { own.get(look()) ?: page(it) },
            set = { write(own.put(look(), it)) },
            subtitleText = { follow.takeIf { own.get(look()) == null } }
        ),
        own
    )

    // A choice of values, "As in Folder settings" first; the row says the
    // folder's, or the page's after "As in Folder settings ·".
    fun <T> choice(title: Int, values: List<T>, label: (T) -> String, own: Own<T>, page: (LauncherPrefs) -> String) =
        owned(
            SettingItem.Row(
                title,
                subtitle = { prefs ->
                    own.get(look())?.let(label) ?: context.getString(R.string.folder_style_follow_value, page(prefs))
                },
                onClick = {
                    val current = own.get(look())
                    pickChoice(
                        Choice(
                            title, listOf(follow) + values.map(label),
                            if (current == null) 0 else values.indexOf(current) + 1,
                            onPick = {
                                val chosen = if (it == 0) null else values[it - 1]
                                own.gate(chosen, current) { write(own.put(look(), chosen)) }
                            }
                        )
                    )
                }
            ),
            own
        )

    // The row, set apart as one a long press puts back to following.
    fun <T> owned(row: SettingItem, own: Own<T>): SettingItem {
        owns[row] = own
        return row.resettable(RowReset(differs = { _, _ -> own.get(look()) != null }, default = { now, _ -> now }) {})
    }
}
