package com.supernova.launcher.ui.settings

import android.content.Context
import android.graphics.drawable.Drawable
import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderLooks
import com.supernova.launcher.ui.LauncherViewModel

// Nebula (F2): the rows of one folder's Folders page. Each reads the
// folder's own value, or the Folders page's with "As in Folder settings";
// a change is the folder's at once, with Undo; Reset this folder puts the rows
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

        // A line under its bar, null for none (Slider.note), from the look
        // stored, or while the bar is dragged from the one it would leave.
        var note: ((LauncherPrefs, FolderLook) -> CharSequence?)? = null
            private set

        fun noted(note: (LauncherPrefs, FolderLook) -> CharSequence?): Own<T> = apply { this.note = note }

        // What its bar says of the page's value while it follows; null for
        // "Same as Folders" alone.
        var followed: ((T) -> String)? = null
            private set

        fun saying(followed: (T) -> String): Own<T> = apply { this.followed = followed }

        // What draws the folder with a value it can be given, null (follows)
        // among them, asked for as its choice opens (Choice.picture).
        var painter: (() -> (T?) -> Drawable?)? = null
            private set

        fun pictured(painter: () -> (T?) -> Drawable?): Own<T> = apply { this.painter = painter }

        // The look once its bar is let go at value: one that follows and was
        // put back on the page's value still follows.
        fun released(look: FolderLook, value: T, page: T): FolderLook =
            if (get(look) == null && value == page) look else put(look, value)
    }

    private val follow: String = context.getString(R.string.folder_look_follow)

    fun look(): FolderLook = target.look(viewModel)

    fun write(look: FolderLook) {
        val before = look()
        if (look == before) return
        target.write(viewModel, look)
        resets.offerUndoOf(context.getString(R.string.folder_style_changed)) { target.write(viewModel, before) }
    }

    // A bar: the folder's value, or the page's while it follows. A range,
    // not a progression: the bar moves by 1, as the Folders page's do.
    fun slider(
        title: Int,
        range: IntRange,
        own: Own<Int>,
        page: (LauncherPrefs) -> Int,
        show: (Int) -> String
    ): SettingItem {
        val pageNow = { page(viewModel.state.value.prefs) }
        return owned(
            SettingItem.Slider(
                title, min = range.first, max = range.last,
                get = { own.get(look()) ?: page(it) },
                set = { write(own.released(look(), it, pageNow())) },
                display = {
                    val follows = own.get(look()) == null && it == pageNow()
                    if (follows) own.followed?.invoke(it) ?: follow else show(it)
                },
                preview = { p, v -> previewed(p, own.put(look(), v)) },
                note = own.note?.let { note -> { p: LauncherPrefs -> note(p, look()) } }
            ).apply {
                noteAt = own.note?.let { note -> { p, v -> note(p, own.put(look(), v)) } }
                following = { own.followed?.invoke(pageNow()) ?: follow }
            },
            own
        )
    }

    // A switch, saying whose value it has: the folder's own or the page's.
    // about: what it does, on a line over that, for one the Folders page
    // explains too; 0 for none.
    fun toggle(title: Int, own: Own<Boolean>, about: Int = 0, page: (LauncherPrefs) -> Boolean) = owned(
        SettingItem.Toggle(
            title,
            get = { own.get(look()) ?: page(it) },
            set = { write(own.put(look(), it)) },
            subtitleText = {
                val whose = if (own.get(look()) == null) follow else context.getString(R.string.folder_style_set)
                if (about == 0) whose else "${context.getString(about)}\n$whose"
            }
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
                        ).apply {
                            own.painter?.invoke()?.let { draw -> picture = { draw(values.getOrNull(it - 1)) } }
                        }
                    )
                }
            ),
            own
        )

    // The row, set apart as one Reset this folder puts back to following.
    fun <T> owned(row: SettingItem, own: Own<T>): SettingItem {
        return row.resettable(RowReset(differs = { _, _ -> own.get(look()) != null }, default = { now, _ -> now }) {})
    }

    companion object {
        // What a preview of the folder is drawn with: FolderLooks.prefs, and
        // its icon's own app size and background and its rows, as the page's.
        // Those are not in the first: they are kept in DrawerExtras, all of
        // which each bind of its icon would write and read (what draws one
        // takes the look, FolderAppSize.of and FolderPlate.shown).
        fun previewed(prefs: LauncherPrefs, own: FolderLook?): LauncherPrefs {
            val drawn = FolderLooks.prefs(prefs, own)
            if (own?.iconAppSize == null && own?.iconPlate == null && own?.rows == null) return drawn
            return DrawerExtras.with(drawn) {
                copy(
                    folderAppSize = own.iconAppSize ?: folderAppSize,
                    folderIconPlate = own.iconPlate ?: folderIconPlate,
                    folderPage = folderPage.copy(rows = own.rows ?: folderPage.rows)
                )
            }
        }

        // How that preview opens it: its rows from those prefs, where a drag
        // moves them, not from the look as stored.
        fun opening(previewed: LauncherPrefs, own: FolderLook?): FolderLook =
            FolderLooks.opening(previewed, own?.copy(rows = null))
    }
}
