package com.supernova.launcher.data

import android.content.pm.ApplicationInfo

// Category buckets for Smart Folders. Localized display names live in
// EnumLabels (the data layer stays resource-free). [key] is what the store
// knows a category's folder by, as its id and once the user has deleted it,
// so both hold in any language. It is the English name, which was the id
// before there were other languages: never change or translate one.
enum class SmartCategory(val key: String) {
    GAMES("Games"),
    // Music and video together.
    ENTERTAINMENT("Entertainment"),
    IMAGE("Photos"),
    SOCIAL("Social"),
    NEWS("News"),
    MAPS("Travel"),
    PRODUCTIVITY("Productivity"),
    FINANCE("Finance"),
    // Nebula: the ones since, few and broad. None is made before the user has
    // ticked it in the Smart folders sheet (DrawerExtras.smartConfirmed).
    SHOPPING("Shopping"),
    HEALTH("Health"),
    TOOLS("Tools");

    val original: Boolean get() = ordinal <= FINANCE.ordinal
}

// Resolves an app to a Smart Folder category: the curated package-prefix map
// wins (it covers apps that never set ApplicationInfo.category, and fixes a
// few that set it oddly), then the manifest category.
object AppCategories {

    // Prefix -> category. Matched by "package startsWith prefix"; keep
    // prefixes specific enough not to swallow unrelated vendors.
    private val prefixMap: List<Pair<String, SmartCategory>> = listOf(
        // Social / messaging
        "com.whatsapp" to SmartCategory.SOCIAL,
        "org.telegram" to SmartCategory.SOCIAL,
        "com.instagram" to SmartCategory.SOCIAL,
        "com.facebook.katana" to SmartCategory.SOCIAL,
        "com.facebook.lite" to SmartCategory.SOCIAL,
        "com.facebook.orca" to SmartCategory.SOCIAL,
        "com.snapchat" to SmartCategory.SOCIAL,
        "com.twitter" to SmartCategory.SOCIAL,
        "com.zhiliaoapp.musically" to SmartCategory.SOCIAL,
        "com.linkedin" to SmartCategory.SOCIAL,
        "com.reddit" to SmartCategory.SOCIAL,
        "com.discord" to SmartCategory.SOCIAL,
        "org.thoughtcrime.securesms" to SmartCategory.SOCIAL,
        "com.pinterest" to SmartCategory.SOCIAL,
        "jp.naver.line" to SmartCategory.SOCIAL,
        "com.google.android.apps.tachyon" to SmartCategory.SOCIAL,
        "com.google.android.apps.meetings" to SmartCategory.SOCIAL,
        "com.google.android.apps.messaging" to SmartCategory.SOCIAL,
        "com.samsung.android.messaging" to SmartCategory.SOCIAL,
        // Entertainment: music
        "com.spotify" to SmartCategory.ENTERTAINMENT,
        "com.google.android.apps.youtube.music" to SmartCategory.ENTERTAINMENT,
        "com.amazon.mp3" to SmartCategory.ENTERTAINMENT,
        "com.soundcloud" to SmartCategory.ENTERTAINMENT,
        "com.gaana" to SmartCategory.ENTERTAINMENT,
        "com.jio.media.jiobeats" to SmartCategory.ENTERTAINMENT,
        "com.shazam" to SmartCategory.ENTERTAINMENT,
        // Entertainment: video
        "com.google.android.youtube" to SmartCategory.ENTERTAINMENT,
        "com.netflix" to SmartCategory.ENTERTAINMENT,
        "com.amazon.avod" to SmartCategory.ENTERTAINMENT,
        "com.disney" to SmartCategory.ENTERTAINMENT,
        "com.hotstar" to SmartCategory.ENTERTAINMENT,
        "in.startv.hotstar" to SmartCategory.ENTERTAINMENT,
        "com.mxtech.videoplayer" to SmartCategory.ENTERTAINMENT,
        "org.videolan.vlc" to SmartCategory.ENTERTAINMENT,
        "tv.twitch" to SmartCategory.ENTERTAINMENT,
        // Image / camera
        "com.google.android.apps.photos" to SmartCategory.IMAGE,
        "com.adobe.lrmobile" to SmartCategory.IMAGE,
        "com.vsco" to SmartCategory.IMAGE,
        "com.canva.editor" to SmartCategory.IMAGE,
        // News
        "com.google.android.apps.magazines" to SmartCategory.NEWS,
        "flipboard.app" to SmartCategory.NEWS,
        "com.dailyhunt" to SmartCategory.NEWS,
        "bbc.mobile.news" to SmartCategory.NEWS,
        // Maps / travel
        "com.google.android.apps.maps" to SmartCategory.MAPS,
        "com.waze" to SmartCategory.MAPS,
        "com.ubercab" to SmartCategory.MAPS,
        "com.olacabs" to SmartCategory.MAPS,
        "in.redbus" to SmartCategory.MAPS,
        "com.rapido" to SmartCategory.MAPS,
        // Productivity
        "com.google.android.apps.docs" to SmartCategory.PRODUCTIVITY,
        "com.google.android.keep" to SmartCategory.PRODUCTIVITY,
        "com.google.android.calendar" to SmartCategory.PRODUCTIVITY,
        "com.google.android.gm" to SmartCategory.PRODUCTIVITY,
        "com.microsoft.office" to SmartCategory.PRODUCTIVITY,
        "com.microsoft.teams" to SmartCategory.PRODUCTIVITY,
        "com.todoist" to SmartCategory.PRODUCTIVITY,
        "com.notion.id" to SmartCategory.PRODUCTIVITY,
        "com.evernote" to SmartCategory.PRODUCTIVITY,
        "com.slack" to SmartCategory.PRODUCTIVITY,
        "us.zoom" to SmartCategory.PRODUCTIVITY,
        // Finance / banking / UPI
        "com.phonepe" to SmartCategory.FINANCE,
        "net.one97.paytm" to SmartCategory.FINANCE,
        "com.google.android.apps.nbu.paisa" to SmartCategory.FINANCE,
        "in.org.npci.upiapp" to SmartCategory.FINANCE,
        "com.sbi." to SmartCategory.FINANCE,
        "com.icicibank" to SmartCategory.FINANCE,
        "com.snapwork.hdfc" to SmartCategory.FINANCE,
        "com.axis.mobile" to SmartCategory.FINANCE,
        "com.paypal" to SmartCategory.FINANCE,
        "com.venmo" to SmartCategory.FINANCE,
        "com.revolut" to SmartCategory.FINANCE,
        "com.coinbase" to SmartCategory.FINANCE,
        "com.zerodha" to SmartCategory.FINANCE,
        "in.zerodha" to SmartCategory.FINANCE,
        "com.groww" to SmartCategory.FINANCE
    )

