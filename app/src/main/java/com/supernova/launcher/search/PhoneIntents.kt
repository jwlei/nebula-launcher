package com.supernova.launcher.search

import android.content.Intent
import android.net.Uri

// Nebula: the dialer and the message app with a number filled in, for a
// contact's buttons and a number typed in search. Neither calls nor sends
// anything by itself, so neither needs a permission.
internal object PhoneIntents {

    fun dial(number: String): Intent = Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null))

    fun message(number: String): Intent = Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", number, null))
}
