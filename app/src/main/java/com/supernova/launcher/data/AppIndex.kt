package com.supernova.launcher.data

import com.supernova.launcher.ui.FastScrollMath
import com.supernova.launcher.ui.LabelSections
import java.text.Collator
import java.text.Normalizer
import java.util.Locale

// Search by index (Nebula): the apps under the first character of their
// name. A digit is its own entry, or all of them go under #, as is each letter of the alphabet in
// use; anything else (a symbol, an emoji) goes under #. A letter with an
// accent joins its plain letter only where the language treats them as
// one: É under E in English, but Å, Æ and Ø their own in Norwegian, after
// Z, as its alphabet has them. A letter the drawer's letter column files
// under one of its own goes there too: Chinese names under the Latin letter
// of their reading, Japanese under their kana row, rather than one entry for
// each character.
object AppIndex {

    const val OTHER = "#"

    // The entries in order: digits, then letters as the language sorts
    // them, then #. numbersTogether: the digits under # too, which then
    // comes first, where they were. Each entry's apps keep the order they
    // came in.
    fun <T> group(
        items: List<T>,
        locale: Locale = Locale.getDefault(),
        numbersTogether: Boolean = false,
        // The letter column's letter for a name (LabelSections).
        letterOf: (String) -> String = LabelSections::of,
        label: (T) -> String
    ): List<Pair<String, List<T>>> {
        val primary = primaryCollator(locale)
        val byKey = LinkedHashMap<String, MutableList<T>>()
        items.forEach { item ->
            val key = keyOf(label(item), locale, primary, letterOf)
            byKey.getOrPut(if (numbersTogether && isDigit(key)) OTHER else key) { mutableListOf() } += item
        }
        val otherRank = if (numbersTogether) RANK_DIGIT else RANK_OTHER
        val order = compareBy<String> { if (it == OTHER) otherRank else rank(it) }
            .then { a, b -> primary.compare(a, b) }
        return byKey.keys.sortedWith(order).map { it to byKey.getValue(it) }
    }

    fun keyOf(
        label: String,
        locale: Locale = Locale.getDefault(),
        letterOf: (String) -> String = LabelSections::of
    ): String = keyOf(label, locale, primaryCollator(locale), letterOf)

    private fun keyOf(label: String, locale: Locale, primary: Collator, letterOf: (String) -> String): String {
        val codePoint = label.trimStart().takeIf { it.isNotEmpty() }?.codePointAt(0)
        return when {
            codePoint == null -> OTHER
            Character.isDigit(codePoint) -> digitKey(codePoint)
            Character.isLetter(codePoint) -> columnLetter(label, letterOf)
                ?: letterKey(String(Character.toChars(codePoint)).uppercase(locale), primary)
            else -> OTHER
        }
    }

    // The letter column's letter, where its alphabet has one for the name;
    // null where it only repeats the name's first letter.
    private fun columnLetter(label: String, letterOf: (String) -> String): String? =
        letterOf(label).takeIf { it != FastScrollMath.plainLabel(label) && it != OTHER }

    // A digit from any script, as the 0-9 it stands for.
    private fun digitKey(codePoint: Int): String =
        Character.getNumericValue(codePoint).takeIf { it in DIGITS }?.toString() ?: OTHER

    // The letter without its marks, when the language counts the two as
    // one letter.
    private fun letterKey(letter: String, primary: Collator): String {
        val base = Normalizer.normalize(letter, Normalizer.Form.NFD)
            .filterNot { Character.getType(it) == Character.NON_SPACING_MARK.toInt() }
        return if (base.isNotEmpty() && base != letter && primary.compare(base, letter) == 0) base else letter
    }

    private fun primaryCollator(locale: Locale): Collator =
        Collator.getInstance(locale).apply { strength = Collator.PRIMARY }

    private fun isDigit(key: String): Boolean = key.first().isDigit()

    private fun rank(key: String): Int = if (isDigit(key)) RANK_DIGIT else RANK_LETTER

    private const val LAST_DIGIT = 9
    private val DIGITS = 0..LAST_DIGIT
    private const val RANK_DIGIT = 0
    private const val RANK_LETTER = 1
    private const val RANK_OTHER = 2
}
