package com.jwlei.nebula.data

import com.jwlei.nebula.feed.CardAction
import com.jwlei.nebula.feed.FeedCard
import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.modes.Favorite
import com.jwlei.nebula.modes.HomeScreens
import org.junit.Assert.assertEquals
import org.junit.Test

// A Nebula backup from a phone whose work profile is number 10, restored on
// one where it is 12: every work app was counted as missing and left out.
class BackupProfilesTest {

    private val here = BackupProfiles(ProfileKeys { if (it == WORK_THERE) WORK_HERE else it })

    private fun moved(model: LauncherModel = LauncherModel(), prefs: LauncherPrefs = LauncherPrefs()) =
        here.moved(BackupPayload(exportedAtEpochMs = 0L, model = model, prefs = prefs))

    private fun app(id: String, user: Long) = LauncherItem(
        id = id, itemType = ItemType.APP, packageName = "com.mail", className = "Main", userSerial = user
    )

    @Test
    fun `the work apps of every home screen come over, the personal ones as they were`() {
        val home = HomeLayout(items = listOf(app("w", WORK_THERE), app("p", 0L)))
        val model = LauncherModel(
            items = home.items, layouts = mapOf("INDEX" to home), screens = mapOf("wide" to ScreenLayout(home = home))
        )
        val after = moved(model).model
        listOf(after.items, after.layouts.getValue("INDEX").items, after.screens.getValue("wide").home.items).forEach {
            assertEquals(listOf(WORK_HERE, 0L), it.map(LauncherItem::userSerial))
        }
    }

    @Test
    fun `a stack, what gestures open and picked icons follow`() {
        val opensWork = ActionShortcut.encode(GestureAction.LAUNCH_APP, "com.mail/Main@10")
        val item = LauncherItem(
            id = "s", itemType = ItemType.WIDGET, userSerial = WORK_THERE,
            stacked = listOf(StackedWidget(provider = "com.mail/W", userSerial = WORK_THERE)),
            swipeAction = "com.mail/Main@10", swipeLabel = "Mail", doubleTapAction = opensWork,
            swipeActionDown = "com.chat|me@10.example", intentUri = "nebula://action/JUMP_TO_PAGE?p=2",
            customIconPack = AppIconSource.PACK, customIconName = "10/com.mail/Main"
        )
        val after = moved(LauncherModel(items = listOf(item))).model.items.single()
        assertEquals(WORK_HERE, after.stacked.single().userSerial)
        assertEquals("com.mail/Main@12" to "Mail", after.swipeAction to after.swipeLabel)
        assertEquals(ActionShortcut.encode(GestureAction.LAUNCH_APP, "com.mail/Main@12"), after.doubleTapAction)
        assertEquals("12/com.mail/Main", after.customIconName)
        // An id's own '@', and an action that opens no app.
        assertEquals(item.swipeActionDown, after.swipeActionDown)
        assertEquals(item.intentUri, after.intentUri)
    }

    @Test
    fun `edits by app and the feed's cards follow`() {
        val edit = AppOverride(customLabel = "Mail")
        val card = FeedCard(
            id = "c", featuredType = "APP", featuredTarget = "com.mail/Main@10",
            actions = listOf(CardAction("SHORTCUT", "com.mail|new@10", "New"))
        )
        val after = moved(
            LauncherModel(appOverrides = mapOf("10/com.mail/Main" to edit), feedCards = listOf(card))
        ).model
        assertEquals(mapOf("12/com.mail/Main" to edit), after.appOverrides)
        assertEquals("com.mail/Main@12", after.feedCards.single().featuredTarget)
        assertEquals("com.mail|new@12", after.feedCards.single().actions.single().target)
    }

