package com.jwlei.nebula.ui.settings.groups

import com.jwlei.nebula.data.SmartCategory
import com.jwlei.nebula.data.SmartGroupPlan
import com.jwlei.nebula.data.SmartKind

// Nebula: what is chosen on the Smart folders and tabs page and not applied
// yet: the categories to make, and as folders or tabs.
internal class SmartChoice(
    proposals: List<SmartGroupPlan.Proposal>,
    // As the ones there are were made.
    private val madeAs: SmartKind,
    // Smart folders is off, and Apply turns it on.
    private val turningOn: Boolean
) {
    private val offered = proposals.map { it.category }
    private val suggested = proposals.filter { it.ticked }.mapTo(HashSet()) { it.category }
    private val made = proposals.filter { it.exists }.mapTo(HashSet()) { it.category }

    var ticked: Set<SmartCategory> = suggested
        private set
    var kind: SmartKind = madeAs

    // Whether leaving the page would lose anything.
    val changed: Boolean get() = ticked != suggested || kind != madeAs

    // Whether Apply has anything to do: also with the page as it opened,
    // where Smart folders is off or suggests a category not made yet.
    val applies: Boolean get() = turningOn || changed || ticked != made

    fun tick(category: SmartCategory, on: Boolean) {
        ticked = if (on) ticked + category else ticked - category
    }

    // Across a recreate, which a rotation or a new theme makes.
    fun save(): Array<String> = (listOf(kind.name) + ticked.map { it.key }).toTypedArray()

    fun restore(saved: Array<String>) {
        kind = SmartKind.entries.firstOrNull { it.name == saved.firstOrNull() } ?: return
        val keys = saved.drop(1)
        ticked = offered.filterTo(HashSet()) { it.key in keys }
    }
}
