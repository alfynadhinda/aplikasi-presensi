package com.example.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RupiahInputFormatterTest {

    @Test
    fun sanitizeDigits_removesNonDigitsAndCapsAt11Digits() {
        assertEquals("150000", RupiahInputFormatter.sanitizeDigits("Rp 150.000"))
        assertEquals("12345678901", RupiahInputFormatter.sanitizeDigits("123456789012345"))
        assertEquals("", RupiahInputFormatter.sanitizeDigits("abc.- "))
    }

    @Test
    fun formatThousandsWithDots_formatsAcrossDigitLengths() {
        assertEquals("", RupiahInputFormatter.formatThousandsWithDots(""))
        assertEquals("5", RupiahInputFormatter.formatThousandsWithDots("5"))
        assertEquals("500", RupiahInputFormatter.formatThousandsWithDots("500"))
        assertEquals("5.000", RupiahInputFormatter.formatThousandsWithDots("5000"))
        assertEquals("50.000", RupiahInputFormatter.formatThousandsWithDots("50000"))
        assertEquals("500.000", RupiahInputFormatter.formatThousandsWithDots("500000"))
        assertEquals("1.250.000", RupiahInputFormatter.formatThousandsWithDots("1250000"))
        assertEquals("10.000.000.000", RupiahInputFormatter.formatThousandsWithDots("10000000000"))
    }

    @Test
    fun offsetMapping_isMonotonicAndAccurateAcrossAllPositions() {
        val samples = listOf("", "5", "500", "1234", "12345", "123456", "1234567", "10000000000")
        samples.forEach { raw ->
            val formatted = RupiahInputFormatter.formatThousandsWithDots(raw)
            var prevTransformed = -1
            for (origPos in 0..raw.length) {
                val transformedPos = RupiahInputFormatter.originalToTransformedOffset(origPos, raw.length)
                assertTrue(
                    "originalToTransformed out of bounds for raw='$raw' orig=$origPos -> $transformedPos",
                    transformedPos in 0..formatted.length
                )
                assertTrue(
                    "originalToTransformed not monotonic for raw='$raw' orig=$origPos",
                    transformedPos >= prevTransformed
                )
                prevTransformed = transformedPos
            }

            var prevOrig = -1
            for (transPos in 0..formatted.length) {
                val mappedOrig = RupiahInputFormatter.transformedToOriginalOffset(transPos, formatted, raw.length)
                assertTrue(
                    "transformedToOriginal out of bounds for formatted='$formatted' trans=$transPos -> $mappedOrig",
                    mappedOrig in 0..raw.length
                )
                assertTrue(
                    "transformedToOriginal not monotonic for formatted='$formatted' trans=$transPos",
                    mappedOrig >= prevOrig
                )
                prevOrig = mappedOrig
            }
        }
    }

    @Test
    fun offsetMapping_specificCursorPositionsMatchExpected() {
        // "1234567" -> "1.234.567"
        val raw = "1234567"
        val formatted = RupiahInputFormatter.formatThousandsWithDots(raw)
        assertEquals("1.234.567", formatted)

        assertEquals(0, RupiahInputFormatter.originalToTransformedOffset(0, raw.length))
        assertEquals(2, RupiahInputFormatter.originalToTransformedOffset(1, raw.length)) // "1.|234.567"
        assertEquals(6, RupiahInputFormatter.originalToTransformedOffset(4, raw.length)) // "1.234.|567"
        assertEquals(9, RupiahInputFormatter.originalToTransformedOffset(7, raw.length)) // "1.234.567|"

        assertEquals(1, RupiahInputFormatter.transformedToOriginalOffset(1, formatted, raw.length))
        assertEquals(1, RupiahInputFormatter.transformedToOriginalOffset(2, formatted, raw.length))
        assertEquals(4, RupiahInputFormatter.transformedToOriginalOffset(5, formatted, raw.length))
        assertEquals(4, RupiahInputFormatter.transformedToOriginalOffset(6, formatted, raw.length))
        assertEquals(7, RupiahInputFormatter.transformedToOriginalOffset(9, formatted, raw.length))
    }
}
