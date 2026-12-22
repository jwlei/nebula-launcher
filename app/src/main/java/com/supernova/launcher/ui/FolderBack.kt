package com.supernova.launcher.ui

import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerGroup
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem

// Nebula: Back from a folder opened inside another goes to the outer one. A
// folder inside opens in the outer card's place, so the outer card is gone
// by then: the inner one is handed the folders it was opened through
// (OuterFolder), outermost first, and Back opens the last of them again as it is
// now. FolderWindow tells Back from everything else that closes a card.
// Pure, so it is tested (FolderBackTest).
object FolderBack {

    // The folder Back opens, and the ones outside it in turn.
    data class Step<F>(val folder: F, val place: FolderPlace?, val outer: List<OuterFolder>)

    // The nearest of the outer folders that is still there; null closes.
    // find: the folder as it is now, null once it is gone.
    fun <F : Any> step(outer: List<OuterFolder>, find: (String) -> F?): Step<F>? =
        outer.indices.reversed().firstNotNullOfOrNull { at ->
            find(outer[at].id)?.let { Step(it, outer[at].place, outer.take(at)) }
        }

    // What a card does once Back has closed it; null for a folder that was
    // not opened inside another.
    fun <F : Any> action(
        outer: List<OuterFolder>,
        find: (String) -> F?,
        open: (Step<F>) -> Unit
    ): (() -> Unit)? = if (outer.isEmpty()) {
        null
    } else {
        { step(outer, find)?.let(open) }
    }

    // A home folder that is still there with something in it.
    fun homeFolder(items: List<LauncherItem>, folderId: String): LauncherItem? =
        items.firstOrNull { it.id == folderId && it.itemType == ItemType.FOLDER }
            ?.takeUnless { FolderCardFollow.homeMembers(items, folderId).isNullOrEmpty() }

    // A drawer folder that is still there with something to show.
    fun drawerFolder(groups: List<DrawerGroup>, id: String, hasContent: (DrawerGroup) -> Boolean): DrawerGroup? =
        groups.firstOrNull { it.id == id }?.takeIf(hasContent)

    // The icon the outer card comes out of. A change made in the inner
    // folder may have drawn the icon anew, and a window can't open from a
    // view that is gone: then the new icon of the outermost folder, or home.
    fun anchor(anchor: View, folderId: String, home: View): View =
        if (anchor.isAttachedToWindow) anchor else findItemView(home.rootView, folderId) ?: home
}

// A folder another was opened from, and where its card was scrolled to.
data class OuterFolder(val id: String, val place: FolderPlace? = null) {
    companion object {
        fun of(id: String, card: PopupWindow?) = OuterFolder(id, FolderPlace.of(card))
    }
}

// The home icon or dock icon bound to a desktop item, if it is showing.
internal fun findItemView(root: View, itemId: String): View? = when {
    root.getTag(R.id.tag_item_id) == itemId && root.isShown && !isOffScreen(root) -> root
    root is ViewGroup ->
        (0 until root.childCount).firstNotNullOfOrNull { findItemView(root.getChildAt(it), itemId) }
    else -> null
}

// On a page out of view. An icon just bound is not laid out yet, and has no
// place on the screen to ask for: it counts as in view.
private fun isOffScreen(view: View): Boolean = view.isLaidOut && !view.getGlobalVisibleRect(Rect())
