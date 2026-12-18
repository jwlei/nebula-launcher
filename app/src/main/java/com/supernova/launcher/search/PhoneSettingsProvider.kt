package com.supernova.launcher.search

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.supernova.launcher.R

// Nebula: Android's own settings pages in search, "bluetooth" or "headphones"
// opening the phone's Bluetooth page. Nebula's own are SettingsSearchIndex's.
class PhoneSettingsProvider(private val context: Context) : SearchProvider {

    override val id: String = ID

    override fun search(query: String): List<SearchResult> =
        PhoneSettings.match(query, PAGES) { page -> context.getString(page.title) to context.getString(page.words) }
            .asSequence()
            .map { page ->
                // A plain glyph the row tints: the Settings action's tile has
                // a background, which the tint filled into a blank disc.
                SearchResult.Action(
                    id = page.action, label = context.getString(page.title), icon = R.drawable.ic_tab_settings,
                    intent = Intent(page.action), detail = context.getString(R.string.phone_settings)
                )
            }
            .filter { OpenPages.opens(context, it.intent) }
            .take(MAX_ROWS)
            .toList()

    private class Page(val action: String, val title: Int, val words: Int)

    companion object {
        const val ID = "phone_settings"
        private const val MAX_ROWS = 3

        // Those Android has no public name for are there on most phones, and
        // left out where they aren't (OpenPages).
        private val PAGES = listOf(
            Page(Settings.ACTION_WIFI_SETTINGS, R.string.phone_wifi, R.string.phone_wifi_words),
            Page(Settings.ACTION_BLUETOOTH_SETTINGS, R.string.phone_bluetooth, R.string.phone_bluetooth_words),
            Page(Settings.ACTION_NETWORK_OPERATOR_SETTINGS, R.string.phone_mobile, R.string.phone_mobile_words),
            Page(Settings.ACTION_DATA_ROAMING_SETTINGS, R.string.phone_roaming, R.string.phone_roaming_words),
            Page(Settings.ACTION_DATA_USAGE_SETTINGS, R.string.phone_data, R.string.phone_data_words),
            Page("android.settings.TETHER_SETTINGS", R.string.phone_hotspot, R.string.phone_hotspot_words),
            Page(Settings.ACTION_AIRPLANE_MODE_SETTINGS, R.string.phone_airplane, R.string.phone_airplane_words),
            Page(Settings.ACTION_VPN_SETTINGS, R.string.phone_vpn, R.string.phone_vpn_words),
            Page(Settings.ACTION_NFC_SETTINGS, R.string.phone_nfc, R.string.phone_nfc_words),
            Page(Settings.ACTION_CAST_SETTINGS, R.string.phone_cast, R.string.phone_cast_words),
            Page(Settings.ACTION_PRINT_SETTINGS, R.string.phone_print, R.string.phone_print_words),
            Page(Settings.ACTION_DISPLAY_SETTINGS, R.string.phone_display, R.string.phone_display_words),
            Page("android.settings.DARK_THEME_SETTINGS", R.string.phone_dark, R.string.phone_dark_words),
            Page(Settings.ACTION_NIGHT_DISPLAY_SETTINGS, R.string.phone_night, R.string.phone_night_words),
            Page(Settings.ACTION_SOUND_SETTINGS, R.string.phone_sound, R.string.phone_sound_words),
            Page(
                "android.settings.NOTIFICATION_SETTINGS",
                R.string.phone_notifications, R.string.phone_notifications_words
            ),
            Page("android.settings.ZEN_MODE_SETTINGS", R.string.phone_dnd, R.string.phone_dnd_words),
            Page(Intent.ACTION_POWER_USAGE_SUMMARY, R.string.phone_battery, R.string.phone_battery_words),
            Page(Settings.ACTION_BATTERY_SAVER_SETTINGS, R.string.phone_saver, R.string.phone_saver_words),
            Page(Settings.ACTION_INTERNAL_STORAGE_SETTINGS, R.string.phone_storage, R.string.phone_storage_words),
            Page(Settings.ACTION_APPLICATION_SETTINGS, R.string.phone_apps, R.string.phone_apps_words),
            Page(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS, R.string.phone_defaults, R.string.phone_defaults_words),
            Page(Settings.ACTION_LOCATION_SOURCE_SETTINGS, R.string.phone_location, R.string.phone_location_words),
            Page(Settings.ACTION_SECURITY_SETTINGS, R.string.phone_security, R.string.phone_security_words),
            Page(Settings.ACTION_PRIVACY_SETTINGS, R.string.phone_privacy, R.string.phone_privacy_words),
            Page(Settings.ACTION_SYNC_SETTINGS, R.string.phone_accounts, R.string.phone_accounts_words),
            Page(
                Settings.ACTION_ACCESSIBILITY_SETTINGS,
                R.string.phone_accessibility, R.string.phone_accessibility_words
            ),
            Page(Settings.ACTION_INPUT_METHOD_SETTINGS, R.string.phone_keyboard, R.string.phone_keyboard_words),
            Page(Settings.ACTION_LOCALE_SETTINGS, R.string.phone_language, R.string.phone_language_words),
            Page(Settings.ACTION_DATE_SETTINGS, R.string.phone_date, R.string.phone_date_words),
            Page(
                Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,
                R.string.phone_developer, R.string.phone_developer_words
            ),
            Page("android.settings.SYSTEM_UPDATE_SETTINGS", R.string.phone_update, R.string.phone_update_words),
            Page(Settings.ACTION_DEVICE_INFO_SETTINGS, R.string.phone_about, R.string.phone_about_words)
        )
    }
}

// Which pages a query finds: those whose name, or a word of it, it starts, then
// those with such a search word. No typos and no letters from the middle: with
// this many pages, those would be in the way of the apps.
object PhoneSettings {

    private const val MIN_QUERY = 3

    fun <T> match(query: String, pages: List<T>, texts: (T) -> Pair<String, String>): List<T> {
        val text = query.trim()
        if (text.length < MIN_QUERY) return emptyList()
        return pages.mapNotNull { page ->
            val (title, words) = texts(page)
            val rank = rank(title, text) ?: words.split(',').mapNotNull { rank(it.trim(), text) }.minOrNull()
                ?.plus(AppMatcher.TIER_SUBSTRING)
            rank?.let { page to it }
        }.sortedBy { it.second }.map { it.first }
    }

    private fun rank(name: String, query: String): Int? =
        AppMatcher.match(name, query)?.tier?.takeIf { it <= AppMatcher.TIER_WORD_PREFIX }
}
