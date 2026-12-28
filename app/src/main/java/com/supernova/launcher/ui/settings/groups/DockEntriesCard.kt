package com.supernova.launcher.ui.settings.groups

import com.supernova.launcher.data.fits
import com.supernova.launcher.data.withMoved
import com.supernova.launcher.data.withShortcut
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.ColorRes
import androidx.appcompat.content.res.AppCompatResources
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.ui.ActionPick
import com.supernova.launcher.ui.ActionPickerSheet
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.MoveActions
import com.supernova.launcher.ui.PressScale
import com.supernova.launcher.ui.boundedRipple
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.editDrawerDock
import kotlin.math.roundToInt

// Nebula: a drawer dock's entries, on a tab's own page (GroupEditPage) and in
// the Drawer dock page's sheet (DockEntriesSheet): each dragged by its handle
// or taken off, an empty cell ("x x o x") as a row of its own, and a row to
// add an app or one of its shortcuts. A widget is added from the drawer, where
// its host lives. Each change is written at once; the next bind draws it.
internal class DockEntriesCard(
    private val card: LinearLayout,
    private val viewModel: LauncherViewModel,
    private val inks: DockCardInks = DockCardInks.PAGE
) {
    private val context get() = card.context
    private val views get() = DockCardViews(context, inks)

    // One of the app's own signs (the plus, a folder), which are drawn white:
    // in the ink of the handles and buttons beside it.
    private fun sign(id: Int) = AppCompatResources.getDrawable(context, id)?.mutate()
        ?.apply { setTint(context.getColor(inks.muted)) }

    // tab: whose dock (DrawerDock.scopeOf), null for All's; hints: what is
    // said over its entries.
    fun bind(tab: String?, hints: List<Int>) {
        val keys = DrawerExtras.of(viewModel.state.value.prefs).dock.entriesFor(tab)
        card.removeAllViews()
        hints.forEach { card.addView(views.hint(it)) }
        val rows = keys.map { key -> entryRow(tab, key) }
        rows.forEach(card::addView)
        rows.forEachIndexed { index, row ->
            val handle = row.getChildAt(0)
            RowDrag(row, rows, index, context.getColor(inks.plate)) { to -> move(tab, keys[index], to) }.attach(handle)
            // The same moves for a screen reader, which cannot drag.
            MoveActions.set(handle) { delta ->
                val to = index + delta
                (to in keys.indices).also { moves -> if (moves) move(tab, keys[index], to) }
            }
        }
        card.addView(addRow(tab))
    }

    // An empty cell has nothing to take off: no X on its row.
    private fun entryRow(tab: String?, key: String): LinearLayout {
        val (label, icon) = describe(key)
        val views = views
        return views.row(label, icon).apply {
            addView(views.handle(), 0)
            if (!DrawerDock.isGap(key)) {
                addView(views.button(R.drawable.ic_menu_remove_item, R.string.drawer_dock_remove, true) {
                    remove(tab, key)
                })
            }
        }
    }

    private fun addRow(tab: String?): View {
        val title = context.getString(R.string.drawer_dock_add_app)
        return views.row(title, sign(R.drawable.ic_menu_add)).apply {
            setOnClickListener { ActionPickerSheet.showApps(context, viewModel, title) { add(tab, it) } }
            background = context.boundedRipple()
        }
    }

    private fun describe(key: String): Pair<String, Drawable?> {
        val catalog = viewModel.appCatalog()
        val app = DrawerDock.appOf(key)?.let { appKey ->
            viewModel.appsForPicking().firstOrNull { viewModel.hiddenKey(it) == appKey }
        }
        val folder = DrawerDock.folderOf(key)?.let { id -> viewModel.drawerFolderGroups().firstOrNull { it.id == id } }
        val shortcut = DrawerExtras.of(viewModel.state.value.prefs).dock.names[key]
        return when {
            DrawerDock.isGap(key) -> context.getString(R.string.drawer_dock_empty_cell) to null
            app != null -> app.label to (catalog.cachedIcon(app) ?: catalog.iconFor(app))
            folder != null -> folder.shownLabel to sign(R.drawable.ic_menu_new_folder)
            shortcut != null -> shortcut to sign(R.drawable.ic_menu_add)
            DrawerDock.widgetOf(key) != null ->
                context.getString(R.string.widget) to sign(R.drawable.ic_menu_widgets)
            else -> unshown(key)
        }
    }

    // One the drawer shows nothing for now, so its name isn't told here
    // either: a private app, or one that is paused or not back yet; a smart
    // folder whose apps are all gone.
    private fun unshown(key: String): Pair<String, Drawable?> =
        if (DrawerDock.folderOf(key) != null) {
            context.getString(R.string.drawer_dock_folder_unshown) to sign(R.drawable.ic_menu_new_folder)
        } else {
            context.getString(R.string.drawer_dock_app_unshown) to sign(R.drawable.ic_menu_hide)
        }

    private fun move(tab: String?, key: String, to: Int) = viewModel.editDrawerDock { withMoved(tab, key, to) }

    private fun remove(tab: String?, key: String) = viewModel.editDrawerDock { withRemoved(tab, key) }

    private fun add(tab: String?, pick: ActionPick) {
        val dock = DrawerExtras.of(viewModel.state.value.prefs).dock
        // The drawer's own count when set; an automatic one is left to the
        // drawer, which shows what fits.
        val columns = viewModel.state.value.prefs.drawerColumns.takeIf { it > 0 } ?: Int.MAX_VALUE
        if (!dock.fits(tab, columns, 1)) {
            Toast.makeText(context, R.string.drawer_dock_full, Toast.LENGTH_SHORT).show()
            return
        }
        when (pick) {
            is ActionPick.App -> viewModel.editDrawerDock {
                withAdded(tab, DrawerDock.appKey(pick.app.userSerial, pick.app.packageName, pick.app.className))
            }
            is ActionPick.Shortcut -> viewModel.editDrawerDock {
                withShortcut(
                    tab, DrawerDock.shortcutKey(pick.app.userSerial, pick.app.packageName, pick.shortcutId), pick.label
                )
            }
            else -> Unit
        }
    }
}

