package com.supernova.launcher.ui

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import com.supernova.launcher.R
import com.supernova.launcher.runLogged

// A search bar's mic. The speech recognizer only answers a caller waiting
// for a result (started plainly, as the mic used to be, it showed nothing),
// so the launcher listens and types what was said into its own search. Where
// nothing can take the words back, the phone's voice web search opens.
object VoiceSearch {

    // The launcher: it takes the recognizer's answer back and searches it.
    interface Host {
        fun startVoiceSearch()
    }

    fun start(context: Context) {
        // Nebula: the app that listens may be a private one.
        val listeners = listOf(listenIntent(), Intent(RecognizerIntent.ACTION_WEB_SEARCH))
        if (!guard(context, listeners) { listen(context) }) listen(context)
    }

    // Nebula: PackageLock's guard for a start that tries one intent after
    // another: the app of the first that resolves. True when it took over.
    fun guard(context: Context, intents: List<Intent>, open: () -> Unit): Boolean =
        PackageLock.guardPackage(context, intents.firstNotNullOfOrNull { PackageLock.targetOf(context, it) }, open)

    private fun listen(context: Context) {
        host(context)?.startVoiceSearch() ?: webSearch(context)
    }

    // The voice web search of whichever app offers one.
    fun webSearch(context: Context) {
        runLogged("start voice search") {
            context.startActivity(Intent(RecognizerIntent.ACTION_WEB_SEARCH))
        }.onFailure { unavailable(context) }
    }

    // Nebula: nothing here listens, said as the Voice search gesture says it.
    fun unavailable(context: Context) =
        Toast.makeText(context, R.string.voice_search_unavailable, Toast.LENGTH_SHORT).show()

    // What the launcher asks the recognizer for: free speech.
    fun listenIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)

    // The first thing heard, if anything was.
    fun heard(data: Intent?): String? =
        data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }

    private fun host(context: Context): Host? {
        var current: Context? = context
        while (current != null) {
            if (current is Host) return current
            current = (current as? ContextWrapper)?.baseContext
        }
        return null
    }
}
