package com.supernova.launcher.ui.theme

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LabelOrder

// Nebula: the names My themes shows. A theme saved under the name the app
// offered ("My theme") holds it in the language of that day, and is shown by
// that name in the language the app is in now (default); what is saved stays as
// it is. Any other name is the user's own and never touched. A theme doesn't
// tell who named it, so one typed letter for letter as the app offers it, in
// any language, is taken for the app's.
class ThemeNames(private val default: String) {

    constructor(context: Context) : this(context.getString(R.string.theme_default_name))

    // name: the one shown, which no other theme in the list has.
    class Named(val theme: ThemeFile, val name: String)

    fun of(themes: List<ThemeFile>): List<Named> {
        val taken = themes.mapTo(HashSet()) { it.name }
        return themes.map { theme ->
            // Two themes never read the same: a name in use leaves it as saved.
            val free = translated(theme)?.takeIf { it == theme.name || taken.add(it) }
            Named(theme, free ?: theme.name)
        }.sortedWith(LabelOrder.by { it.name })
    }

    // One theme's, among all those it is kept with.
    fun of(theme: ThemeFile, among: List<ThemeFile>): String =
        of(among).firstOrNull { it.theme.name == theme.name }?.name ?: theme.name

    // Null for a name that isn't the app's. "My theme 2" keeps its number.
    private fun translated(theme: ThemeFile): String? {
        val number = NUMBER.find(theme.name)?.value.orEmpty()
        return if (theme.name.removeSuffix(number) in OFFERED) default + number else null
    }

    companion object {
        // Every name a theme goes by: as it is shown, and as it is kept.
        fun taken(named: List<Named>): List<String> = named.flatMap { listOf(it.name, it.theme.name) }.distinct()

        // The name to save a look under for one typed: the kept name of the
        // theme that goes by it, whose place it takes.
        fun kept(named: List<Named>, typed: String): String =
            named.firstOrNull { it.name == typed }?.theme?.name ?: typed

        private val NUMBER = Regex(" \\d+$")

        // theme_default_name in every language, as it is and as it ever was:
        // when a translation changes, the old one stays here beside the new,
        // for the themes saved under it. ThemeNamesTest holds this to res.
        internal val OFFERED = setOf(
            "My theme", "Můj motiv", "Mein Design", "Το θέμα μου", "Mi tema", "Mon thème", "Saját téma",
            "Il mio tema", "マイテーマ", "Mitt tema", "Mijn thema", "Mój motyw", "Meu tema", "Моя тема", "Temam",
            "我的主题", "我的主題"
        )
    }
}