// The colours its rows are drawn in: a settings page's, or a sheet's
// (SettingsContext). plate: under a row while it is dragged.
internal enum class DockCardInks(@ColorRes val text: Int, @ColorRes val muted: Int, @ColorRes val plate: Int) {
    PAGE(R.color.settingsText, R.color.settingsTextSecondary, R.color.settingsCard),
    SHEET(R.color.textPrimary, R.color.textSecondary, R.color.raised)
}

// Its rows' views: an icon and label with buttons at the end. The order of
// edit mode's buttons is set on the same rows (EditOrderSheet).
internal class DockCardViews(private val context: android.content.Context, private val inks: DockCardInks) {
    fun row(label: String, icon: Drawable?) = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = context.dp(ROW_DP)
        setPaddingRelative(context.dp(SIDE_DP), 0, context.dp(END_DP), 0)
        addView(
            ImageView(context).apply { setImageDrawable(icon) },
            LinearLayout.LayoutParams(context.dp(ICON_DP), context.dp(ICON_DP)).apply {
                marginEnd = context.dp(SIDE_DP)
            }
        )
        addView(
            TextView(context).apply {
                text = label
                maxLines = 1
                setTextColor(context.getColor(inks.text))
                textSize = BODY_SP
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
    }

    fun button(icon: Int, label: Int, enabled: Boolean, onClick: () -> Unit) = ImageButton(context).apply {
        setImageResource(icon)
        imageTintList = ColorStateList.valueOf(context.getColor(inks.muted))
        background = PressScale.borderlessRipple(context)
        contentDescription = context.getString(label)
        isEnabled = enabled
        alpha = if (enabled) 1f else DISABLED_ALPHA
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(context.dp(ROW_DP), context.dp(ROW_DP))
    }

    fun handle() = ImageView(context).apply {
        setImageResource(R.drawable.ic_drag_handle)
        imageTintList = ColorStateList.valueOf(context.getColor(inks.muted))
        contentDescription = context.getString(R.string.drawer_dock_drag)
        scaleType = ImageView.ScaleType.CENTER
        layoutParams = LinearLayout.LayoutParams(context.dp(ROW_DP), context.dp(ROW_DP)).apply {
            marginStart = -context.dp(SIDE_DP)
        }
    }

    fun hint(text: Int) = TextView(context).apply {
        setText(text)
        setTextColor(context.getColor(inks.muted))
        textSize = HINT_SP
        setPaddingRelative(context.dp(SIDE_DP), context.dp(SIDE_DP / 2), context.dp(SIDE_DP), context.dp(SIDE_DP / 2))
    }

    private companion object {
        const val ROW_DP = 48
        const val ICON_DP = 28
        const val SIDE_DP = 16
        const val END_DP = 4
        const val BODY_SP = 16f
        const val HINT_SP = 13f
        const val DISABLED_ALPHA = 0.3f
    }
}

// A row of the dock card dragged by its handle: the rows it passes step
// aside, and where it is let go is its place (onMoved, with the new index).
internal class RowDrag(
    private val row: View,
    private val rows: List<View>,
    private val index: Int,
    private val plate: Int,
    private val onMoved: (Int) -> Unit
) {
    private var startY = 0f

    @android.annotation.SuppressLint("ClickableViewAccessibility")
    fun attach(handle: View) = handle.setOnTouchListener { _, event ->
        when (event.actionMasked) {
            android.view.MotionEvent.ACTION_DOWN -> {
                // The page doesn't scroll under the drag.
                row.parent?.requestDisallowInterceptTouchEvent(true)
                startY = event.rawY
                row.elevation = row.context.dp(LIFT_DP).toFloat()
                // Lifted over the rows it passes, on the card's colour.
                row.setBackgroundColor(plate)
            }
            android.view.MotionEvent.ACTION_MOVE -> follow(event.rawY - startY)
            android.view.MotionEvent.ACTION_UP -> settle(event.rawY - startY, commit = true)
            android.view.MotionEvent.ACTION_CANCEL -> settle(0f, commit = false)
        }
        true
    }

    private fun target(dy: Float): Int =
        (index + (dy / row.height.coerceAtLeast(1)).roundToInt()).coerceIn(0, rows.lastIndex)

    private fun follow(dy: Float) {
        row.translationY = dy
        val to = target(dy)
        rows.forEachIndexed { at, other ->
            if (other === row) return@forEachIndexed
            other.translationY = when {
                at in (index + 1)..to -> -row.height.toFloat()
                at in to until index -> row.height.toFloat()
                else -> 0f
            }
        }
    }

    private fun settle(dy: Float, commit: Boolean) {
        val to = target(dy)
        rows.forEach { it.translationY = 0f }
        row.elevation = 0f
        row.background = null
        if (commit && to != index) onMoved(to)
    }

    private companion object {
        const val LIFT_DP = 6
    }
}