    @Test
    fun `what the settings keep by app follows`() {
        val work = "10/com.mail/Main"
        val mine = "0/com.clock/Main"
        val dockWork = DrawerDock.appKey(WORK_THERE, "com.mail", "Main")
        val dock = DrawerDock().withAdded(null, dockWork)
            .withShortcut(null, DrawerDock.shortcutKey(WORK_THERE, "com.mail", "new"), "New")
            .withGesture(dockWork, IconGesture.UP, "com.mail/Main@10", "Mail")
        val opens = GestureBinding(GestureAction.LAUNCH_APP, "com.mail/Main@10", "Mail")
        val stored = LauncherPrefs(
            privacy = PrivacyPrefs(
                hiddenApps = setOf(work, mine),
                lockedApps = setOf(work),
                shortcutMenus = ShortcutMenus()
                    .with(10, "com.mail", ShortcutMenu(hideNew = true).adding("com.mail|new@10", "New")).encode()
            ),
            badge = BadgePrefs(
                badgeApps = setOf(work)
            ),
            drawer = DrawerPrefs(
                drawerGroups = setOf(DrawerGroup("Work", setOf(work, mine, "folder:f1")).encode()),
                drawerExtras = DrawerExtras(dock = dock).withOrder(null, listOf(mine, work)).encode()
            ),
            gestures = GesturePrefs(
                gestureBindings = setOf(GestureDefaults.encode(Gesture.PINCH_IN, opens), "SWIPE_UP:OPEN_SETTINGS"),
                homeButtonAction = GestureDefaults.encodeBinding(opens)
            )
        )
        val prefs = HomeScreens.withList(stored) {
            copy(favorites = listOf(Favorite(app = work), Favorite(folder = "Both", apps = listOf(mine, work))))
        }
        val after = moved(prefs = prefs).prefs
        val workHere = "12/com.mail/Main"
        assertEquals(setOf(workHere, mine), after.privacy.hiddenApps)
        assertEquals(
            ShortcutMenu(hideNew = true).adding("com.mail|new@12", "New"), ShortcutMenus.of(after).of(12, "com.mail")
        )
        assertEquals(setOf(workHere) to setOf(workHere), after.privacy.lockedApps to after.badge.badgeApps)
        assertEquals(
            setOf(workHere, mine, "folder:f1"), DrawerGroup.decode(after.drawer.drawerGroups.single())?.members
        )
        val bindings = GestureDefaults.decode(after.gestures.gestureBindings)
        assertEquals("com.mail/Main@12", bindings.getValue(Gesture.PINCH_IN).payload)
        assertEquals(GestureAction.OPEN_SETTINGS, bindings.getValue(Gesture.SWIPE_UP).action)
        assertEquals("com.mail/Main@12", GestureDefaults.decodeBinding(after.gestures.homeButtonAction).payload)
        val favorites = HomeScreens.list(after).favorites.orEmpty()
        assertEquals(listOf(workHere, ""), favorites.map { it.app })
        assertEquals(listOf(mine, workHere), favorites.last().apps)
        val extras = DrawerExtras.of(after)
        val dockHere = DrawerDock.appKey(WORK_HERE, "com.mail", "Main")
        val shortcutHere = DrawerDock.shortcutKey(WORK_HERE, "com.mail", "new")
        assertEquals(listOf(dockHere, shortcutHere), extras.dock.entriesFor(null))
        assertEquals(mapOf(shortcutHere to "New"), extras.dock.names)
        assertEquals("com.mail/Main@12", extras.dock.gestureOf(dockHere, IconGesture.UP)?.target)
        assertEquals(listOf(mine, workHere), extras.orderOf(null))
    }

    @Test
    fun `a drawer folder's manual order keeps its work apps in place`() {
        val order = listOf("10/com.mail/Main", "0/com.clock/Main", "10/com.chat/Main")
        val folder = DrawerGroup("Work", order.toSet(), type = DrawerGroupType.FOLDER, memberOrder = order)
        val after = moved(prefs = LauncherPrefs(drawer = DrawerPrefs(drawerGroups = setOf(folder.encode())))).prefs
        assertEquals(
            listOf("12/com.mail/Main", "0/com.clock/Main", "12/com.chat/Main"),
            DrawerGroup.decode(after.drawer.drawerGroups.single())?.memberOrder
        )
    }

    @Test
    fun `an icon the All tab took from a work app follows`() {
        val icon = AllTab().withIcon(AppIconSource.PACK, "10/com.mail/Main", null)
        val after = moved(
            prefs = LauncherPrefs(drawer = DrawerPrefs(drawerExtras = DrawerExtras(allTab = icon).encode()))
        ).prefs
        assertEquals("12/com.mail/Main", DrawerExtras.of(after).allTab.iconName)
    }

    // The same phone's backup: a setting that can't be read, or that an
    // older build wrote shorter, isn't written again either.
    @Test
    fun `with no profile to change, everything stays as stored`() {
        val prefs = LauncherPrefs(
            privacy = PrivacyPrefs(
                hiddenApps = setOf("0/com.a/Main")
            ),
            drawer = DrawerPrefs(
                drawerGroups = setOf("Games|0/com.a/Main"),
                drawerExtras = "{\"dock\":"
            ),
            gestures = GesturePrefs(
                gestureBindings = setOf("SWIPE_UP:OPEN_SETTINGS")
            ),
            home = HomePrefs(
                homeScreens = "{\"list\":"
            )
        )
        val model = LauncherModel(items = listOf(app("p", 0L)), appOverrides = mapOf("0/com.a/Main" to AppOverride()))
        val payload = BackupPayload(exportedAtEpochMs = 0L, model = model, prefs = prefs)
        assertEquals(payload, here.moved(payload))
    }

    private companion object {
        const val WORK_THERE = 10L
        const val WORK_HERE = 12L
    }
}
