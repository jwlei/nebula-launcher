package com.supernova.launcher.ui

import com.supernova.launcher.gesture.ActionShortcut
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureDefaults
import com.supernova.launcher.gesture.HomeButtonAction
import org.junit.Assert.assertEquals
import org.junit.Test

// The action picker lists what it is given by group: an action in none would
// be missing from the picker without a sign.
class ActionGroupTest {

    @Test
    fun everyActionAPickerOffersIsInOneGroup() {
        val offered = GestureDefaults.pickerActions + HomeButtonAction.choices + ActionShortcut.homeChoices +
            ActionShortcut.external + ActionShortcut.folderChoices(inDrawerDock = false)
        val grouped = ActionGroup.entries.flatMap { it.actions }

        assertEquals(offered.toSet(), grouped.toSet())
        assertEquals(grouped.distinct(), grouped)
    }

    @Test
    fun aGroupWithNothingOfferedIsLeftOut() {
        val groups = ActionGroup.of(listOf(GestureAction.RECENTS, GestureAction.OPEN_DRAWER))

        assertEquals(
            listOf(
                ActionGroup.HOME to listOf(GestureAction.OPEN_DRAWER),
                ActionGroup.PHONE to listOf(GestureAction.RECENTS)
            ),
            groups
        )
    }

    // The gestures' list and the icons' have orders of their own; the picker
    // shows the same one for both.
    @Test
    fun theOrderIsTheSameInEveryPicker() {
        val icons = ActionShortcut.homeChoices
        val shared = GestureDefaults.pickerActions.filter { it in icons }

        assertEquals(ActionGroup.of(icons), ActionGroup.of(shared))
    }
}
