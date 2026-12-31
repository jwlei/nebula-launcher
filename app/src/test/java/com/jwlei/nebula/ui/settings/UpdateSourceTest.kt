package com.jwlei.nebula.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

// Which app Check for updates opens, by the app that installed Nebula.
class UpdateSourceTest {

    private val stores = setOf("com.android.vending", "org.fdroid.fdroid", "com.looker.droidify")

    private fun source(installer: String?) = UpdateCheck.sourceOf(installer) { it in stores }

    @Test
    fun aStoreOpensItself() {
        stores.forEach { assertEquals(it, source(it)) }
    }

    @Test
    fun obtainiumOpensItselfWithoutHavingAppPages() {
        listOf("dev.imranr.obtainium", "dev.imranr.obtainium.fdroid").forEach { assertEquals(it, source(it)) }
    }

    @Test
    fun anApkPutOnByHandGoesToGitHub() {
        assertNull(source(null))
        assertNull(source("com.google.android.apps.nbu.files"))
    }
}
