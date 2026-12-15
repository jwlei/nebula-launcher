package com.supernova.launcher.ui

import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.data.FolderDirection
import com.supernova.launcher.data.FolderGrow
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.FolderOpen
import com.supernova.launcher.data.GridLimits
import com.supernova.launcher.databinding.SheetAppEditBinding
import com.supernova.launcher.ui.settings.StylePickerSheet
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: a folder's Edit sheet rows for how that one folder opens
// (FolderLook): as a card, full screen or static; which way it grows (a
// static one's edge, a card's side of its icon); its columns and the rows it
// shows; and its panel: the Folder settings', or its own colors. Centred cards are Folder settings', not a
// folder's. Each starts as
// "As in Folder settings". The choice lands with Save; look is what it
// would write. Background is one row: the Folder settings' panel, a panel
// in colors, opacity and blur of its own (a color sheet of its own,
// FolderOwnStyle), or none.
internal class FolderLookRows(
    private val binding: SheetAppEditBinding,
    private val viewModel: LauncherViewModel,
    // The folder's name, for its color sheet's title.
    private val name: CharSequence,
    var look: FolderLook,
    private val onChanged: () -> Unit
) {
    private val context = binding.root.context
    private val prefs = viewModel.state.value.prefs
    private val original = look

    // Whether Save has a change of look to write.
    val changed: Boolean get() = look != original

    // Opens as a card, its own way or the setting's.
    private val asCard: Boolean
        get() = look.open == FolderOpen.WINDOW || look.open == FolderOpen.SAME_ROW ||
            (look.open == null && prefs.folderMode == FolderMode.WINDOW)

    fun bind() {
        listOf(
            binding.folderOpenRow, binding.folderColumnsRow, binding.folderRowsRow, binding.folderBackgroundRow
        ).forEach { it.visibility = View.VISIBLE }
        binding.folderOpenRow.setOnClickListener { pickOpen() }
        binding.folderGrowRow.setOnClickListener { pickGrow() }
        binding.folderColumnsRow.setOnClickListener {
            val max = GridLimits.FOLDER_COLUMNS_BIG
            pickCount(binding.folderColumnsRow, look.columns, max, R.string.folder_look_follow) {
                look = look.copy(columns = it)
            }
        }
        binding.folderRowsRow.setOnClickListener {
            pickCount(binding.folderRowsRow, look.rows, MAX_ROWS, R.string.folder_rows_fit) {
                look = look.copy(rows = it)
            }
        }
        binding.folderBackgroundRow.setOnClickListener { pickBackground() }
        render()
    }

    // The open choice's name, for the preview's chips.
    fun openLabel(): String = context.getString(look.open?.labelRes() ?: R.string.folder_look_follow)

    private fun render() {
        binding.folderOpenValue.text = openLabel()
        val static = look.open == FolderOpen.STATIC
        binding.folderGrowRow.visibility = if (static || asCard) View.VISIBLE else View.GONE
        binding.folderGrowTitle.setText(if (static) R.string.folder_look_grow else R.string.folder_look_grow_card)
        binding.folderGrowValue.setText(if (static) look.grow.labelRes() else look.direction.labelRes())
        binding.folderColumnsValue.text = look.columns?.toString() ?: context.getString(R.string.folder_look_follow)
        binding.folderRowsValue.text = look.rows?.toString() ?: context.getString(R.string.folder_rows_fit)
        binding.folderBackgroundValue.text = when (look.backgroundChoice()) {
            Background.FOLLOW -> context.getString(R.string.folder_look_follow)
            Background.OWN -> context.getString(R.string.folder_look_own_colors)
        }
    }

    // The Folder settings' panel, or one of its own colors (opened on the
    // color sheet, see-through at no opacity) shown once saved.
    private fun pickBackground() {
        val options = Background.entries
        val labels = listOf(R.string.folder_look_follow, R.string.folder_look_own_colors).map(context::getString)
        choose(binding.folderBackgroundRow, labels, options.indexOf(look.backgroundChoice())) {
            when (options[it]) {
                Background.FOLLOW -> look = look.copy(style = null)
                Background.OWN -> editOwnColors()
            }
        }
    }

    private fun editOwnColors() = StylePickerSheet.show(
        context, viewModel, SurfaceId.FOLDER,
        edited = StylePickerSheet.OwnStyle(name, look.style) { style ->
            look = look.copy(style = style)
            render()
            onChanged()
        }
    )

    private fun pickOpen() {
        val options = listOf(null, FolderOpen.WINDOW, FolderOpen.FULL_SCREEN, FolderOpen.STATIC)
        val labels = options.map { context.getString(it?.labelRes() ?: R.string.folder_look_follow) }
        choose(binding.folderOpenRow, labels, options.indexOf(look.open)) { look = look.copy(open = options[it]) }
    }

    // A static folder's edge, or a card's side of its icon.
    private fun pickGrow() {
        if (look.open == FolderOpen.STATIC) {
            val options = FolderGrow.entries
            val labels = options.map { context.getString(it.labelRes()) }
            choose(binding.folderGrowRow, labels, options.indexOf(look.grow)) { look = look.copy(grow = options[it]) }
            return
        }
        val options = listOf(null, FolderDirection.UP, FolderDirection.DOWN)
        choose(
            binding.folderGrowRow, options.map { context.getString(it.labelRes()) }, options.indexOf(look.direction)
        ) { look = look.copy(direction = options[it]) }
    }

    // None of its own (the first choice), or 1 to max.
    private fun pickCount(row: View, current: Int?, max: Int, noneLabel: Int, set: (Int?) -> Unit) {
        val options = listOf(null) + (1..max).toList()
        val labels = options.map { it?.toString() ?: context.getString(noneLabel) }
        choose(row, labels, options.indexOf(current)) { set(options[it]) }
    }

    private fun choose(row: View, labels: List<CharSequence>, selected: Int, pick: (Int) -> Unit) {
        val location = IntArray(2).also(row::getLocationInWindow)
        ChoiceMenu.show(
            anchor = row,
            touchX = (location[0] + row.width).toFloat(),
            surface = PickerLook.of(context, prefs).menu,
            labels = labels,
            selected = selected,
            speed = Animations.factor(prefs),
            alignToAnchorEnd = true
        ) {
            pick(it)
            render()
            onChanged()
        }
    }

    private companion object {
        // The most rows a folder can be set to show.
        const val MAX_ROWS = 8
    }
}

// A stored SAME_ROW (no longer a folder's own) reads as the card it is.
private fun FolderOpen.labelRes(): Int = when (this) {
    FolderOpen.WINDOW, FolderOpen.SAME_ROW -> R.string.folder_open_window
    FolderOpen.FULL_SCREEN -> R.string.folder_open_full_screen
    FolderOpen.STATIC -> R.string.folder_open_static
}

private fun FolderGrow.labelRes(): Int = when (this) {
    FolderGrow.TOP -> R.string.folder_grow_top
    FolderGrow.CENTER -> R.string.folder_grow_center
    FolderGrow.BOTTOM -> R.string.folder_grow_bottom
}

private fun FolderDirection?.labelRes(): Int = when (this) {
    null -> R.string.folder_direction_auto
    FolderDirection.UP -> R.string.folder_direction_up
    FolderDirection.DOWN -> R.string.folder_direction_down
}

// The two Background choices: the Folder settings' panel or its own colors.
private enum class Background { FOLLOW, OWN }

private fun FolderLook.backgroundChoice(): Background = if (style != null) Background.OWN else Background.FOLLOW
