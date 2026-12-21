package com.supernova.launcher.ui.settings

// Nebula: everyday words people type into the settings search, each with
// the words the settings themselves use (U25). A typed word is looked for
// as itself and as each word listed for it, in a row's title, page and
// description (SearchMatch). Lowercase, without accents. Keep it short: a
// word listed here should lead to the setting it names, not to half the list.
internal object SearchSynonyms {

    val WORDS: Map<String, List<String>> = mapOf(
        // See-through is the opacity, or no background at all.
        "transparent" to listOf("opacity", "background"),
        "see-through" to listOf("opacity", "background"),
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
        // An app's name is its label.
        "name" to listOf("label"),
        "names" to listOf("labels"),
        // Getting an earlier setup back.
        "restore" to listOf("backup"),
        "recover" to listOf("backup"),
        "snapshot" to listOf("backup"),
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
        "haptic" to listOf("vibrate"),
        "vibration" to listOf("vibrate"),
        "motion" to listOf("animation", "transition"),
        "animate" to listOf("animation"),
        // Notification dots.
        "dot" to listOf("badge"),
        "unread" to listOf("badge"),
        // The rest.
        "typeface" to listOf("font"),
        "rotate" to listOf("orientation"),
        "rotation" to listOf("orientation"),
        "alphabetical" to listOf("sort")
    )
}
