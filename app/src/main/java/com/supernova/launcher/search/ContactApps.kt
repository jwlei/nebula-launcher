package com.supernova.launcher.search

import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.runLogged

// Nebula: what other apps have put on a contact ("Message +47 ..." of
// WhatsApp, Signal's, Telegram's), read with the contacts themselves and
// opened as the phone's own Contacts app opens them: by viewing the entry,
// which the app that made it answers. No app is named here, so any that adds
// such entries is offered. appFor: the app of a package, null for one search
// doesn't show (a hidden or private one).
internal class ContactApps(private val context: Context, private val appFor: (String) -> LaunchableApp?) {

    // Of these contacts, by contact, each in the order the phone keeps them.
    fun of(contactIds: List<Long>): Map<Long, List<SearchResult.Contact.InApp>> {
        if (contactIds.isEmpty()) return emptyMap()
        // The app is the same for every entry of a kind.
        val apps = HashMap<String, LaunchableApp?>()
        val found = LinkedHashMap<Long, MutableList<SearchResult.Contact.InApp>>()
        runLogged("read other apps' contact entries") {
            context.contentResolver.query(
                ContactsContract.Data.CONTENT_URI, PROJECTION,
                "${ContactsContract.Data.CONTACT_ID} IN (${contactIds.joinToString(",")}) AND " +
                    "${ContactsContract.Data.MIMETYPE} LIKE '$KIND%'",
                null, ContactsContract.Data._ID
            )?.use { rows ->
                while (rows.moveToNext()) {
                    val kind = rows.getString(COLUMN_KIND)
                    val view = Intent(Intent.ACTION_VIEW).setDataAndType(
                        ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, rows.getLong(COLUMN_ID)), kind
                    )
                    val app = apps.getOrPut(kind) { opener(view)?.let(appFor) } ?: continue
                    found.getOrPut(rows.getLong(COLUMN_CONTACT)) { mutableListOf() } += SearchResult.Contact.InApp(
                        app, rows.getString(COLUMN_LABEL)?.takeIf { it.isNotBlank() },
                        view.setPackage(app.packageName), isCall(kind)
                    )
                }
            }
        }
        return found
    }

    // The app that opens it, and lets Nebula: a call may ask for the phone
    // permission, which is only offered where it has been given. Not one that
    // opens every kind there is, and so says nothing of whose entry this is.
    private fun opener(view: Intent): String? {
        val any = openers(Intent(view).setDataAndType(view.data, KIND + "nebula.none")).map { it.packageName }
        return openers(view).firstOrNull { activity ->
            val asks = activity.permission
            activity.exported && activity.packageName !in any &&
                (asks == null || context.checkSelfPermission(asks) == PackageManager.PERMISSION_GRANTED)
        }?.packageName
    }

    private fun openers(view: Intent) =
        context.packageManager.queryIntentActivities(view, PackageManager.MATCH_DEFAULT_ONLY).map { it.activityInfo }

    companion object {
        // An app's own kind of entry; the phone's (a number, a mail address)
        // have a plain name after the slash.
        const val KIND = "vnd.android.cursor.item/vnd."
        const val BUTTONS = 2
        private val CALLS = listOf("call", "video")

        private val PROJECTION = arrayOf(
            ContactsContract.Data._ID, ContactsContract.Data.CONTACT_ID, ContactsContract.Data.MIMETYPE,
            // What the entry is called in Contacts, in the app's own words.
            ContactsContract.Data.DATA3
        )
        private const val COLUMN_ID = 0
        private const val COLUMN_CONTACT = 1
        private const val COLUMN_KIND = 2
        private const val COLUMN_LABEL = 3

        fun isCall(kind: String): Boolean = CALLS.any { it in kind.substringAfterLast('.') }

        // Those beside Call and Message: a chat of each app, the first two.
        fun <T> buttons(entries: List<T>, app: (T) -> Any, call: (T) -> Boolean): List<T> =
            entries.filterNot(call).distinctBy(app).take(BUTTONS)
    }
}
