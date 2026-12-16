package com.supernova.launcher.ui.settings

// Nebula: what a name typed for a theme (ThemesSheet) still needs before
// it is kept. A name that would put the look in place of a saved theme's is
// said once; sent again unchanged, it goes ahead.
internal object ThemeNameCheck {

    enum class Problem { EMPTY, TAKEN, REPLACES }

    // The names a dialog checks against: others are the other themes'.
    // replacing: one of them replaces that theme (Save), rather than being
    // refused (Rename).
    class Rule(val others: Collection<String>, val replacing: Boolean)

    // warned: the name the dialog last warned about, if any.
    fun problem(name: String, rule: Rule, warned: String?): Problem? {
        val other = name in rule.others
        return when {
            name.isEmpty() -> Problem.EMPTY
            other && !rule.replacing -> Problem.TAKEN
            other && name != warned -> Problem.REPLACES
            else -> null
        }
    }
}
