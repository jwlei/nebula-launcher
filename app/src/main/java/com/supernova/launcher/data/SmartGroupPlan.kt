package com.supernova.launcher.data

import kotlinx.serialization.Serializable

// Nebula: what Smart folders makes a category as, the choice in its sheet
// (DrawerExtras.smartKind). Every group it keeps is of the kind chosen last.
@Serializable
enum class SmartKind {
    FOLDERS,
    TABS;

    val type: DrawerGroupType get() = if (this == TABS) DrawerGroupType.TAB else DrawerGroupType.FOLDER
}

// Nebula: what Smart folders would make, worked out in one place for the
// sheet that shows it first (ui/settings/groups/SmartGroupsSheet) and for the
// pass an app install starts (LauncherViewModel.regenerateSmartFolders), so
// the sheet shows exactly what its Confirm makes.
object SmartGroupPlan {

    // One category with an app to hold. [apps] are its apps' keys in the
    // order given, [held] the folders its group in the drawer holds, and the
    // shortcuts put in it, which stay in it. [ticked]: it is made, by a pass and unless the sheet says
    // otherwise.
    data class Proposal(
        val category: SmartCategory,
        val name: String,
        val apps: List<String>,
        val held: Set<String> = emptySet(),
        val exists: Boolean = false,
        val ticked: Boolean = true
    )

    // What goes to the store: the smart groups there are from now on, and
    // the categories that join and leave the deleted ones.
    data class Outcome(
        val groups: List<DrawerGroup>,
        val dismiss: Set<String> = emptySet(),
        val revive: Set<String> = emptySet()
    )

    // apps: every app that may go in one, by its key, with its category.
    // names: a category's name in the language in use, by its key.
    // An app in a folder of the user's own stays there alone; a tab of
    // theirs takes none, as an app can be in any number of tabs. A category
    // named as a group of the user's is left to them
    // (LauncherPreferences.withSmartGroups). The least number of apps is for
    // a new one (SmartFolderKeep).
    fun proposals(
        apps: List<Pair<String, SmartCategory?>>,
        groups: List<DrawerGroup>,
        dismissed: Set<String>,
        names: Map<String, String>,
        minApps: Int
    ): List<Proposal> {
        val (smart, own) = groups.partition { it.smart }
        val claimed = own.filter { it.type == DrawerGroupType.FOLDER }.flatMapTo(HashSet()) { it.members }
        val ownNames = own.mapTo(HashSet()) { it.name }
        val existing = smart.associateBy { LauncherPreferences.smartKey(it) }
        val byCategory = apps.filter { (key, category) -> category != null && key !in claimed }
            .groupBy({ it.second }, { it.first })
        return SmartCategory.entries.mapNotNull { category ->
            val keys = byCategory[category].orEmpty().distinct()
            val name = names[category.key] ?: category.key
            if (keys.isEmpty() || name in ownNames || category.key in ownNames) return@mapNotNull null
            val group = existing[category.key]
            Proposal(
                category, name, keys,
                held = group?.members.orEmpty().filterTo(LinkedHashSet()) {
                    TabFolders.idOf(it) != null || DrawerShortcuts.isKey(it)
                },
                exists = group != null,
                ticked = category.key !in dismissed && SmartFolderKeep.keeps(keys.size, group != null, minApps)
            )
        }
    }

    // A pass: the ticked ones. maxApps, on a new install: a bigger one is
    // left out as if the user had deleted it. confirmed: the categories made
    // by the sheet's Apply (DrawerExtras.smartConfirmed); one newer than the
    // first eight is left for the sheet to suggest until it is among them.
    fun pass(
        proposals: List<Proposal>,
        kind: SmartKind,
        maxApps: Int = Int.MAX_VALUE,
        confirmed: Set<String> = emptySet()
    ): Outcome {
        val (kept, tooBig) = proposals
            .filter { it.ticked && (it.category.original || it.category.key in confirmed) }
            .partition { it.apps.size <= maxApps }
        return Outcome(kept.map { group(it, kind) }, dismiss = tooBig.mapTo(HashSet()) { it.category.key })
    }

    // The sheet's Confirm: exactly the ticked ones, as kind. One shown and
    // not ticked is deleted, so no pass brings it back; a ticked one that was
    // deleted is back. everyOther: turning Smart folders on, which forgets
    // every category deleted before.
    fun confirmed(
        proposals: List<Proposal>,
        ticked: Set<SmartCategory>,
        kind: SmartKind,
        everyOther: Boolean = false
    ): Outcome {
        val (made, left) = proposals.partition { it.category in ticked }
        val dismiss = left.mapTo(HashSet()) { it.category.key }
        val back = (if (everyOther) SmartCategory.entries else made.map { it.category }).mapTo(HashSet()) { it.key }
        return Outcome(made.map { group(it, kind) }, dismiss, revive = back - dismiss)
    }

    // The categories ticked so far, after a Confirm: one that had no app and
    // so wasn't shown stays as it was.
    fun confirmedAfter(before: Set<String>, outcome: Outcome): Set<String> =
        before - outcome.dismiss + outcome.groups.map { it.id }

    // A tab keeps its apps in the main list too, a folder takes them out of
    // it, as a smart folder always did.
    private fun group(proposal: Proposal, kind: SmartKind) = DrawerGroup(
        name = proposal.name,
        members = proposal.apps.toSet() + proposal.held,
        type = kind.type,
        smart = true,
        keepInMain = if (kind == SmartKind.TABS) true else null,
        id = proposal.category.key
    )

    // The smart folders a Confirm takes away for good, by id: not ticked, or
    // made a tab. Nothing holds them any more (withoutFolders). One a pass
    // leaves out while its category is empty is not among them.
    fun foldersGone(before: List<DrawerGroup>, after: List<DrawerGroup>, dismiss: Set<String>): Set<String> {
        val folders = after.filter { it.type == DrawerGroupType.FOLDER }.mapTo(HashSet()) { it.id }
        val ids = after.mapTo(HashSet()) { it.id }
        return before.filter { it.smart && it.type == DrawerGroupType.FOLDER && it.id !in folders }
            .filter { it.id in ids || LauncherPreferences.smartKey(it) in dismiss }
            .mapTo(HashSet()) { it.id }
    }

    // The stored groups with those folders out of every group that held one.
    fun withoutFolders(stored: Set<String>, gone: Set<String>): Set<String> {
        if (gone.isEmpty()) return stored
        val keys = gone.mapTo(HashSet(), TabFolders::keyOf)
        return stored.mapTo(LinkedHashSet()) { encoded ->
            val group = DrawerGroup.decode(encoded)
            if (group == null || group.members.none(keys::contains)) encoded
            else group.copy(members = group.members - keys).encode()
        }
    }
}
