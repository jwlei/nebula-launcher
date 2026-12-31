package com.jwlei.nebula.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ActionShortcutTest {

    @Test
    fun encodeDecodeRoundTripsAPayloadlessAction() {
        val uri = ActionShortcut.encode(GestureAction.OPEN_DRAWER)
        assertEquals("nebula://action/OPEN_DRAWER", uri)
        val decoded = ActionShortcut.decode(uri)
        assertEquals(GestureAction.OPEN_DRAWER, decoded?.action)
        assertNull(decoded?.payload)
    }

    @Test
    fun encodeDecodeCarriesAPayload() {
        val uri = ActionShortcut.encode(GestureAction.JUMP_TO_PAGE, "2")
        val decoded = ActionShortcut.decode(uri)
        assertEquals(GestureAction.JUMP_TO_PAGE, decoded?.action)
        assertEquals("2", decoded?.payload)
    }

    // Nebula: a shortcut another app was given before the code was renamed.
    @Test
    fun theOldPrefixStillRuns() {
        assertEquals(
            GestureBinding(GestureAction.JUMP_TO_PAGE, "2"),
            ActionShortcut.decode("supernova://action/JUMP_TO_PAGE?p=2")
        )
        assertEquals(
            GestureBinding(GestureAction.OPEN_DRAWER),
            ActionShortcut.decodeExternal("supernova://action/OPEN_DRAWER")
        )
    }

    // The first item is position 0, and a payload of "0" is a payload.
    @Test
    fun folderItemCarriesItsPosition() {
        val decoded = ActionShortcut.decode(ActionShortcut.encode(GestureAction.LAUNCH_FOLDER_ITEM, "0"))
        assertEquals(GestureAction.LAUNCH_FOLDER_ITEM, decoded?.action)
        assertEquals("0", decoded?.payload)
    }

    // The folder is the icon the swipe is on, so neither the gesture pickers
    // nor the standalone action list can offer it where there is no folder.
    @Test
    fun folderItemIsOnlyOfferedOnAFolderIcon() {
        assert(GestureAction.LAUNCH_FOLDER_ITEM !in GestureDefaults.pickerActions)
        assert(GestureAction.LAUNCH_FOLDER_ITEM !in ActionShortcut.choices)
    }

    // Nebula (Supernova discussion #657): Open folder with it, and alone on a
    // folder in the drawer's dock, whose apps are not a home folder's.
    @Test
    fun openFolderIsOnlyOfferedOnAFolderIcon() {
        val home = listOf(GestureAction.LAUNCH_FOLDER_ITEM, GestureAction.OPEN_FOLDER)
        assertEquals(home, ActionShortcut.folderChoices(inDrawerDock = false))
        assertEquals(listOf(GestureAction.OPEN_FOLDER), ActionShortcut.folderChoices(inDrawerDock = true))
        assert(GestureAction.OPEN_FOLDER !in GestureDefaults.pickerActions)
        assert(GestureAction.OPEN_FOLDER !in HomeButtonAction.choices)
        assert(GestureAction.OPEN_FOLDER !in ActionShortcut.homeChoices)
        val decoded = ActionShortcut.decode(ActionShortcut.encode(GestureAction.OPEN_FOLDER))
        assertEquals(GestureBinding(GestureAction.OPEN_FOLDER), decoded)
    }

    // An icon's gestures add it themselves; the Home button is no place to hold.
    @Test
    fun longPressIsOfferedToGesturesOnly() {
        assert(GestureAction.LONG_PRESS in GestureDefaults.pickerActions)
        assert(GestureAction.LONG_PRESS !in HomeButtonAction.choices)
        assert(GestureAction.LONG_PRESS !in ActionShortcut.homeChoices)
        val stored = ActionShortcut.encode(GestureAction.LONG_PRESS)
        assertEquals(GestureBinding(GestureAction.LONG_PRESS), ActionShortcut.decode(stored))
        assertNull(ActionShortcut.decodeExternal(stored))
    }

    @Test
    fun decodeReturnsNullForForeignUris() {
        assertNull(ActionShortcut.decode(null))
        assertNull(ActionShortcut.decode("https://example.com"))
        assertNull(ActionShortcut.decode("intent:#Intent;action=android.intent.action.VIEW;end"))
    }

    @Test
    fun payloadActionWithoutPayloadDecodesToNull() {
        // A page-jump with no page index is meaningless; decode rejects it so
        // launchItem falls through rather than jumping nowhere.
        assertNull(ActionShortcut.decode("nebula://action/JUMP_TO_PAGE"))
    }

    @Test
    fun unknownActionNameDecodesToNoneBinding() {
        val decoded = ActionShortcut.decode("nebula://action/NOT_A_REAL_ACTION")
        assertEquals(GestureAction.NONE, decoded?.action)
    }

    @Test
    fun privateSpaceIsOfferedOnlyWithAPrivateSpace() {
        val withSpace = ActionShortcut.offered(ActionShortcut.choices, hasPrivateSpace = true)
        val without = ActionShortcut.offered(ActionShortcut.choices, hasPrivateSpace = false)
        assertEquals(ActionShortcut.choices, withSpace)
        assertEquals(ActionShortcut.choices - GestureAction.PRIVATE_SPACE, without)
        assert(GestureAction.PRIVATE_SPACE in GestureDefaults.pickerActions)
    }

    @Test
    fun homeListAddsJumpToPageAndAFolderToOpen() {
        // #454: the home shortcut list offers Jump to page; its page rides
        // in the uri, so the placed icon keeps it through a backup.
        val list = ActionShortcut.homeChoices
        assertEquals(ActionShortcut.choices, list - GestureAction.JUMP_TO_PAGE - GestureAction.OPEN_CHOSEN_FOLDER)
        assertEquals(GestureAction.DEFAULT_PAGE, list[list.indexOf(GestureAction.JUMP_TO_PAGE) - 1])
        val placed = ActionShortcut.decode(ActionShortcut.encode(GestureAction.JUMP_TO_PAGE, "3"))
        assertEquals("3", placed?.payload)
        val folder = ActionShortcut.encode(GestureAction.OPEN_CHOSEN_FOLDER, "drawer:Games?p=1")
        assertEquals("drawer:Games?p=1", ActionShortcut.decode(folder)?.payload)
        assertNull(ActionShortcut.decode(ActionShortcut.encode(GestureAction.OPEN_CHOSEN_FOLDER)))
        assertNull(ActionShortcut.decodeExternal(folder))
        assert(GestureAction.OPEN_CHOSEN_FOLDER in HomeButtonAction.choices)
    }

    @Test
    fun choicesAreAllRenderableAndPayloadless() {
        // Everything offered as a standalone icon must be launchable with no
        // target; payload actions are added through their own target pickers.
        ActionShortcut.choices.forEach { action ->
            val uri = ActionShortcut.encode(action)
            assertEquals(action, ActionShortcut.decode(uri)?.action)
        }
    }

    // #591: other apps (KWGT, Tasker, other launchers) run what any app may
    // start, and Jump to page, which has a case of its own.
    @Test
    fun otherAppsRunOnlyTheOfferedActions() {
        assertEquals(ExternalActions.offered + GestureAction.JUMP_TO_PAGE, ActionShortcut.external)
        ExternalActions.offered.forEach { action ->
            val decoded = ActionShortcut.decodeExternal(ActionShortcut.encode(action))
            assertEquals(action, decoded?.action)
            assertNull(decoded?.payload)
        }
    }

    // Nebula: a home icon runs these, another app does not, though the uri it
    // sends is the icon's own.
    @Test
    fun otherAppsCannotRunADeviceAction() {
        val devices = DeviceActions.actions + GestureAction.LOCK_SCREEN + GestureAction.PRIVATE_SPACE
        devices.forEach { action ->
            val uri = ActionShortcut.encode(action)
            assertEquals(action, ActionShortcut.decode(uri)?.action)
            assertNull(uri, ActionShortcut.decodeExternal(uri))
        }
    }

    // The rest of the home icons' list is refused the same way, so an action
    // added to it later stays out until it is offered.
    @Test
    fun otherAppsCannotRunTheOtherHomeActions() {
        (ActionShortcut.homeChoices - ActionShortcut.external.toSet()).forEach { action ->
            val uri = ActionShortcut.encode(action)
            assertNull(uri, ActionShortcut.decodeExternal(uri))
        }
    }

    @Test
    fun otherAppsJumpToAPageByNumber() {
        val decoded = ActionShortcut.decodeExternal(ActionShortcut.encode(GestureAction.JUMP_TO_PAGE, "2"))
        assertEquals(GestureAction.JUMP_TO_PAGE, decoded?.action)
        assertEquals("2", decoded?.payload)
    }

    // The launcher is open to every app: nothing it did not offer runs, so
    // no app, shortcut, intent or query can be slipped in.
    @Test
    fun otherAppsCannotRunAnythingElse() {
        listOf(
            null,
            "",
            "https://example.com",
            "intent:#Intent;action=android.settings.SETTINGS;end",
            "nebula://action/",
            "nebula://action/NONE",
            "nebula://action/NOT_A_REAL_ACTION",
            "nebula://action/LAUNCH_APP?p=com.android.settings/com.android.settings.Settings@0",
            "nebula://action/LAUNCH_SHORTCUT?p=com.example|id@0",
            "nebula://action/LAUNCH_INTENT?p=intent:#Intent;action=android.settings.SETTINGS;end",
            "nebula://action/LAUNCH_FOLDER_ITEM?p=0",
            "nebula://action/OPEN_FOLDER",
            "nebula://action/SEARCH_QUERY?p=hello",
            "nebula://action/OPEN_DRAWER?p=x",
            "nebula://action/OPEN_DRAWER/extra",
            "nebula://action/JUMP_TO_PAGE",
            "nebula://action/JUMP_TO_PAGE?p=-1",
            "nebula://action/JUMP_TO_PAGE?p=+1",
            "nebula://action/JUMP_TO_PAGE?p=1a",
            "nebula://action/JUMP_TO_PAGE?p=99999"
        ).forEach { uri -> assertNull(uri, ActionShortcut.decodeExternal(uri)) }
    }
}
