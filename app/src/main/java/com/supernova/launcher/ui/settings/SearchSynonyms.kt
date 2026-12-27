package com.supernova.launcher.ui.settings

// Nebula: everyday words people type into the settings search, each with
// the words the settings themselves use (U25). A typed word is looked for
// as itself and as each word listed for it, in a row's title, page and
// description (SearchMatch). Lowercase, without accents (å stays:
// SettingsSearchIndex.fold). Keep it short: a word listed here should lead to
// the setting it names, not to half the list. Every language's words are in
// the one map: one that isn't the app's finds nothing. English words
// Norwegians type too have the Norwegian beside.
internal object SearchSynonyms {

    val WORDS: Map<String, List<String>> = mapOf(
        // See-through is the opacity, or no background at all.
        "transparent" to listOf("opacity", "background", "opasitet"),
        "see-through" to listOf("opacity", "background"),
        "transparency" to listOf("opacity", "background", "opasitet"),
        "opacity" to listOf("opasitet"),
        "translucent" to listOf("opacity", "blur"),
        "opaque" to listOf("opacity"),
        "frosted" to listOf("blur"),
        "blurry" to listOf("blur"),
        // Sizes.
        "bigger" to listOf("size"),
        "larger" to listOf("size"),
        "smaller" to listOf("size"),
        "big" to listOf("size"),
        "small" to listOf("size"),
        // Hiding: the hidden and private apps, and the labels' switches.
        "hide" to listOf("hidden", "private", "show"),
        "lock" to listOf("private"),
        // A switch off, as the row that says Show or Turn off. What is removed
        // is no longer shown, or is hidden.
        "disable" to listOf("turn off", "show"),
        "remove" to listOf("show", "hide"),
        // An app's name is its label.
        "name" to listOf("label"),
        "names" to listOf("labels"),
        // Getting an earlier setup back.
        "backup" to listOf("sikkerhetskopi"),
        "restore" to listOf("backup", "sikkerhetskopi"),
        "recover" to listOf("backup", "sikkerhetskopi"),
        "snapshot" to listOf("backup", "sikkerhetskopi"),
        // Colours by name, and the British spelling.
        "black" to listOf("dark", "graphite"),
        "white" to listOf("light"),
        "night" to listOf("dark"),
        "colour" to listOf("color"),
        "colours" to listOf("colors"),
        // Shapes.
        "rounded" to listOf("corner"),
        "round" to listOf("corner"),
        "radius" to listOf("corner"),
        // The outline of a surface is its border.
        "outline" to listOf("border"),
        "stroke" to listOf("border", "outline"),
        // Room around things.
        "spacing" to listOf("padding", "margin"),
        "gap" to listOf("padding", "margin"),
        // Feedback and movement.
        "haptic" to listOf("vibrate", "vibrer"),
        "vibration" to listOf("vibrate", "vibrer"),
        "motion" to listOf("animation", "transition"),
        "animate" to listOf("animation"),
        // Notification dots.
        "dot" to listOf("badge"),
        "unread" to listOf("badge"),
        // Where a thing is, and the home screen by its other names.
        "position" to listOf("placement", "plassering"),
        "homescreen" to listOf("home screen", "startskjerm"),
        "desktop" to listOf("home screen", "startskjerm"),
        // Pages that scroll, and go round without end.
        "scrolling" to listOf("scroll"),
        "endless" to listOf("loop", "infinite"),
        // The rest.
        "typeface" to listOf("font"),
        "rotate" to listOf("orientation"),
        "rotation" to listOf("orientation"),
        "alphabetical" to listOf("sort"),
        "suggestions" to listOf("suggested"),
        "widget" to listOf("modul"),
        "dock" to listOf("dokk"),
        // Norwegian. "vis " with its space: "vis" is inside other words.
        "widgeter" to listOf("modul"),
        "vibrasjon" to listOf("vibrer"),
        "vibrering" to listOf("vibrer"),
        "statuslinje" to listOf("statusfelt"),
        "navigasjonslinje" to listOf("navigasjonsfelt"),
        "skjul" to listOf("vis "),
        "fjern" to listOf("vis ", "skjul"),
        "fjerne" to listOf("vis ", "skjul"),
        "posisjon" to listOf("plassering"),
        "hjemskjerm" to listOf("startskjerm"),
        "rulling" to listOf("rull"),
        "endeløs" to listOf("uendelig"),
        "deaktiver" to listOf("slå av", "vis "),
        "større" to listOf("størrelse"),
        "mindre" to listOf("størrelse"),
        "runde" to listOf("hjørne"),
        "avrundet" to listOf("hjørne"),
        "ramme" to listOf("kantlinje"),
        "forslag" to listOf("foreslåtte")
    )
}
