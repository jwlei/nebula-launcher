package com.jwlei.nebula.data

import org.junit.Assert.assertEquals
import org.junit.Test

class SkippedAppsTest {

    private fun item(pkg: String, label: String, type: ItemType = ItemType.APP) =
        LauncherItem(id = "$pkg/$label", itemType = type, packageName = pkg, label = label)

    private fun app(name: String, pkg: String = name, serial: Long = 0L) = SkippedApp(pkg, serial, name)

    private fun names(apps: List<SkippedApp>) = apps.map { it.name }

    @Test
    fun anAppInSeveralPlacesIsNamedOnce() {
        val skipped = listOf(item("maps", "Maps"), item("mail", "Mail"), item("maps", "Maps"))
        assertEquals(listOf("Maps", "Mail"), names(SkippedApps.appsOf(skipped)))
    }

    @Test
    fun anAppIsNamedByItsIconRatherThanItsShortcut() {
        val skipped = listOf(item("mail", "New message", ItemType.SHORTCUT), item("mail", "Mail"))
        assertEquals(listOf("Mail"), names(SkippedApps.appsOf(skipped)))
        assertEquals(listOf("New message"), names(SkippedApps.appsOf(skipped.take(1))))
    }

    @Test
    fun anAppWithNoNameInTheBackupIsNamedByItsPackage() {
        assertEquals(listOf("com.mail"), names(SkippedApps.appsOf(listOf(item("com.mail", " ")))))
    }

    @Test
    fun appsOfOneNameAreCountedApartAndAnAppsIconAndWidgetTogether() {
        val icons = listOf(app("Calendar", "com.a"), app("Calendar", "com.b"), app("Calendar", "com.a", serial = 10L))
        val widgets = listOf(app("Month view", "com.a"))
        assertEquals(icons, SkippedApps.told(icons + widgets, emptySet()))
    }

    // The preview comes before the lock is asked for.
    @Test
    fun aPrivateOrHiddenAppIsCountedAndNeverNamed() {
        val prefs = LauncherPrefs(
            privacy = PrivacyPrefs(lockedApps = setOf("0/com.bank/Main"), hiddenApps = setOf("0/com.dating/Main"))
        )
        val apps = listOf(app("Bank", "com.bank"), app("Maps", "com.maps"), app("Dating", "com.dating"))
        val told = SkippedApps.told(apps, SkippedApps.unnamed(prefs))
        assertEquals(listOf(null, "Maps", null), names(told))
        assertEquals("Maps +2", SkippedApps.line(told))
        assertEquals("", SkippedApps.line(told.filter { it.name == null }))
    }

    @Test
    fun aPrivateAppIsStillNamedInAnotherProfile() {
        val work = listOf(app("Bank", "com.bank", serial = 10L))
        assertEquals(work, SkippedApps.told(work, setOf("0/com.bank/Main")))
    }

    @Test
    fun aFewAreNamedAndTheRestCounted() {
        assertEquals("A, B, C", SkippedApps.line(listOf("A", "B", "C").map { app(it) }))
        assertEquals("A, B, C +2", SkippedApps.line(listOf("A", "B", "C", "D", "E").map { app(it) }))
    }
}
