package com.supernova.launcher.ui

import android.widget.PopupWindow
import com.supernova.launcher.data.ContainerType
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.NestedFolders
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.launch

// Nebula: an open folder card follows its folder while it is up; it would
// otherwise keep the members it opened with. An app uninstalled (or, in a
// drawer folder, hidden) leaves the card, one put in comes in, and the card
// closes once its folder is gone or empty. Pure, so it is tested
// (FolderCardFollowTest); FolderCardFollower runs it on a card.
object FolderCardFollow {

    sealed interface Step

    data object Keep : Step

    data object Close : Step

    class Show(val members: List<LauncherItem>) : Step

    // What a card showing `shown` does for its folder's members `now`, null
    // once the folder is gone. Only which members there are counts, and what
    // the folders among them are called (one renamed in its own card is saved
    // after Back has this card up again): an order moved in the card
    // (FolderReorderDrag) is the card's own.
    fun step(shown: List<LauncherItem>, now: List<LauncherItem>?): Step = when {
        now != null && ids(now) == ids(shown) ->
            if (folderNames(now) == folderNames(shown)) Keep else Show(inOrderOf(shown, now))
        now.isNullOrEmpty() -> Close
        else -> Show(now)
    }

    // A home folder's members in its window's order (as
    // LauncherViewModel.folderMembers); null once the folder is gone.
    fun homeMembers(items: List<LauncherItem>, folderId: String): List<LauncherItem>? =
        if (items.none { it.id == folderId && it.itemType == ItemType.FOLDER }) {
            null
        } else {
            items.filter { it.container == ContainerType.FOLDER && it.folderId == folderId }.sortedBy { it.rank }
        }

    // What the folders among a home folder's members hold, to any depth, each
    // under its folder in that folder's order. Their tiles on the card are
    // pictures of it, and `step` (the card's own members) says nothing of it:
    // an app put back into one by Undo left its tile as it was.
    fun homeInside(items: List<LauncherItem>, folderId: String): List<Pair<String?, String>> =
        NestedFolders.contents(items, folderId)
            .filter { it.folderId != folderId }
            .sortedWith(compareBy({ it.folderId }, { it.rank }))
            .map { it.folderId to it.id }

    private fun folderNames(items: List<LauncherItem>): Map<String, String> =
        items.filter { it.itemType == ItemType.FOLDER }.associate { it.id to it.label }

    private fun inOrderOf(shown: List<LauncherItem>, now: List<LauncherItem>): List<LauncherItem> {
        val byId = now.associateBy { it.id }
        return shown.mapNotNull { byId[it.id] }
    }

    private fun ids(items: List<LauncherItem>): Set<String> = items.mapTo(HashSet()) { it.id }
}

// The card's side of FolderCardFollow. held: an app is held or dragged in
// the card, whose own drop shows the change; the card is left alone till then.
class FolderCardFollower(
    private val window: PopupWindow,
    private val adapter: FolderMemberAdapter,
    private val held: () -> Boolean
) {
    // Each new state's members (members: null once the folder is gone),
    // until the card closes. Not the state it opened with, which a
    // StateFlow hands over first: the card shows that already.
    // inside: what the folders among the members hold, in a form that
    // compares (FolderCardFollow.homeInside): the state it opened with says
    // what their tiles were drawn from, and as it changes with the members
    // the same, those tiles are drawn again where they are.
    fun <S> follow(
        scope: CoroutineScope,
        states: Flow<S>,
        inside: (S) -> Any? = { null },
        members: (S) -> List<LauncherItem>?
    ): Job = scope.launch {
        var opened = false
        var drawnInside: Any? = null
        states.takeWhile { !opened || window.isShowing }.collect { state ->
            if (opened && held()) return@collect
            val insideNow = inside(state)
            if (opened) show(FolderCardFollow.step(adapter.members, members(state)), insideNow != drawnInside)
            opened = true
            drawnInside = insideNow
        }
    }

    private fun show(step: FolderCardFollow.Step, foldersChanged: Boolean) {
        when (step) {
            FolderCardFollow.Keep -> if (foldersChanged) adapter.refreshIcons { it.itemType == ItemType.FOLDER }
            FolderCardFollow.Close -> window.dismiss(animate = true)
            is FolderCardFollow.Show -> adapter.submit(step.members)
        }
    }
}
