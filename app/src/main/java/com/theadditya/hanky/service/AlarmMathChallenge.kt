package com.theadditya.hanky.service

import kotlin.math.abs

/**
 * Generates and validates crisp mental-arithmetic wake-up challenges for the optional
 * MATH dismiss mode on the full-screen alarm.
 */
object AlarmMathChallenge {

    data class MathPrompt(
        val left: Int,
        val right: Int,
        val operator: Char,
        val answer: Int
    ) {
        val displayText: String get() = "$left $operator $right = ?"
    }

    fun generate(seed: Long = System.nanoTime()): MathPrompt {
        val s = abs(seed)
        return when ((s % 3L).toInt()) {
            0 -> {
                val a = 14 + ((s / 3L) % 35L).toInt()
                val b = 12 + ((s / 17L) % 28L).toInt()
                MathPrompt(left = a, right = b, operator = '+', answer = a + b)
            }
            1 -> {
                val b = 11 + ((s / 5L) % 25L).toInt()
                val diff = 12 + ((s / 19L) % 30L).toInt()
                val a = b + diff
                MathPrompt(left = a, right = b, operator = '−', answer = diff)
            }
            else -> {
                val a = 4 + ((s / 7L) % 6L).toInt()
                val b = 6 + ((s / 23L) % 7L).toInt()
                MathPrompt(left = a, right = b, operator = '×', answer = a * b)
            }
        }
    }

    fun isCorrect(prompt: MathPrompt, input: String): Boolean {
        val parsed = input.trim().toIntOrNull() ?: return false
        return parsed == prompt.answer
    }
}