    // systemCategory is ApplicationInfo.category (CATEGORY_UNDEFINED when the
    // manifest doesn't declare one). Returns null when the app fits nowhere.
    fun categoryOf(packageName: String, systemCategory: Int): SmartCategory? {
        prefixMap.firstOrNull { packageName.startsWith(it.first) }?.let { return it.second }
        return when (systemCategory) {
            ApplicationInfo.CATEGORY_GAME -> SmartCategory.GAMES
            ApplicationInfo.CATEGORY_AUDIO -> SmartCategory.ENTERTAINMENT
            ApplicationInfo.CATEGORY_VIDEO -> SmartCategory.ENTERTAINMENT
            ApplicationInfo.CATEGORY_IMAGE -> SmartCategory.IMAGE
            ApplicationInfo.CATEGORY_SOCIAL -> SmartCategory.SOCIAL
            ApplicationInfo.CATEGORY_NEWS -> SmartCategory.NEWS
            ApplicationInfo.CATEGORY_MAPS -> SmartCategory.MAPS
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> SmartCategory.PRODUCTIVITY
            else -> null
        }
    }

    // Nebula: with the newer categories. An app that already had a category
    // keeps it; any other goes by the names Nebula knows itself, then by the
    // lists that ship with the app (BundledCategories). Null when it is of no
    // broad kind, rather than in a small folder of its own.
    fun categoryOf(packageName: String, systemCategory: Int, bundled: Map<String, SmartCategory>): SmartCategory? =
        categoryOf(packageName, systemCategory)
            ?: known.firstOrNull { packageName.startsWith(it.first) }?.second
            ?: bundled[packageName]

