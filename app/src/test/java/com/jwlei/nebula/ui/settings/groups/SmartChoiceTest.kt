package com.jwlei.nebula.ui.settings.groups

import com.jwlei.nebula.data.SmartCategory
import com.jwlei.nebula.data.SmartGroupPlan
import com.jwlei.nebula.data.SmartKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// When the Smart folders and tabs page has something to apply, and when
// leaving it would lose a choice.
class SmartChoiceTest {

    private fun proposal(category: SmartCategory, made: Boolean, ticked: Boolean = made) =
        SmartGroupPlan.Proposal(category, category.key, listOf("app"), exists = made, ticked = ticked)

    private val games = proposal(SmartCategory.GAMES, made = true)
    private val tools = proposal(SmartCategory.TOOLS, made = false)

    private fun choice(vararg proposals: SmartGroupPlan.Proposal, turningOn: Boolean = false) =
        SmartChoice(proposals.toList(), SmartKind.FOLDERS, turningOn)

    @Test
    fun asItIsThereIsNothingToApplyOrLose() {
        val choice = choice(games, tools)
        assertFalse(choice.applies)
        assertFalse(choice.changed)
    }

    @Test
    fun aCategoryTurnedOnAndOffAgainIsNoChange() {
        val choice = choice(games, tools)
        choice.tick(SmartCategory.TOOLS, true)
        assertTrue(choice.applies)
        assertTrue(choice.changed)
        choice.tick(SmartCategory.TOOLS, false)
        assertFalse(choice.applies)
        assertFalse(choice.changed)
    }

    @Test
    fun theOtherKindIsAChange() {
        val choice = choice(games)
        choice.kind = SmartKind.TABS
        assertTrue(choice.applies)
        assertTrue(choice.changed)
    }

    @Test
    fun turningItOnAppliesWhatIsSuggestedAndLosesNothing() {
        val choice = choice(tools, turningOn = true)
        assertTrue(choice.applies)
        assertFalse(choice.changed)
    }

    @Test
    fun aSuggestionNotMadeYetCanBeApplied() {
        val choice = choice(games, proposal(SmartCategory.TOOLS, made = false, ticked = true))
        assertTrue(choice.applies)
        assertFalse(choice.changed)
    }

    @Test
    fun aRecreateKeepsWhatWasChosen() {
        val before = choice(games, tools)
        before.kind = SmartKind.TABS
        before.tick(SmartCategory.GAMES, false)
        before.tick(SmartCategory.TOOLS, true)
        val after = choice(games, tools).apply { restore(before.save()) }
        assertEquals(setOf(SmartCategory.TOOLS), after.ticked)
        assertEquals(SmartKind.TABS, after.kind)
    }
}
