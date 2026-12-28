package com.supernova.launcher.ui

import android.content.Context
import android.content.Intent
import androidx.core.content.edit
import java.security.MessageDigest
import java.util.UUID

// Nebula: intents the home screen takes only from Nebula itself (the
// new-wallpaper notification's tap, Settings' Add widget and Fine positioning).
// The home activity is exported, so any app could send the same action or
// extra; these carry a secret kept in Nebula's private storage, which no other
// app can read.
// Kept on disk, not per process: a notification posted before the process
// was killed still works once it comes back.
object OwnIntents {

    private const val EXTRA_TOKEN = "com.jwlei.nebula.extra.OWN_TOKEN"
    private const val STORE = "nebula_own_intents"
    private const val KEY = "token"

    @Volatile
    private var token: String? = null

    fun sign(context: Context, intent: Intent): Intent = intent.putExtra(EXTRA_TOKEN, token(context))

    fun isOwn(context: Context, intent: Intent): Boolean =
        matches(runCatching { intent.getStringExtra(EXTRA_TOKEN) }.getOrNull(), token(context))

    // In constant time, so the secret can't be guessed a character at a time.
    internal fun matches(sent: String?, own: String): Boolean =
        sent != null && MessageDigest.isEqual(sent.toByteArray(), own.toByteArray())

    @Synchronized
    private fun token(context: Context): String = token ?: run {
        val store = context.getSharedPreferences(STORE, Context.MODE_PRIVATE)
        val made = store.getString(KEY, null)
            ?: UUID.randomUUID().toString().also { store.edit { putString(KEY, it) } }
        made.also { token = it }
    }
}