    // Nebula: prefixes as in prefixMap, of well-known and preinstalled apps
    // the bundled lists leave out.
    private val known: List<Pair<String, SmartCategory>> = listOf(
        // Messengers
        "com.viber.voip" to SmartCategory.SOCIAL,
        "com.skype.raider" to SmartCategory.SOCIAL,
        "com.kakao.talk" to SmartCategory.SOCIAL,
        "com.tencent.mm" to SmartCategory.SOCIAL,
        "ch.threema.app" to SmartCategory.SOCIAL,
        "com.imo.android.imoim" to SmartCategory.SOCIAL,
        // Shopping
        "com.einnovation.temu" to SmartCategory.SHOPPING,
        "com.walmart.android" to SmartCategory.SHOPPING,
        "com.target.ui" to SmartCategory.SHOPPING,
        "com.ingka.ikea.app" to SmartCategory.SHOPPING,
        "com.flipkart.android" to SmartCategory.SHOPPING,
        "com.myntra.android" to SmartCategory.SHOPPING,
        "no.finn.android" to SmartCategory.SHOPPING,
        "com.klarna.android" to SmartCategory.SHOPPING,
        // Health and fitness
        "com.google.android.apps.healthdata" to SmartCategory.HEALTH,
        "com.nike.plusgps" to SmartCategory.HEALTH,
        "com.whoop.android" to SmartCategory.HEALTH,
        "com.ouraring.oura" to SmartCategory.HEALTH,
        "com.withings.wiscale2" to SmartCategory.HEALTH,
        "com.urbandroid.sleep" to SmartCategory.HEALTH,
        // Tools: browsers
        "com.android.chrome" to SmartCategory.TOOLS,
        "org.mozilla.firefox" to SmartCategory.TOOLS,
        "org.mozilla.focus" to SmartCategory.TOOLS,
        "com.brave.browser" to SmartCategory.TOOLS,
        "com.microsoft.emmx" to SmartCategory.TOOLS,
        "com.opera." to SmartCategory.TOOLS,
        "com.sec.android.app.sbrowser" to SmartCategory.TOOLS,
        "com.vivaldi.browser" to SmartCategory.TOOLS,
        "com.ecosia.android" to SmartCategory.TOOLS,
        // Tools: the phone's own, app stores, passwords and VPNs
        "com.android.vending" to SmartCategory.TOOLS,
        "com.android.settings" to SmartCategory.TOOLS,
        "com.google.android.deskclock" to SmartCategory.TOOLS,
        "com.sec.android.app.clockpackage" to SmartCategory.TOOLS,
        "com.google.android.calculator" to SmartCategory.TOOLS,
        "com.google.android.apps.nbu.files" to SmartCategory.TOOLS,
        "com.sec.android.app.myfiles" to SmartCategory.TOOLS,
        "com.google.android.googlequicksearchbox" to SmartCategory.TOOLS,
        "com.google.android.apps.safetyhub" to SmartCategory.TOOLS,
        "com.google.android.apps.recorder" to SmartCategory.TOOLS,
        "com.sec.android.app.samsungapps" to SmartCategory.TOOLS,
        "org.fdroid.fdroid" to SmartCategory.TOOLS,
        "com.aurora.store" to SmartCategory.TOOLS,
        "com.x8bit.bitwarden" to SmartCategory.TOOLS,
        "ch.protonvpn.android" to SmartCategory.TOOLS,
        "net.mullvad.mullvadvpn" to SmartCategory.TOOLS,
        "com.wireguard.android" to SmartCategory.TOOLS,
        "com.tailscale.ipn" to SmartCategory.TOOLS
    )
}
