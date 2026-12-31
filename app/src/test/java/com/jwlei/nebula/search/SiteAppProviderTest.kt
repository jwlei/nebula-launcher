package com.jwlei.nebula.search

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PrivacyPrefs
import com.jwlei.nebula.data.withPrivacy
import com.jwlei.nebula.ui.AppLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNull
import org.junit.Test

// Which app "Open in <app>" offers for a site: the first that isn't a browser.
class SiteAppProviderTest {

    private val browsers = setOf("com.android.chrome", "org.mozilla.firefox")

    @Test
    fun picksTheFirstHandlerThatIsNotABrowser() {
        val handlers = listOf("com.android.chrome", "com.google.android.youtube", "org.mozilla.firefox")
        assertEquals("com.google.android.youtube", SiteAppProvider.pick(handlers, browsers, "nebula"))
    }

    @Test
    fun onlyBrowsersOrNebulaMeansNoRow() {
        assertNull(SiteAppProvider.pick(listOf("com.android.chrome", "nebula"), browsers, "nebula"))
        assertNull(SiteAppProvider.pick(emptyList(), browsers, "nebula"))
    }

    // "Open in YouTube" names the app: left out while it is private, unless
    // Show Private apps in search is on.
    @Test
    fun anOpenInRowLeavesOutAPrivateAppUnlessPrivateAppsShowInSearch() {
        AppLock.relock()
        val prefs = LauncherPrefs(
            privacy = PrivacyPrefs(lockedApps = setOf("0/com.google.android.youtube/com.google.Main"))
        )
        assertTrue(
            SiteAppProvider.hidden(
                prefs.withPrivacy { copy(privateAppsInSearch = false) }, "com.google.android.youtube"
            )
        )
        assertFalse(
            SiteAppProvider.hidden(prefs.withPrivacy { copy(privateAppsInSearch = true) }, "com.google.android.youtube")
        )
        assertFalse(
            SiteAppProvider.hidden(
                prefs.withPrivacy { copy(privateAppsInSearch = false) }, "com.google.android.apps.maps"
            )
        )
    }
}
