package com.supernova.launcher.search

import org.junit.Assert.assertEquals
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
}
