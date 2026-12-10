package com.example.util

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation

object RupiahInputFormatter {
    const val MAX_AMOUNT_DIGITS = 11

    fun sanitizeDigits(rawInput: String, maxDigits: Int = MAX_AMOUNT_DIGITS): String {
        return rawInput.filter { it.isDigit() }.take(maxDigits)
    }

    fun formatThousandsWithDots(digits: String): String {
        if (digits.isEmpty()) return ""
        val length = digits.length
        if (length <= 3) return digits
        val firstGroup = length % 3
        val sb = StringBuilder(length + (length - 1) / 3)
        if (firstGroup > 0) {
            sb.append(digits, 0, firstGroup)
        }
        var index = firstGroup
        while (index < length) {
            if (sb.isNotEmpty()) sb.append('.')
            val end = (index + 3).coerceAtMost(length)
            sb.append(digits, index, end)
            index = end
        }
        return sb.toString()
    }

    fun originalToTransformedOffset(originalOffset: Int, originalLength: Int): Int {
        if (originalLength <= 0) return 0
        val clamped = originalOffset.coerceIn(0, originalLength)
        if (originalLength <= 3) return clamped
        if (clamped == originalLength) {
            val totalDots = (originalLength - 1) / 3
            return originalLength + totalDots
        }
        val firstGroup = if (originalLength % 3 == 0) 3 else originalLength % 3
        val dotsBefore = if (clamped < firstGroup) {
            0
        } else {
            1 + (clamped - firstGroup) / 3
        }
        return clamped + dotsBefore
    }

    fun transformedToOriginalOffset(transformedOffset: Int, formattedText: String, originalLength: Int): Int {
        if (formattedText.isEmpty() || originalLength <= 0) return 0
        val clamped = transformedOffset.coerceIn(0, formattedText.length)
        var digitCount = 0
        for (i in 0 until clamped) {
            if (formattedText[i].isDigit()) {
                digitCount++
            }
        }
        return digitCount.coerceIn(0, originalLength)
    }
}

class RupiahVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val original = text.text
        val formatted = RupiahInputFormatter.formatThousandsWithDots(original)
        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                return RupiahInputFormatter.originalToTransformedOffset(offset, original.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                return RupiahInputFormatter.transformedToOriginalOffset(offset, formatted, original.length)
            }
        }
        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}
