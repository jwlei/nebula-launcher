package com.supernova.launcher.ui

import com.supernova.launcher.data.AppOverride
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Nebula: the lock's prompt names a tapped app only as the screen did
// (LockPrompt).
class LockPromptTest {

    @Test
    fun anAppGoesByItsLabel() {
        assertEquals("Chat", LockPrompt.nameOf("Chat", null))
        assertEquals("Chat", LockPrompt.nameOf("Chat", AppOverride(iconShape = "CIRCLE")))
    }

    @Test
    fun aRenamedAppGoesByItsNewName() {
        assertEquals("Notes", LockPrompt.nameOf("Chat", AppOverride(customLabel = "Notes")))
        assertEquals("Notes", LockPrompt.nameOf("Chat", AppOverride(customLabel = "Notes", iconBase64 = "png")))
    }

    @Test
    fun aHiddenLabelIsNotSaid() {
        assertNull(LockPrompt.nameOf("Chat", AppOverride(hideLabel = true)))
        assertNull(LockPrompt.nameOf("Chat", AppOverride(customLabel = "Notes", hideLabel = true)))
    }

    @Test
    fun anIconUnderAnotherPictureIsNotSaid() {
        assertNull(LockPrompt.nameOf("Chat", AppOverride(iconBase64 = "png")))
        assertNull(LockPrompt.nameOf("Chat", AppOverride(iconPackPackage = "org.pack", iconDrawableName = "notes")))
    }

    @Test
    fun aBlankNameIsNone() {
        assertNull(LockPrompt.nameOf("", null))
    }

    @Test
    fun onlyAnAppsIconNamesIt() {
        assertEquals("Chat", LockPrompt.nameOn(icon(ItemType.APP), null))
        assertNull(LockPrompt.nameOn(icon(ItemType.SHORTCUT), null))
        assertNull(LockPrompt.nameOn(icon(ItemType.FOLDER), null))
    }

    private fun icon(type: ItemType) = LauncherItem(id = "a", itemType = type, label = "Chat")
}
