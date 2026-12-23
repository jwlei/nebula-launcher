package com.supernova.launcher.search

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode
import kotlin.math.abs

// On-device evaluator behind the search microresults: arithmetic expressions
// ("5*8+2") and unit conversions ("12 km to mi", "100 f in c"). Anything that
// doesn't parse returns null so the search surface shows nothing rather than
// a junk row. Pure Kotlin, no Android types, fully unit-testable.
object Calculator {

    data class Result(val display: String)

    // Nebula: longer than this is something pasted, not a sum; it is read
    // again on every keystroke.
    private const val MAX_LENGTH = 200

    fun evaluate(raw: String): Result? {
        if (raw.length > MAX_LENGTH) return null
        val text = normalizeNumbers(raw.trim().lowercase()) ?: return null
        if (text.isEmpty()) return null
        convertUnits(text)?.let { return it }
        return evaluateExpression(text)
    }

    // Nebula: what a tap on the result copies: the answer alone, without the
    // "=" and what led to it ("42" of "= 42", "7.46 mi" of "12 km = 7.46 mi").
    fun answer(display: String): String = display.substringAfterLast("= ")

    // ------------------------------------------------------------- numbers

    private val numberRun = Regex("""\d[\d.,]*""")

    // Every number rewritten with a plain '.' decimal point and no grouping,
    // or null for one that can't be read. Commas used to be dropped as
    // thousands separators, so "1,5+1" - one and a half, as much of the
    // world writes it - came out as 16.
    private fun normalizeNumbers(text: String): String? {
        if (',' !in text) return text
        var invalid = false
        val normalized = numberRun.replace(text) { match ->
            normalizeRun(match.value) ?: run {
                invalid = true
                match.value
            }
        }
        return if (invalid) null else normalized
    }

    // A comma groups digits in "1,000" and "12,345,678", and in India's
    // "1,00,000" (pairs after the first thousand); with a point as well it
    // groups in "1,234.5". It is the decimal point in "1,5" or "3,14" - one
    // comma not followed by exactly three digits - in "0,125", as no
    // thousand starts with 0, and in "1.234,5", where it comes after the
    // points.
    private fun normalizeRun(run: String): String? {
        if (',' !in run) return run
        val lastComma = run.lastIndexOf(',')
        val lastPoint = run.lastIndexOf('.')
        if (lastPoint >= 0) {
            return if (lastPoint > lastComma) run.replace(",", "") else run.replace(".", "").replace(',', '.')
        }
        val groups = run.split(',')
        if (groups.size == 2 && (groups[1].length != 3 || groups[0] == "0")) {
            return if (groups[1].isEmpty()) null else "${groups[0]}.${groups[1]}"
        }
        val tail = groups.drop(1)
        if (tail.last().length != 3 || tail.any { it.length !in 2..3 }) return null
        return groups.joinToString("")
    }

    // ---------------------------------------------------------------- units

    private class Unit(val symbol: String, val toBase: Double, val category: Int)

    // An answer has DIGITS decimals; below SMALL, its first DIGITS digits
    // that count.
    private const val SMALL = 1e-3
    private const val DIGITS = 6
    private const val LENGTH = 0
    private const val MASS = 1
    private const val DATA = 2
    private const val TIME = 3
    private const val TEMP = 4

