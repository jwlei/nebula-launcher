package com.supernova.launcher.data

import com.supernova.launcher.modes.HomePlace

// A home page removed with what was on it (#215): its items, folder members
// included, kept as they were for Undo. Nebula: and the home screen it was
// on, which may no longer be the one that shows by then.
class RemovedPage(
    val page: Int,
    val items: List<LauncherItem>,
    val wasDefault: Boolean,
    val home: HomePlace
) {
    val widgets: List<LauncherItem> get() = items.filter { it.itemType == ItemType.WIDGET }

    // Nebula: what jumped to this page (PageTargets' holders), to open it
    // again once it is back. Until then it has the number of the page that
    // came in its place, as what jumps to that one has.
    private val jumpedHere = HashSet<String>()

    // A page's number for Jump to page, once this one is gone.
    fun gone(holder: String, target: Int): Int {
        if (target == page) jumpedHere += holder
        return PageNumbers.without(target, listOf(page))
    }

    // And once Undo has put it back.
    fun back(holder: String, target: Int): Int =
        if (target > page || target == page && holder !in jumpedHere) target + 1 else target
}

// Removing a page with its content, and putting it back. Pure, for tests.
object PageRemoval {

    // The pager shows a page for every item, whatever pageCount says.
    fun shownPages(model: LauncherModel): Int = maxOf(
        model.pageCount,
        (model.items.filter { it.container == ContainerType.WORKSPACE }.maxOfOrNull { it.page } ?: -1) + 1
    )

    // The page goes, and everything on it: the folders' apps with their
    // folders. The pages after it move down. Null when it is the only page
    // or not a page at all.
    fun removed(model: LauncherModel, page: Int): Pair<LauncherModel, RemovedPage>? {
        val shown = shownPages(model)
        if (shown <= 1 || page !in 0 until shown) return null
        val onPage = model.items.filter { it.container == ContainerType.WORKSPACE && it.page == page }
        // Everything in its folders, the folders inside them included.
        val members = onPage.filter { it.itemType == ItemType.FOLDER }
            .flatMap { NestedFolders.contents(model.items, it.id) }
        val gone = (onPage + members).mapTo(mutableSetOf()) { it.id }
        val left = model.copy(items = model.items.filterNot { it.id in gone })
        val after = LauncherRepository.withoutPages(left.copy(pageCount = shown), listOf(page))
        val wasDefault = model.defaultPage == page
        return after to RemovedPage(page, onPage + members, wasDefault, HomePlace.of(model))
    }

    // Nebula: an empty page taken away, the ones after it down one. home: the
    // home screen it is a page of. Null when nothing goes: it holds something,
    // is the last or no page at all, or another home screen shows by now (the
    // phone turned, say), and the number is one of that one's pages.
    fun withoutEmpty(model: LauncherModel, page: Int, home: HomePlace): LauncherModel? {
        val occupied = model.items.any { it.container == ContainerType.WORKSPACE && it.page == page }
        val gone = !home.shows(model) || page !in 0 until model.pageCount
        if (gone || occupied || model.pageCount <= 1) return null
        return model.copy(
            pageCount = model.pageCount - 1,
            defaultPage = (if (model.defaultPage > page) model.defaultPage - 1 else model.defaultPage)
                .coerceIn(0, model.pageCount - 2),
            items = model.items.map {
                if (it.container == ContainerType.WORKSPACE && it.page > page) it.copy(page = it.page - 1) else it
            }
        )
    }

    // Undo, on the home screen the page was taken from.
    // Nebula: before, what else that home screen needs first, as it is
    // without the page: what comes back with it is as it was.
    fun restored(
        model: LauncherModel, removed: RemovedPage, before: (LauncherModel) -> LauncherModel = { it }
    ): LauncherModel = removed.home.edited(model) { putBack(before(it), removed) }

    // An empty page goes back in where it was, the pages from there on
    // move up, and the items return to it as they were. Items back already
    // (by some other route) are left alone.
    private fun putBack(model: LauncherModel, removed: RemovedPage): LauncherModel {
        val shown = shownPages(model)
        val page = removed.page.coerceIn(0, shown)
        val existing = model.items.mapTo(mutableSetOf()) { it.id }
        val returning = removed.items.filter { it.id !in existing }.map {
            if (it.container == ContainerType.WORKSPACE) it.copy(page = page) else it
        }
        val default = when {
            removed.wasDefault -> page
            model.defaultPage >= page -> model.defaultPage + 1
            else -> model.defaultPage
        }
        return model.copy(
            pageCount = shown + 1,
            defaultPage = default,
            items = model.items.map {
                if (it.container == ContainerType.WORKSPACE && it.page >= page) it.copy(page = it.page + 1) else it
            } + returning
        )
    }
}
