package com.supernova.launcher

import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.supernova.launcher.search.ContactAction
import org.junit.Assert.assertEquals
import org.junit.runner.RunWith
import org.junit.Test

@RunWith(AndroidJUnit4::class)
class ContactIntentTest {
    @Test
    fun messageUsesOneInternationalRecipientWithoutExtension() {
        val intent = ContactAction.message("+1 (202) 555-0123,45").intent()
        assertEquals(Intent.ACTION_SENDTO, intent.action)
        val uri = requireNotNull(intent.data)
        assertEquals("smsto", uri.scheme)
        assertEquals("+12025550123", uri.schemeSpecificPart)
    }
}
