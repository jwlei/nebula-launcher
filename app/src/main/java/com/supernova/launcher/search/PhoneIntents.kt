package com.supernova.launcher.search

import android.content.Intent
import android.net.Uri

// Nebula: the dialer with a number filled in, for a contact's Call and a number
// typed in search. It calls nothing by itself, so it needs no permission. The
// message app's is ContactAction.message.
internal object PhoneIntents {

    fun dial(number: String): Intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))
}
