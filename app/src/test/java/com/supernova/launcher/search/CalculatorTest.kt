package com.supernova.launcher.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CalculatorTest {

    private fun display(input: String): String? = Calculator.evaluate(input)?.display

    @Test
    fun arithmeticWithPrecedence() {
        assertEquals("= 42", display("5*8+2"))
        assertEquals("= 26", display("2+8*3"))
        assertEquals("= 30", display("(2+8)*3"))
        assertEquals("= 7", display("15 % 8"))
        assertEquals("= 2.5", display("5/2"))
    }

    // Nebula: a tap copies the answer, not "= 42".
    @Test
    fun theAnswerIsCopiedWithoutItsEqualsSign() {
        assertEquals("42", Calculator.answer(display("5*8+2")!!))
        assertEquals("-6", Calculator.answer(display("-2*3")!!))
        assertEquals("1000 m", Calculator.answer(display("1 km to m")!!))
    }

    // Six decimals left a small answer as "= 0".
    @Test
    fun aSmallAnswerKeepsItsDigits() {
        assertEquals("= 0.00000025", display("1/4000000"))
        assertEquals("= 0.0001", display("1/10000"))
    }

    // A power binds tighter than the minus before it.
    @Test
    fun aMinusBeforeAPowerNegatesTheResult() {
        assertEquals("= -4", display("-2^2"))
        assertEquals("= 4", display("(-2)^2"))
        assertEquals("= -2.5", display("10/-2^2"))
        assertEquals("= 0.25", display("2^-2"))
        assertEquals("= 5", display("9-2^2"))
    }

    // After + or - a percentage is a share of what stands before it, as on a
    // phone's calculator; anywhere else it is a hundredth.
    @Test
    fun percentIsAShareAfterPlusAndMinus() {
        assertEquals("= 220", display("200+10%"))
        assertEquals("= 180", display("200 - 10 %"))
        assertEquals("= 175", display("200-10%-5"))
        assertEquals("= 440", display("(200+10%)*2"))
        assertEquals("= 10", display("20%*50"))
        assertEquals("= 200", display("100/50%"))
        assertEquals("= 200.5", display("200+5*10%"))
    }

    @Test
    fun percentWithANumberAfterItIsTheRemainder() {
        assertEquals("= 7", display("15%8"))
        assertEquals("= 7", display("15 % (3+5)"))
        assertNull(display("5%0"))
    }

    // Large numbers have an exact remainder too, or none: never a wrong 0.
    @Test
    fun aLargeNumbersRemainderIsExact() {
        assertEquals("= 6", display("2^128%10"))
        assertEquals("= 1", display("2^117%7"))
        assertNull(display("2^200%7"))
    }

    // "0,125" is an eighth where a comma is the decimal point: no thousand
    // starts with 0.
    @Test
    fun aCommaAfterAZeroIsADecimalPoint() {
        assertEquals("= 1", display("0,125*8"))
    }

    // As a bare number is: "100%" is something to look for.
    @Test
    fun aPercentageAloneIsNoSum() {
        assertNull(display("50%"))
        assertNull(display("(100%)"))
        assertNull(display("50%%"))
    }

    // In doubles 0.3-0.2-0.1 was -2.7755575615628914E-17.
    @Test
    fun decimalsAreExact() {
        assertEquals("= 0", display("0.3-0.2-0.1"))
        assertEquals("= 0.3", display("0.1+0.2"))
        assertEquals("= 0", display("1000000000.1-1000000000-0.1"))
        assertEquals("= 0", display("0.3%0.1"))
        assertEquals("= 0", display("1.1^2-1.21"))
    }

    @Test
    fun whatADivisionOrARootCutsOffIsNotShown() {
        assertEquals("= 1", display("1/3*3"))
        assertEquals("= 0", display("1/3*3-1"))
        assertEquals("= 0", display("2^0.5*2^0.5-2"))
        assertEquals("= 0.666667", display("2/3"))
    }

    // Read on every keystroke: nothing here may take long.
    @Test
    fun hugeNumbersAreNoResultOrShort() {
        assertNull(display("9^9^9"))
        assertNull(display("9^9^9^9"))
        assertNull(display("10^308*10"))
        assertNull(display("0^-1"))
        assertEquals("= 1.0E15", display("999999999999999+1"))
        assertEquals("= 9.99999999999998E29", display("999999999999999*999999999999999"))
        assertEquals("= 1.2676506002282294E30", display("2^100"))
        assertEquals("= 0", display("0.1^300*0.1^300"))
    }

    @Test
    fun somethingLongAndPastedIsNoSum() {
        assertNull(display("1+".repeat(5000) + "1"))
        assertNull(display("(".repeat(5000)))
        assertNull(display("9".repeat(5000) + "*2"))
    }

    // "+47 90012345" was 90012392, and "5 3+" was 8.
    @Test
    fun anOperatorNeedsANumberOnBothSides() {
        assertNull(display("+47 90012345"))
        assertNull(display("+1 555-123-4567"))
        assertNull(display("(212) 555-1234"))
        assertNull(display("5 3+"))
        assertNull(display("5*+3"))
        assertNull(display("5---5"))
        assertNull(display("()"))
    }

    @Test
    fun aMinusBeforeABracketNegatesIt() {
        assertEquals("= -5", display("-(2+3)"))
        assertEquals("= 10", display("5-(-(2+3))"))
    }

    @Test
    fun aBracketRightAfterANumberMultiplies() {
        assertEquals("= 14", display("2(3+4)"))
        assertEquals("= 6", display("(2)(3)"))
        assertEquals("= 9", display("6/2(1+2)"))
        assertNull(display("(2)3"))
    }

    @Test
    fun powerIsRightAssociative() {
        // 2^(3^2) = 512, not (2^3)^2 = 64.
        assertEquals("= 512", display("2^3^2"))
    }

    @Test
    fun unaryMinus() {
        assertEquals("= -6", display("-2*3"))
        assertEquals("= 1", display("-2+3"))
        assertEquals("= 10", display("5--5"))
        assertEquals("= -4", display("(-2)*2"))
    }

    @Test
    fun unicodeOperatorsAndThousandsSeparators() {
        assertEquals("= 42", display("84 ÷ 2"))
        assertEquals("= 42", display("21 × 2"))
        assertEquals("= 2000", display("1,000*2"))
    }

    @Test
    fun aCommaIsADecimalPointUnlessItGroupsThousands() {
        assertEquals("= 2.5", display("1,5+1"))
        assertEquals("= 6.28", display("3,14*2"))
        assertEquals("1.5 km = 1500 m", display("1,5 km to m"))
        // India's grouping: pairs after the first thousand.
        assertEquals("= 25000", display("1,00,000/4"))
        assertEquals("= 24691356", display("12,345,678*2"))
        // Both marks: the later one is the decimal point.
        assertEquals("= 1235", display("1,234.5+0.5"))
        assertEquals("= 1235", display("1.234,5+0,5"))
    }

    @Test
    fun aCommaThatReadsNeitherWayIsNoResult() {
        assertNull(display("1,2,3+1"))
        assertNull(display("5,+1"))
        assertNull(display("1,5,+1"))
    }

    @Test
    fun bareNumbersAndJunkAreNotResults() {
        assertNull(display("5"))
        assertNull(display("chrome"))
        assertNull(display("5*"))
        assertNull(display("(5+2"))
        assertNull(display("5..2+1"))
        assertNull(display(""))
    }

    @Test
    fun divisionByZeroIsRejected() {
        assertNull(display("5/0"))
    }

    @Test
    fun lengthConversion() {
        assertEquals("12 km = 7.456454 mi", display("12 km to mi"))
        assertEquals("1 m = 100 cm", display("m to cm"))
    }

    @Test
    fun temperatureConversion() {
        assertEquals("100 °F = 37.777778 °C", display("100 f to c"))
        assertEquals("0 °C = 32 °F", display("0 c in f"))
    }

    @Test
    fun dataAndMassConversion() {
        assertEquals("2 GB = 2048 MB", display("2 gb to mb"))
        assertEquals("1 kg = 2.204623 lb", display("1 kg to lb"))
    }

    @Test
    fun crossCategoryConversionIsRejected() {
        assertNull(display("5 kg to km"))
        assertNull(display("5 xyz to m"))
    }
}
