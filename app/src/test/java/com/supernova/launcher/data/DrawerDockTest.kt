package com.supernova.launcher.data

import com.supernova.launcher.ui.FolderAnimation
import com.supernova.launcher.ui.MenuAnimation
import com.supernova.launcher.ui.MenuHintLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerDockTest {
    private val app = DrawerDock.appKey(0, "com.a", "com.a.Main")
    private val folder = DrawerDock.folderKey("g1")

    @Test
    fun `a shared dock is the same in every tab`() {
        val dock = DrawerDock(enabled = true).withAdded(null, app).withAdded("tab1", folder)
        assertEquals(listOf(app, folder), dock.entriesFor(null))
        assertEquals(listOf(app, folder), dock.entriesFor("work"))
    }

    @Test
    fun `per tab, each tab has its own, the shared one kept for later`() {
        val shared = DrawerDock(enabled = true).withAdded(null, app)
        val perTab = shared.copy(perTab = true).withAdded("tab1", folder)
        assertEquals(listOf(folder), perTab.entriesFor("tab1"))
        assertTrue(perTab.entriesFor(null).isEmpty())
        assertEquals(listOf(app), perTab.copy(perTab = false).entriesFor("tab1"))
    }

    @Test
    fun `adding twice keeps one, removing the last empties its scope`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, app)
        assertEquals(listOf(app), dock.entriesFor(null))
        assertTrue(dock.withRemoved(null, app).entries.isEmpty())
    }

    @Test
    fun `full at the drawer's columns`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, folder)
        assertTrue(dock.isFull(null, 2))
        assertFalse(dock.isFull(null, 3))
    }

    @Test
    fun `an empty cell between entries is room, filled by the next one`() {
        val other = DrawerDock.appKey(0, "com.o", "com.o.Main")
        val third = DrawerDock.appKey(0, "com.t", "com.t.Main")
        val dock = DrawerDock().withAdded(null, app).withAdded(null, folder).withAdded(null, other)
            .withRemoved(null, folder)
        assertEquals(listOf(app, DrawerDock.gapKey(1), other), dock.entriesFor(null))
        assertFalse(dock.isFull(null, 3))
        assertTrue(dock.fits(null, 3, 1))
        assertEquals(listOf(app, third, other), dock.withAdded(null, third).entriesFor(null))
        assertTrue(dock.withAdded(null, third).isFull(null, 3))
    }

    @Test
    fun `keys say what they hold`() {
        assertEquals("g1", DrawerDock.folderOf(folder))
        assertNull(DrawerDock.folderOf(app))
        assertEquals("0/com.a/com.a.Main", DrawerDock.appOf(app))
    }

    @Test
    fun `stored and read back, nothing stored while off and empty`() {
        val extras = DrawerExtras(DrawerDock(enabled = true, perTab = true).withAdded("t", app))
        assertEquals(extras, DrawerExtras.decode(extras.encode()))
        assertEquals("", DrawerExtras().encode())
        assertEquals(DrawerExtras(), DrawerExtras.decode("not json"))
    }

    // After a restore: a widget follows its new id with its width, and one
    // that is no widget here goes, its cell left empty.
    @Test
    fun `a restored widget follows its new id or leaves`() {
        val old = DrawerDock.widgetKey(7)
        val dock = DrawerDock().withAdded(null, old).withAdded(null, app)
            .copy(spans = mapOf(old to 2), providers = mapOf(old to "p/W"))
        val moved = DockWidgetRestore.applied(dock) { id, provider -> if (provider == "p/W") id + 1 else null }
        assertEquals(listOf(DrawerDock.widgetKey(8), app), moved.entriesFor(null))
        assertEquals(mapOf(DrawerDock.widgetKey(8) to 2), moved.spans)
        val gone = DockWidgetRestore.applied(dock) { _, _ -> null }
        assertEquals(emptySet<Int>(), gone.widgetIds())
        assertEquals(app, gone.entriesFor(null).last())
        assertEquals(emptyMap<String, Int>(), gone.spans)
        assertEquals(dock, DockWidgetRestore.applied(dock) { id, _ -> id })
    }

    // New ids that are other widgets' old ones: moved one after the other,
    // the first two became one widget and lost a width.
    @Test
    fun `restored widgets whose ids overlap each keep their own`() {
        fun key(id: Int) = DrawerDock.widgetKey(id)
        val dock = DrawerDock().withAdded(null, key(5)).withAdded(null, key(6)).withAdded(null, app)
            .copy(spans = mapOf(key(5) to 2, key(6) to 3), providers = mapOf(key(5) to "p/A", key(6) to "p/B"))
        val moved = DockWidgetRestore.applied(dock) { id, _ -> id + 1 }
        assertEquals(listOf(key(6), key(7), app), moved.entriesFor(null))
        assertEquals(mapOf(key(6) to 2, key(7) to 3), moved.spans)
        assertEquals(mapOf(key(6) to "p/A", key(7) to "p/B"), moved.providers)
        // Six got no new id, and its old one is five's now.
        val one = DockWidgetRestore.applied(dock) { id, _ -> if (id == 5) 6 else id }
        assertEquals(listOf(key(6), DrawerDock.gapKey(1), app), one.entriesFor(null))
        assertEquals(mapOf(key(6) to 2), one.spans)
    }

    // Another launcher's import keeps this phone's own dock, and an older
    // backup names no providers: neither is a reason to empty the dock.
    @Test
    fun `a dock widget without a provider stays while this install holds its id`() {
        val dock = DrawerDock().withWidget(null, DrawerDock.widgetKey(7), 2, 4)
            .withWidget(null, DrawerDock.widgetKey(8), 1, 4)
        val bound = { _: Int, provider: String? -> provider == "p/W" }
        assertEquals(dock, DockWidgetRestore.checked(dock, setOf(7, 8), bound))
        assertEquals(setOf(7), DockWidgetRestore.checked(dock, setOf(7), bound).widgetIds())
        // Named, the name decides: this phone's 8 is another widget.
        val named = dock.copy(
            providers = mapOf(DrawerDock.widgetKey(7) to "p/W", DrawerDock.widgetKey(8) to "p/Other")
        )
        val checked = DockWidgetRestore.checked(named, setOf(7, 8), bound)
        assertEquals(setOf(7), checked.widgetIds())
        assertTrue(checked.providers.isEmpty())
    }

    @Test
    fun `a widget takes its width in cells`() {
        val widget = DrawerDock.widgetKey(7)
        val dock = DrawerDock().withAdded(null, app).withWidget(null, widget, 2, 4)
        assertEquals(3, dock.used(null))
        assertTrue(dock.isFull(null, 3))
        assertFalse(dock.fits(null, 4, 2))
        assertEquals(7, DrawerDock.widgetOf(widget))
        assertTrue(dock.withRemoved(null, widget).spans.isEmpty())
    }

    private val wide = DrawerDock.widgetKey(9)

    @Test
    fun `a widget goes in the empty cells side by side, the rest staying put`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, folder).withAdded(null, b).withAdded(null, c)
            .withRemoved(null, folder).withRemoved(null, b)
        assertTrue(dock.fits(null, 4, 2))
        assertFalse(dock.fits(null, 4, 3))
        assertEquals(listOf(app, wide, wide, c), dock.withWidget(null, wide, 2, 4).cells(null, 4))
        // One empty cell comes too early for it; the two at the end do.
        val end = DrawerDock().withAdded(null, app).withAdded(null, folder).withAdded(null, b).withRemoved(null, folder)
        assertEquals(listOf(app, null, b, wide, wide), end.withWidget(null, wide, 2, 5).cells(null, 5))
    }

    @Test
    fun `with its empty cells apart, a widget takes as many as it needs`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, folder).withAdded(null, b)
            .withAdded(null, DrawerDock.widgetKey(8)).withAdded(null, c)
            .withRemoved(null, folder).withRemoved(null, DrawerDock.widgetKey(8))
        assertTrue(dock.fits(null, 5, 2))
        assertEquals(listOf(app, wide, wide, b, c), dock.withWidget(null, wide, 2, 5).cells(null, 5))
    }

    // Filled in a wide drawer, now narrower: what waits past the columns
    // still takes room, and the widget is never among it.
    @Test
    fun `a widget that fits shows, whatever waits past the columns`() {
        val far = DrawerDock().withAdded(null, app).withPlaced(null, app, 4, 5)
        assertTrue(far.fits(null, 3, 2))
        val placed = far.withWidget(null, wide, 2, 3)
        assertEquals(listOf(wide, wide, null), placed.cells(null, 3))
        assertTrue(placed.holds(null, app))
        val full = DrawerDock().withAdded(null, app).withAdded(null, b).withAdded(null, c).withRemoved(null, b)
        assertFalse(full.fits(null, 3, 2))
    }

    @Test
    fun `a shortcut's id keeps its slashes, and its name goes with it`() {
        val key = DrawerDock.shortcutKey(10, "com.a", "id/with/slash")
        assertEquals(Triple(10L, "com.a", "id/with/slash"), DrawerDock.shortcutOf(key))
        assertNull(DrawerDock.shortcutOf(app))
        val dock = DrawerDock().withShortcut(null, key, "Call Mum")
        assertEquals("Call Mum", dock.names[key])
        assertTrue(dock.withRemoved(null, key).names.isEmpty())
    }

    @Test
    fun `an entry moves to the index given`() {
        val other = DrawerDock.appKey(0, "com.b", "com.b.Main")
        val dock = DrawerDock().withAdded(null, app).withAdded(null, folder).withAdded(null, other)
        assertEquals(listOf(other, app, folder), dock.withMoved(null, other, 0).entriesFor(null))
        assertEquals(listOf(folder, other, app), dock.withMoved(null, app, 9).entriesFor(null))
    }

    private val b = DrawerDock.appKey(0, "com.b", "com.b.Main")
    private val c = DrawerDock.appKey(0, "com.c", "com.c.Main")

    @Test
    fun `placed past the others, the cells between stay empty`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, b).withAdded(null, c)
        val placed = dock.withPlaced(null, c, 3, 4)
        assertEquals(listOf(app, b, null, c), placed.cells(null, 4))
        assertEquals(listOf(app, b, DrawerDock.gapKey(2), c), placed.entriesFor(null))
    }

    @Test
    fun `moved onto one its size, the two trade places`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, b).withPlaced(null, c, 3, 4)
        assertEquals(listOf(app, c, null, b), dock.withPlaced(null, c, 1, 4).cells(null, 4))
        assertEquals(listOf(b, app, null, c), dock.withPlaced(null, app, 1, 4).cells(null, 4))
    }

    @Test
    fun `put in from outside on another, that one moves right into the empty cell`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, b).withPlaced(null, c, 3, 4)
        assertEquals(listOf(app, folder, b, c), dock.withPlaced(null, folder, 1, 4).cells(null, 4))
    }

    @Test
    fun `with no room to move into, it stays as it was`() {
        val full = DrawerDock().withAdded(null, app).withAdded(null, b).withAdded(null, c)
        assertEquals(full, full.withPlaced(null, folder, 0, 3))
    }

    @Test
    fun `removed, its cell stays empty, and a new one fills it`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, b).withAdded(null, c).withRemoved(null, b)
        assertEquals(listOf(app, null, c), dock.cells(null, 3))
        assertEquals(listOf(app, folder, c), dock.withAdded(null, folder).cells(null, 3))
        assertTrue(dock.withRemoved(null, c).withRemoved(null, app).entries.isEmpty())
    }

    // What a drag from the list outlines is where the drop then puts it.
    @Test
    fun `an app from the list lands in the first empty cell, else after the last`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, b)
        assertEquals(2, dock.landingColumn(null, folder, 4))
        assertEquals(1, dock.withAdded(null, c).withRemoved(null, b).landingColumn(null, folder, 3))
        // A widget takes its width.
        val wide = DrawerDock().withWidget(null, DrawerDock.widgetKey(7), 2, 4)
        assertEquals(2, wide.landingColumn(null, app, 3))
        assertNull(wide.landingColumn(null, app, 2))
    }

    @Test
    fun `a full dock has no cell for another app, and one there already keeps its own`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, b)
        assertNull(dock.landingColumn(null, folder, 2))
        assertEquals(1, dock.landingColumn(null, b, 2))
        // An empty cell while others wait past the columns: full, as isFull has it.
        val narrow = dock.withAdded(null, c).withAdded(null, folder).withRemoved(null, b)
        assertTrue(narrow.isFull(null, 3))
        assertNull(narrow.landingColumn(null, b, 3))
    }

    @Test
    fun `a drag in a narrower drawer keeps the entries it can't show`() {
        // Filled with four in a wide drawer, now three columns wide.
        val dock = DrawerDock().withAdded(null, app).withAdded(null, b).withAdded(null, c).withAdded(null, folder)
        val dragged = dock.withPlaced(null, app, 1, 3)
        assertEquals(listOf(b, app, c), dragged.cells(null, 3))
        assertEquals(listOf(b, app, c, folder), dragged.entriesFor(null))
    }

    @Test
    fun `the entries past a wide widget wait, and gaps stay apart`() {
        val widget = DrawerDock.widgetKey(7)
        val dock = DrawerDock().withAdded(null, app).withWidget(null, widget, 2, 4).withAdded(null, b)
            .withPlaced(null, c, 5, 6)
        // Three columns: the app and the widget; b, the gap and c wait.
        assertEquals(2, dock.fitting(null, 3))
        val dragged = dock.withPlaced(null, widget, 0, 3)
        assertEquals(listOf(widget, widget, app), dragged.cells(null, 3))
        assertEquals(listOf(widget, app, b, c), dragged.entriesFor(null).filterNot(DrawerDock::isGap))
        val keys = dragged.entriesFor(null)
        assertEquals(keys.size, keys.distinct().size)
    }

    @Test
    fun `the overflow is what waits past the columns, without gaps`() {
        val dock = DrawerDock().withAdded(null, app).withAdded(null, b).withPlaced(null, c, 3, 4)
        val keys = dock.entriesFor(null)
        assertEquals(listOf(c), dock.overflow(keys, 2))
        assertTrue(dock.overflow(keys, 4).isEmpty())
    }

    @Test
    fun `the widgets of every scope are known, shown or not`() {
        val dock = DrawerDock(perTab = true).withWidget("a", DrawerDock.widgetKey(7), 2, 4)
            .withAdded("a", app).withWidget("b", DrawerDock.widgetKey(9), 1, 4)
        assertEquals(setOf(7, 9), dock.widgetIds())
        assertEquals(setOf(7, 9), dock.copy(perTab = false).widgetIds())
    }

    // Padding below 0 brings the panel in over its icons, but no further
    // than its bars go; at the ends only inward.
    @Test
    fun paddingIsKeptToWhatItsBarsOffer() {
        val dock = DrawerDock(paddingDp = -40, paddingSideDp = 12)
        assertEquals(-16, com.supernova.launcher.ui.settings.DrawerDockSpacing.vertical(dock))
        assertEquals(0, com.supernova.launcher.ui.settings.DrawerDockSpacing.side(dock))
        assertEquals(-32, com.supernova.launcher.ui.settings.DrawerDockSpacing.side(dock.copy(paddingSideDp = -50)))
    }

    @Test
    fun `an entry keeps its own gestures, read as a home icon's are`() {
        val dock = DrawerDock().withAdded(null, app)
            .withGesture(app, IconGesture.UP, "com.b/com.b.Main@0", "B")
            .withGesture(app, IconGesture.DOUBLE_TAP, "action:x", "X")
        assertEquals(DockGesture("com.b/com.b.Main@0", "B"), dock.gestureOf(app, IconGesture.UP))
        val item = dock.gestureItem(app, userSerial = 3)
        assertEquals(setOf(IconGesture.UP, IconGesture.DOUBLE_TAP), item.boundGestures)
        assertEquals("B", item.gestureLabel(IconGesture.UP))
        assertEquals(3L, item.userSerial)
        assertEquals(app, DockGesture.keyOf(item.id))
        assertNull(DockGesture.keyOf("some-home-item"))
    }

    @Test
    fun `a gesture cleared, or its entry removed, leaves nothing behind`() {
        val bound = DrawerDock().withAdded(null, app).withGesture(app, IconGesture.UP, "t", "T")
        assertTrue(bound.withGesture(app, IconGesture.UP, null, null).gestures.isEmpty())
        assertTrue(bound.withRemoved(null, app).gestures.isEmpty())
        // Stored and read back with the rest.
        val extras = DrawerExtras(dock = bound)
        assertEquals(extras, DrawerExtras.decode(extras.encode()))
    }

    @Test
    fun `an edit sheet's gestures land together, the ones it left alone kept`() {
        val dock = DrawerDock().withAdded(null, app)
            .withGesture(app, IconGesture.UP, "t", "T")
            .withGesture(app, IconGesture.DOWN, "d", "D")
        val saved = dock.withGestures(
            app,
            mapOf(
                IconGesture.UP to GesturePick.NONE,
                IconGesture.LEFT to GesturePick("l", "L"),
                IconGesture.DOUBLE_TAP to GesturePick("x", "X")
            )
        )
        assertNull(saved.gestureOf(app, IconGesture.UP))
        assertEquals(DockGesture("d", "D"), saved.gestureOf(app, IconGesture.DOWN))
        assertEquals(DockGesture("l", "L"), saved.gestureOf(app, IconGesture.LEFT))
        assertEquals(DockGesture("x", "X"), saved.gestureOf(app, IconGesture.DOUBLE_TAP))
    }

    @Test
    fun `swipe to open folder is kept per folder, and its swipe up is the folder's own`() {
        val folder = DrawerDock.folderKey("games")
        val dock = DrawerDock().withAdded(null, folder).withSwipeOpen(folder, true)
        assertTrue(dock.opensOnSwipe(folder))
        assertFalse(dock.opensOnSwipe(app))
        // The touch handling reads it as a home folder with the switch on;
        // the action picker's item stays a plain one.
        val opening = dock.gestureItem(folder, opens = true)
        assertEquals(ItemType.FOLDER, opening.itemType)
        assertEquals(setOf(IconGesture.UP), opening.boundGestures)
        assertTrue(dock.gestureItem(folder).boundGestures.isEmpty())
        // A folder either way, so its picker offers Open folder.
        assertEquals(ItemType.FOLDER, dock.gestureItem(folder).itemType)
        assertEquals(ItemType.APP, dock.gestureItem(app).itemType)
        // Off again, or its entry gone, leaves nothing behind.
        assertTrue(dock.withSwipeOpen(folder, false).swipeOpen.isEmpty())
        assertTrue(dock.withRemoved(null, folder).swipeOpen.isEmpty())
        // Stored and read back with the rest, and off for a dock stored before it.
        val extras = DrawerExtras(dock = dock)
        assertEquals(extras, DrawerExtras.decode(extras.encode()))
        assertTrue(DrawerExtras.decode("{\"dock\":{\"enabled\":true}}").dock.swipeOpen.isEmpty())
    }

    // The long-press menu's arrow is on until set off, also for extras
    // stored before it could be, and off is kept.
    @Test
    fun theMenusArrowIsOnUntilSetOff() {
        assertTrue(DrawerExtras().menuArrow)
        assertTrue(DrawerExtras.decode(DrawerExtras(locked = true).encode()).menuArrow)
        assertTrue(DrawerExtras.decode("{\"locked\":true}").menuArrow)
        assertFalse(DrawerExtras.decode(DrawerExtras(menuArrow = false).encode()).menuArrow)
    }

    // The long-press menu's scroll hint is on, a soft edge, until changed; a
    // style this build doesn't know (a newer backup's) is the soft edge too.
    @Test
    fun theMenusScrollHintIsASoftEdgeUntilChanged() {
        val before = DrawerExtras.decode("{\"locked\":true}")
        assertTrue(before.menuScrollHint)
        assertEquals(MenuHintLook.SOFT_EDGE, before.menuHintLook)
        assertTrue(before.locked)
        val set = DrawerExtras(menuScrollHint = false, menuHintLook = MenuHintLook.SCROLLBAR)
        assertEquals(set, DrawerExtras.decode(set.encode()))
        val newer = DrawerExtras.decode("{\"locked\":true,\"menuHintLook\":\"SPARKLES\"}")
        assertEquals(MenuHintLook.SOFT_EDGE, newer.menuHintLook)
        assertTrue(newer.locked)
    }

    // A folder grows out of its icon until changed, and for an animation this
    // build doesn't know.
    @Test
    fun aFolderGrowsOutOfItsIconUntilChanged() {
        assertEquals(FolderAnimation.GROW, DrawerExtras.decode("{\"locked\":true}").folderAnimation)
        FolderAnimation.entries.forEach {
            assertEquals(it, DrawerExtras.decode(DrawerExtras(folderAnimation = it).encode()).folderAnimation)
        }
        val newer = DrawerExtras.decode("{\"locked\":true,\"folderAnimation\":\"ORIGAMI\"}")
        assertEquals(FolderAnimation.GROW, newer.folderAnimation)
    }

    // The menu grows, as it always did, until another animation is picked, or
    // one this build doesn't know was (a newer backup's).
    @Test
    fun theMenuGrowsUntilAnotherAnimationIsPicked() {
        assertEquals(MenuAnimation.GROW, DrawerExtras.decode("{\"locked\":true}").menuAnimation)
        val set = DrawerExtras(menuAnimation = MenuAnimation.ROWS)
        assertEquals(set, DrawerExtras.decode(set.encode()))
        val newer = DrawerExtras.decode("{\"locked\":true,\"menuAnimation\":\"SPARKLES\"}")
        assertEquals(MenuAnimation.GROW, newer.menuAnimation)
        assertTrue(newer.locked)
    }

    // Notification dots are just there until they are set to move.
    @Test
    fun badgesStandStillUntilAnimated() {
        assertFalse(DrawerExtras.decode("{\"locked\":true}").badgePops)
        assertTrue(DrawerExtras.decode(DrawerExtras(badgePops = true).encode()).badgePops)
    }

    // The home page's dot is like the others until marked (Supernova #687).
    @Test
    fun theHomePagesDotIsPlainUntilMarked() {
        assertFalse(DrawerExtras().indicatorHome)
        assertFalse(DrawerExtras.decode("{\"locked\":true}").indicatorHome)
        assertTrue(DrawerExtras.decode(DrawerExtras(indicatorHome = true).encode()).indicatorHome)
    }

    // An entry's extras are by key, one for every tab's dock that holds it:
    // taking it out of one dock leaves them to the other.
    @Test
    fun `an entry in two tabs' docks keeps its extras until the last is gone`() {
        val folder = DrawerDock.folderKey("g1")
        val dock = DrawerDock(perTab = true).withAdded(null, folder).withAdded("work", folder)
            .withSwipeOpen(folder, true)
        val one = dock.withRemoved(null, folder)
        assertTrue(one.opensOnSwipe(folder))
        assertFalse(one.withRemoved("work", folder).opensOnSwipe(folder))
    }

    // PackageRemoval's twin: the home screen loses an uninstalled app's
    // icons, and so does the drawer dock, in every tab's dock at once.
    @Test
    fun `an uninstalled app leaves every dock, its cell empty and its extras gone`() {
        val other = DrawerDock.appKey(0, "com.b", "com.b.Main")
        val second = DrawerDock.appKey(0, "com.a", "com.a.Second")
        val shortcut = DrawerDock.shortcutKey(0, "com.a", "chat/42")
        val dock = DrawerDock(perTab = true)
            .withAdded(null, app).withAdded(null, other).withShortcut(null, shortcut, "Chat")
            .withAdded("work", second).withAdded("work", folder)
            .let { dock ->
                val swipe = { target: String -> mapOf("UP" to DockGesture(target)) }
                dock.copy(gestures = mapOf(app to swipe("x"), other to swipe("y")))
            }

        val left = dock.withoutPackage(0, "com.a")

        assertEquals(listOf(null, other), left.cells(null, 3).take(2))
        assertEquals(listOf(DrawerDock.gapKey(0), other), left.entriesFor(null))
        assertEquals(listOf(DrawerDock.gapKey(0), folder), left.entriesFor("work"))
        assertTrue(left.names.isEmpty())
        assertEquals(setOf(other), left.gestures.keys)
        assertFalse(left.isFull(null, 2))
    }

    @Test
    fun `only that app of that profile leaves, and a dock of nothing else is gone`() {
        val work = DrawerDock.appKey(10, "com.a", "com.a.Main")
        val longer = DrawerDock.appKey(0, "com.a.beta", "com.a.beta.Main")
        val dock = DrawerDock().withAdded(null, app).withAdded(null, work).withAdded(null, longer)

        assertEquals(listOf(DrawerDock.gapKey(0), work, longer), dock.withoutPackage(0, "com.a").entriesFor(null))
        assertEquals(dock, dock.withoutPackage(0, "com.c"))
        assertTrue(DrawerDock().withAdded(null, app).withoutPackage(0, "com.a").entries.isEmpty())
    }

    // What a missed uninstall is looked for among, and cleared by.
    @Test
    fun `the apps a dock holds are known by package, and several leave at once`() {
        val chat = DrawerDock.shortcutKey(10, "com.b", "chat/1")
        val dock = DrawerDock(perTab = true).withAdded(null, app).withAdded(null, folder)
            .withAdded("work", chat).withAdded("work", DrawerDock.widgetKey(7))

        assertEquals(setOf("com.a" to 0L, "com.b" to 10L), dock.packages())

        val left = dock.withoutPackages(listOf("com.a" to 0L, "com.b" to 10L, "com.c" to 0L))
        assertEquals(listOf(DrawerDock.gapKey(0), folder), left.entriesFor(null))
        assertEquals(listOf(DrawerDock.gapKey(0), DrawerDock.widgetKey(7)), left.entriesFor("work"))
        assertTrue(left.packages().isEmpty())
    }

    // One such key threw, and the search for apps that are gone then failed at every scan.
    @Test
    fun `a dock key that is no app's names no package`() {
        val dock = DrawerDock().with(null, listOf("app:broken", app))
        assertEquals(setOf("com.a" to 0L), dock.packages())
    }
}