    private val units: Map<String, Unit> = buildMap {
        fun put(unit: Unit, vararg names: String) = names.forEach { this[it] = unit }
        put(Unit("mm", 0.001, LENGTH), "mm", "millimeter", "millimeters")
        put(Unit("cm", 0.01, LENGTH), "cm", "centimeter", "centimeters")
        put(Unit("m", 1.0, LENGTH), "m", "meter", "meters", "metre", "metres")
        put(Unit("km", 1000.0, LENGTH), "km", "kilometer", "kilometers")
        put(Unit("in", 0.0254, LENGTH), "in", "inch", "inches")
        put(Unit("ft", 0.3048, LENGTH), "ft", "foot", "feet")
        put(Unit("yd", 0.9144, LENGTH), "yd", "yard", "yards")
        put(Unit("mi", 1609.344, LENGTH), "mi", "mile", "miles")
        put(Unit("mg", 1e-6, MASS), "mg")
        put(Unit("g", 0.001, MASS), "g", "gram", "grams")
        put(Unit("kg", 1.0, MASS), "kg", "kilogram", "kilograms")
        put(Unit("oz", 0.0283495231, MASS), "oz", "ounce", "ounces")
        put(Unit("lb", 0.45359237, MASS), "lb", "lbs", "pound", "pounds")
        put(Unit("t", 1000.0, MASS), "t", "ton", "tons", "tonne", "tonnes")
        put(Unit("B", 1.0, DATA), "b", "byte", "bytes")
        put(Unit("KB", 1024.0, DATA), "kb")
        put(Unit("MB", 1024.0 * 1024, DATA), "mb")
        put(Unit("GB", 1024.0 * 1024 * 1024, DATA), "gb")
        put(Unit("TB", 1024.0 * 1024 * 1024 * 1024, DATA), "tb")
        put(Unit("ms", 0.001, TIME), "ms")
        put(Unit("s", 1.0, TIME), "s", "sec", "secs", "second", "seconds")
        put(Unit("min", 60.0, TIME), "min", "mins", "minute", "minutes")
        put(Unit("h", 3600.0, TIME), "h", "hr", "hrs", "hour", "hours")
        put(Unit("d", 86400.0, TIME), "d", "day", "days")
        put(Unit("wk", 604800.0, TIME), "wk", "week", "weeks")
        put(Unit("°C", 1.0, TEMP), "c", "celsius", "°c")
        put(Unit("°F", 1.0, TEMP), "f", "fahrenheit", "°f")
        put(Unit("K", 1.0, TEMP), "k", "kelvin")
    }

    // "<number?> <unit> to|in|as <unit>"
    private val conversionPattern =
        Regex("""^(-?\d+(?:\.\d+)?)?\s*([a-z°]+)\s+(?:to|in|as)\s+([a-z°]+)$""")

    private fun convertUnits(text: String): Result? {
        val match = conversionPattern.matchEntire(text) ?: return null
        val amount = match.groupValues[1].toDoubleOrNull() ?: 1.0
        val from = units[match.groupValues[2]] ?: return null
        val to = units[match.groupValues[3]] ?: return null
        if (from.category != to.category) return null
        val converted = if (from.category == TEMP) {
            convertTemperature(amount, from.symbol, to.symbol)
        } else {
            amount * from.toBase / to.toBase
        }
        if (!converted.isFinite()) return null
        return Result("${formatNumber(amount)} ${from.symbol} = ${formatNumber(converted)} ${to.symbol}")
    }

    private fun convertTemperature(value: Double, from: String, to: String): Double {
        val kelvin = when (from) {
            "°C" -> value + 273.15
            "°F" -> (value - 32) * 5 / 9 + 273.15
            else -> value
        }
        return when (to) {
            "°C" -> kelvin - 273.15
            "°F" -> (kelvin - 273.15) * 9 / 5 + 32
            else -> kelvin
        }
    }

    // ----------------------------------------------------------- expression

    private fun evaluateExpression(text: String): Result? =
        Arithmetic.of(text)?.let { Result("= ${formatNumber(it)}") }

    private fun formatNumber(value: Double): String = formatNumber(BigDecimal.valueOf(value))

    // Up to 6 decimals, trailing zeros trimmed. A small one keeps six digits
    // that count instead: six decimals left 1/4000000 as "0".
    private fun formatNumber(value: BigDecimal): String {
        val size = abs(value.toDouble())
        return when {
            size == 0.0 -> "0"
            size >= 1e15 || size < 1e-9 -> value.toDouble().toString()
            size < SMALL -> value.round(MathContext(DIGITS)).stripTrailingZeros().toPlainString()
            else -> value.setScale(DIGITS, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        }
    }
}
