package com.jwlei.nebula.ui

import android.annotation.SuppressLint
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.AppCatalog
import com.jwlei.nebula.data.IconThread
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.boundGestures
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.ItemIconBinding

class FolderMemberAdapter(
    private val appCatalog: AppCatalog,
    private val showLabels: Boolean,
    private val labelPrefs: LauncherPrefs? = null,
    // folderIconScale (or iconScale when folderMatchDesktop), resolved by the
    // caller like the drawer's scale. FolderPopup widens its cells with it.
    val iconScale: Float = 1f,
    private val onClick: (LauncherItem) -> Unit,
    // Nebula: null where a tile has no hold (a Folder widget only shown, on
    // its page in Settings).
    private val onLongPress: ((View, LauncherItem) -> Unit)?
) : RecyclerView.Adapter<FolderMemberAdapter.MemberViewHolder>() {

    private val items = mutableListOf<LauncherItem>()

    // The host's notification badge, as on the home screen and in the
    // drawer; set before the first bind.
    var decorateIcon: (Drawable?, LauncherItem) -> Drawable? = { icon, _ -> icon }

    // A member shortcut's own stored picture, as the home screen draws it;
    // one with none falls back to its app's icon. Set before the first bind.
    // Nebula: null while it is drawn on the icon thread, when onLate runs;
    // with no onLate it is drawn at once.
    var shortcutIcon: (LauncherItem, onLate: (() -> Unit)?) -> ItemIcons.ShortcutLook? =
        { _, _ -> ItemIcons.ShortcutLook(null) }

    // Tile width in px, set by FolderPopup from the grid width and column
    // count. A fixed width (not match_parent) keeps horizontal paging at
    // `columns` tiles per page; 0 falls back to match_parent.
    var cellWidthPx: Int = 0

    // Nebula: the side of its icon a label is on; set before the first bind.
    var labelAt: FolderLabelAt = FolderLabelAt.BELOW

    val tile: FolderTile get() = FolderTile(iconScale, labelAt)

    // Nebula's folder padding, per side of each tile (FolderPopup.cellPadPx),
    // horizontal to vertical, on top of a member tile's own padding.
    var cellPaddingPx: Pair<Int, Int> = 0 to 0

    // Nebula: a cell with a height of its own (a Folder widget's grid): the
    // tile fills it, with topPx over its icon, so icons stay level and what
    // the tile holds is in the middle; the icon no larger than maxIconPx.
    // Null: as high as what it holds, as in an open folder.
    data class Cell(val heightPx: Int, val topPx: Int, val maxIconPx: Int)

    var cell: Cell? = null

    // Nebula: the least a tile is high, for rows of one height in an open
    // folder that shows so many rows (FolderPopup); 0 for none.
    var minHeightPx: Int = 0

    // Nebula: the labels' colour in place of the folder surface's (a Folder
    // widget's look).
    var labelColor: Int? = null

    // Nebula: how high this member's tile is in a cell this wide, and its icon.
    data class Measured(val heightPx: Int, val iconPx: Int)

    fun measure(item: LauncherItem, widthPx: Int, parent: ViewGroup): Measured {
        val kept = cellWidthPx to cell
        cellWidthPx = widthPx
        cell = null
        val tile = onCreateViewHolder(parent, 0).also { it.bind(item) }
        cellWidthPx = kept.first
        cell = kept.second
        tile.itemView.measure(
            View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        return Measured(tile.itemView.measuredHeight.coerceAtLeast(1), tile.iconPx)
    }

    // A home or dock folder's member swipes (#224): the host attaches its
    // icon-swipe listener to each tile it binds. Unset elsewhere (drawer
    // folders, the private space), where tiles have no swipes.
    var attachSwipe: ((View, LauncherItem) -> Unit)? = null

    // A member's menu rows a screen reader also gets as actions on its tile
    // (IconActions), given the tile they act from.
    var actions: (View, LauncherItem) -> List<IconAction> = { _, _ -> emptyList() }

    // Where a tile's views come from: FolderPopup has some ready.
    var newTile: (ViewGroup) -> ItemIconBinding = { parent ->
        ItemIconBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    }

    // A folder inside was touched or let go of (IconTileLayout.onTouched).
    var onFolderTouched: ((LauncherItem, Boolean) -> Unit)? = null

    // Rebinds the members in place (a badge moved), keeping the list. Nebula:
    // those that show it.
    fun refreshIcons(shows: (LauncherItem) -> Boolean = { true }) =
        items.forEachIndexed { index, item -> if (shows(item)) notifyItemChanged(index) }

    fun submit(list: List<LauncherItem>) {
        items.clear()
        items.addAll(list)
        notifyDataSetChanged()
    }

    // The member being moved inside the folder (FolderReorderDrag): its tile
    // is the empty place the picture will settle into, whichever view
    // happens to hold it.
    var hiddenItemId: String? = null

    val members: List<LauncherItem> get() = items.toList()

    fun positionOf(itemId: String): Int = items.indexOfFirst { it.id == itemId }

    // One member to a new place; the others shift toward the gap, animated.
    fun move(from: Int, to: Int) {
        val reordered = FolderReorderMath.moved(items, from, to)
        if (reordered === items) return
        items.clear()
        items.addAll(reordered)
        notifyItemMoved(from, to)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MemberViewHolder {
        val binding = newTile(parent)
        PressScale.attachIcon(binding.icon)
        // Fill the grid cell so the tile centres in it; the shared item_icon
        // layout wraps its content for the workspace and dock.
        binding.root.layoutParams = binding.root.layoutParams.apply {
            width = if (cellWidthPx > 0) cellWidthPx else ViewGroup.LayoutParams.MATCH_PARENT
            cell?.let { height = it.heightPx }
        }
        // Set outright: tiles come from a pool.
        binding.root.minimumHeight = minHeightPx
        // Set outright, not added: tiles come from a pool and may still hold
        // another folder's padding.
        val base = parent.resources.getDimensionPixelSize(R.dimen.space_xs)
        val h = FolderPopup.tilePadPx(base, cellPaddingPx.first)
        val v = FolderPopup.tilePadPx(base, cellPaddingPx.second)
        binding.root.setPadding(h, v + (cell?.topPx ?: 0), h, v)
        return MemberViewHolder(binding)
    }

    override fun getItemCount(): Int = items.size

    override fun onBindViewHolder(holder: MemberViewHolder, position: Int) {
        holder.bind(items[position])
    }

    inner class MemberViewHolder(private val binding: ItemIconBinding) : RecyclerView.ViewHolder(binding.root) {
        // The box item_icon declares, before a bind has sized it.
        private val baseIconPx = binding.icon.layoutParams.width

        // Nebula: the box a bind gave it.
        val iconPx: Int get() = binding.icon.layoutParams.width

        // Only clears a recycled tile's touch listener; the swipe listener
        // attachSwipe sets leaves clicks to the click listener.
        @SuppressLint("ClickableViewAccessibility")
        fun bind(item: LauncherItem) {
            binding.root.alpha = if (item.id == hiddenItemId) 0f else 1f
            bindName(item)
            labelPrefs?.let { LabelStyler.apply(binding.label, it, onWallpaper = false, context = LabelContext.FOLDER) }
            labelColor?.let(binding.label::setTextColor)
            // The grid stretches every tile in a row to the tallest one, and
            // item_icon centres its content: a one-line label's icon sat lower
            // than a two-line neighbour's (#346). Icons are level, and labels
            // hang below them as in the dock, or on the side labelAt says.
            labelAt.dress(binding.root)
            binding.label.visibility =
                if (showLabels && item.ownEdit?.hideLabel != true) View.VISIBLE else View.GONE
            binding.icon.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            val box = iconBox()
            binding.icon.updateLayoutParams { width = box; height = box }
            // Nebula: a tile that showed another member doesn't keep its icon
            // while this one's is on its way.
            val before = binding.icon.getTag(R.id.tag_icon_app) as? LauncherItem
            if (before?.id != item.id) binding.icon.setImageDrawable(null)
            binding.icon.setTag(R.id.tag_icon_app, item)
            bindIcon(item)
            binding.icon.foreground = swipeMark(item)
            binding.root.onTouched = if (opensOnTap(item)) {
                { down -> onFolderTouched?.invoke(item, down) }
            } else {
                null
            }
            binding.root.setOnClickListener { onClick(item) }
            onLongPress?.let { hold ->
                binding.root.setOnLongClickListener {
                    hold(it, item)
                    true
                }
            }
            // A recycled tile drops the last member's swipe first.
            binding.root.setOnTouchListener(null)
            attachSwipe?.invoke(binding.root, item)
            IconActions.attach(binding.root) { actions(binding.root, item) }
        }

        // Nebula: from the cache: a folder opened soon after a cold start, or
        // a change of icons, drew every missing one on the tap. One that isn't
        // there yet is drawn on the icon thread, as in the drawer's list
        // (AppDrawerAdapter.bindIcon). A shortcut or a folder inside is asked
        // for again once some of it is in, and drawn at once after a few
        // rounds, so one the cache can't hold doesn't ask for ever.
        private fun bindIcon(item: LauncherItem, rounds: Int = LATE_ROUNDS) {
            val onLate = { if (shows(item)) bindIcon(item, rounds - 1) }.takeIf { rounds > 0 }
            val look = shortcutIcon(item, onLate) ?: return
            val app = item.toLaunchableApp().takeIf { look.icon == null }
            val icon = look.icon ?: app?.let { appCatalog.cachedIcon(it, item.appEdit) }
            if (icon != null || app == null) return showIcon(item, icon)
            IconThread.render({ appCatalog.iconFor(app, item.appEdit) }) { drawn ->
                if (shows(item)) showIcon(item, appCatalog.cachedIcon(app, item.appEdit) ?: drawn)
            }
        }

        // Asked of the view, not of this holder: tiles go back to a pool as
        // a folder closes, and on to another folder's card.
        private fun shows(item: LauncherItem): Boolean = binding.icon.getTag(R.id.tag_icon_app) === item

        private fun showIcon(item: LauncherItem, icon: Drawable?) {
            binding.icon.setImageDrawable(
                icon?.let { decorateIcon(it, item) } ?: binding.root.context.getDrawable(R.drawable.ic_folder)
            )
            // The shown badge's count, said with the name bindName set.
            binding.root.redescribeIcon(binding.icon.drawable)
        }

        // Sized, not scaled, as on the desktop: scaleX/scaleY drew a big
        // icon out past its box, where the tile's padding cut it square
        // and the label, drawn after it, covered its bottom. The tile now
        // measures what it draws, so the label sits below the icon. The
        // box stays inside the tile, so more columns than the icons fit
        // shrink them instead of clipping them.
        private fun iconBox(): Int {
            var box = (baseIconPx * iconScale).toInt()
            val room = cellWidthPx - binding.root.paddingLeft - binding.root.paddingRight
            if (cellWidthPx > 0 && room > 0) box = box.coerceAtMost(room)
            cell?.let { box = box.coerceAtMost(it.maxIconPx) }
            return box
        }

        // The label, and what a screen reader says even when it is hidden or
        // blank: a folder inside says "folder" too (#602). An app's own name
        // is from its Edit here, as on the home screen (overrideFor); a
        // drawer folder's apps carry the drawer's (#493).
        private fun bindName(item: LauncherItem) {
            val name = item.givenName
            binding.label.text = if (item.hideLabel) "" else name
            binding.root.describeIcon(name, item.itemType == ItemType.FOLDER, icon = null)
        }

        // A folder opens on a tap, unless it is swipe-to-open: its tap opens
        // its first app, as on home.
        private fun opensOnTap(item: LauncherItem) = item.itemType == ItemType.FOLDER && !item.swipeToOpen

        // The same mark a home icon with a swipe shows, in the folder's
        // label color.
        private fun swipeMark(item: LauncherItem): Drawable? {
            val swipes = item.boundGestures.isNotEmpty()
            if (!swipes || attachSwipe == null || labelPrefs?.icons?.iconSwipeIndicator == false) return null
            return SwipeIndicatorDrawable(binding.root.resources.displayMetrics.density, binding.label.currentTextColor)
        }
    }

    private companion object {
        // How often a member's picture is asked for again as it comes in.
        const val LATE_ROUNDS = 3
    }
}
