package com.supernova.launcher.search

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.abs
import kotlin.math.pow

// Nebula: the sums behind Calculator, read from left to right with one
// function per level: a sum of products of powers. An operator needs a number
// on both sides, so a phone number ("+47 90012345") is no sum, and a bracket
// right after a number multiplies: 2(3+4) is 14.
//
// Percent is what a phone's calculator makes of it. Alone after + or - it is
// that share of what stands before it (200+10% is 220), anywhere else a
// hundredth (20%*50 is 10). With a number after it, it is the remainder
// (15 % 8 is 7).
internal class Arithmetic private constructor(private val text: String) {

    // A part of the sum, and whether it is a percentage and nothing more.
    private class Term(val value: BigDecimal, val percent: Boolean = false)

    private val decimals = Decimals()
    private var at = 0

    // A number alone, 50% too, is a query and not a sum.
    private fun result(): BigDecimal? = sum()?.takeIf { peek() == null && decimals.used }

    private fun peek(): Char? {
        while (text.getOrNull(at) == ' ') at++
        return text.getOrNull(at)
    }

    private fun take(wanted: String): Char? = peek()?.takeIf { it in wanted }?.also { at++ }

    private fun sum(): BigDecimal? {
        var total = product()?.value
        while (total != null) {
            val before: BigDecimal = total
            val sign = take("+-") ?: break
            val term = product()
            val amount = if (term?.percent == true) decimals.product(before, term.value) else term?.value
            total = amount?.let { decimals.sum(before, if (sign == '-') it.negate() else it) }
        }
        return total
    }

    private fun product(): Term? {
        var term = signed()
        while (term != null) {
            val sign = take("*/%") ?: if (peek() == '(') '*' else break
            val next = signed()?.value
            val value = when {
                next == null -> null
                sign == '*' -> decimals.product(term.value, next)
                sign == '/' -> decimals.quotient(term.value, next)
                else -> decimals.remainder(term.value, next)
            }
            term = value?.let { Term(it) }
        }
        return term
    }

    // A power binds tighter than the minus before it: -2^2 is -(2^2), as it
    // is written by hand.
    private fun signed(): Term? {
        val minus = take("-") != null
        val term = power()
        return if (minus && term != null) Term(term.value.negate(), term.percent) else term
    }

    // From the right: 2^3^2 is 2^(3^2).
    private fun power(): Term? {
        val base = operand()
        if (base == null || take("^") == null) return base
        return signed()?.let { decimals.power(base.value, it.value) }?.let { Term(it) }
    }

    private fun operand(): Term? {
        val value = if (take("(") != null) sum()?.takeIf { take(")") != null } else number()
        val percent = value != null && isPercent()
        if (percent) at++
        return value?.let { Term(if (percent) it.movePointLeft(2) else it, percent) }
    }

    // A percent sign comes next, and no number after it.
    private fun isPercent(): Boolean {
        if (peek() != '%') return false
        val next = text.drop(at + 1).trimStart().firstOrNull()
        return next == null || !(next.isDigit() || next in ".(")
    }

    private fun number(): BigDecimal? {
        peek()
        val from = at
        while (text.getOrNull(at)?.let { it.isDigit() || it == '.' } == true) at++
        return text.substring(from, at).toBigDecimalOrNull()
    }

    companion object {
        // The answer, or null for anything that is no sum.
        fun of(text: String): BigDecimal? = Arithmetic(text.replace('×', '*').replace('÷', '/')).result()
    }
}

// The operations, in decimals as people write them: in doubles 0.3-0.2-0.1
// left -2.8E-17. Each answer keeps PRECISE's digits and stays within what a
// Double can hold, so 9^9^9 is no answer rather than a long wait.
private class Decimals {

    // Whether anything has been worked out.
    var used = false
        private set

    // What a sum that comes out even may leave, against its size.
    private var noise = EXACT_NOISE

    fun sum(a: BigDecimal, b: BigDecimal): BigDecimal? = kept(settled(a.add(b, PRECISE), a))

    fun product(a: BigDecimal, b: BigDecimal): BigDecimal? = kept(a.multiply(b, PRECISE))

    fun quotient(a: BigDecimal, b: BigDecimal): BigDecimal? =
        kept(if (b.signum() == 0) null else a.divide(b, PRECISE))

    // None once a is so much larger than b that its digits don't reach down
    // to what is left over.
    fun remainder(a: BigDecimal, b: BigDecimal): BigDecimal? {
        val known = b.signum() != 0 && a.abs().movePointLeft(REMAINDER_REACH) <= b.abs()
        return kept(if (known) settled(a.remainder(b), a.abs().min(b.abs())) else null)
    }

    // In doubles first: that tells at once what is too large, and is the
    // answer for a power that is no whole number.
    fun power(base: BigDecimal, exponent: BigDecimal): BigDecimal? {
        val n = exponent.toDouble()
        val rough = base.toDouble().pow(n)
        return kept(
            when {
                !rough.isFinite() -> null
                rough == 0.0 -> BigDecimal.ZERO
                abs(n) <= MAX_WHOLE_POWER && n % 1 == 0.0 -> base.pow(n.toInt(), PRECISE)
                else -> BigDecimal.valueOf(rough).also { noise = DOUBLE_NOISE }
            }
        )
    }

    // 1/3*3-1 is 0, not the last digit 1/3 was cut off at.
    private fun settled(value: BigDecimal, of: BigDecimal): BigDecimal =
        if (value.abs() < of.abs().multiply(noise)) BigDecimal.ZERO else value

    private fun kept(value: BigDecimal?): BigDecimal? {
        used = true
        val size = value?.toDouble()
        return when {
            size == null || !size.isFinite() -> null
            size == 0.0 -> BigDecimal.ZERO
            else -> value
        }
    }

    private companion object {
        val PRECISE = MathContext(50)
        val EXACT_NOISE = BigDecimal("1e-35")
        val DOUBLE_NOISE = BigDecimal("1e-13")
        const val MAX_WHOLE_POWER = 999

        // In digits, short of PRECISE's by enough to be sure of the rest.
        const val REMAINDER_REACH = 40
    }
}
