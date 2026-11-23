package com.theadditya.hanky.data.security

import java.security.MessageDigest

data class PasswordRuleCheck(
    val title: String,
    val isMet: Boolean
)

data class PasswordValidationResult(
    val isValid: Boolean,
    val lengthMet: Boolean,
    val upperMet: Boolean,
    val lowerMet: Boolean,
    val digitMet: Boolean,
    val specialMet: Boolean,
    val strengthScore: Int, // 0 to 5
    val strengthLabel: String
) {
    fun getRules(): List<PasswordRuleCheck> = listOf(
        PasswordRuleCheck("At least 8 characters", lengthMet),
        PasswordRuleCheck("At least 1 uppercase letter (A-Z)", upperMet),
        PasswordRuleCheck("At least 1 lowercase letter (a-z)", lowerMet),
        PasswordRuleCheck("At least 1 number (0-9)", digitMet),
        PasswordRuleCheck("At least 1 special symbol (!@#$%^&*)", specialMet)
    )
}

object SecurityUtils {

    private const val SALT = "Hanky_Accountability_Salt_#2026_FocusApp"
    private const val SPECIAL_CHARS = "!@#$%^&*()_+-=[]{}|;:,.<>?/~`'\"\\"

    /**
     * Compute SHA-256 hash of password + salt for secure storage.
     */
    fun hashPassword(password: String): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest((password + SALT).toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * Verify whether a raw password matches the stored hash.
     */
    fun verifyPassword(password: String, storedHash: String): Boolean {
        return hashPassword(password).equals(storedHash, ignoreCase = true)
    }

    /**
     * Validates whether a password meets all strong password requirements:
     * - Minimum 8 characters
     * - At least 1 uppercase letter
     * - At least 1 lowercase letter
     * - At least 1 digit
     * - At least 1 special symbol
     */
    fun validatePassword(password: String): PasswordValidationResult {
        val lengthMet = password.length >= 8
        val upperMet = password.any { it.isUpperCase() }
        val lowerMet = password.any { it.isLowerCase() }
        val digitMet = password.any { it.isDigit() }
        val specialMet = password.any { SPECIAL_CHARS.contains(it) }

        var score = 0
        if (lengthMet) score++
        if (upperMet) score++
        if (lowerMet) score++
        if (digitMet) score++
        if (specialMet) score++

        val isValid = lengthMet && upperMet && lowerMet && digitMet && specialMet

        val label = when (score) {
            0, 1 -> "Very Weak"
            2 -> "Weak"
            3 -> "Moderate"
            4 -> "Good"
            else -> "Ruthlessly Strong"
        }

        return PasswordValidationResult(
            isValid = isValid,
            lengthMet = lengthMet,
            upperMet = upperMet,
            lowerMet = lowerMet,
            digitMet = digitMet,
            specialMet = specialMet,
            strengthScore = score,
            strengthLabel = label
        )
    }
}
