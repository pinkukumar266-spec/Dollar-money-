package com.example.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ITERATIONS = 65536
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private val secureRandom = SecureRandom()

    fun hashPassword(password: String): String {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val hash = pbkdf2(password.toCharArray(), salt)
        return "${salt.toHex()}:${hash.toHex()}"
    }

    fun verifyPassword(password: String, stored: String): Boolean {
        val parts = stored.split(":")
        if (parts.size != 2) return false
        return try {
            val salt = parts[0].fromHex()
            val expectedHash = parts[1].fromHex()
            val actualHash = pbkdf2(password.toCharArray(), salt)
            MessageDigest.isEqual(expectedHash, actualHash)
        } catch (_: IllegalArgumentException) {
            false
        }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.fromHex(): ByteArray {
        require(length % 2 == 0) { "Invalid hex length" }
        return chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }

    fun generateVerificationCode(): String {
        val code = 100000 + secureRandom.nextInt(900000)
        return code.toString()
    }

    fun generateTransactionRef(): String {
        val suffix = 100000 + secureRandom.nextInt(900000)
        return "DM$suffix"
    }

    fun generateWithdrawalRef(): String {
        val suffix = 100000 + secureRandom.nextInt(900000)
        return "WD$suffix"
    }

    private fun pbkdf2(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }
}

object BankValidator {
    private val accountRegex = Regex("^[0-9]{9,18}$")
    private val ifscRegex = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
    private val utrRegex = Regex("^[A-Z0-9]{10,22}$")

    fun normalizeAccountNumber(raw: String): String = raw.filter { it.isDigit() }

    fun normalizeIfsc(raw: String): String = raw.trim().uppercase()

    fun normalizeUtr(raw: String): String =
        raw.trim().uppercase().filter { it.isLetterOrDigit() }

    fun isValidAccountNumber(raw: String): Boolean =
        accountRegex.matches(normalizeAccountNumber(raw))

    fun isValidIfsc(raw: String): Boolean =
        ifscRegex.matches(normalizeIfsc(raw))

    fun isValidUtr(raw: String): Boolean =
        utrRegex.matches(normalizeUtr(raw))

    fun maskAccountNumber(accountNumber: String): String {
        val clean = normalizeAccountNumber(accountNumber)
        return if (clean.length <= 4) clean else "••••${clean.takeLast(4)}"
    }
}

object ContactValidator {
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val digitsOnlyRegex = Regex("^[0-9]+$")

    sealed class ParsedContact {
        data class Email(val normalized: String) : ParsedContact()
        data class Mobile(val normalized: String) : ParsedContact()
        data object Invalid : ParsedContact()
    }

    fun parseEmailOrMobile(raw: String): ParsedContact {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ParsedContact.Invalid

        if (emailRegex.matches(trimmed)) {
            return ParsedContact.Email(trimmed.lowercase())
        }

        val cleanedDigits = trimmed
            .replace("+", "")
            .replace("-", "")
            .replace(" ", "")
        if (digitsOnlyRegex.matches(cleanedDigits)) {
            val mobile = when {
                cleanedDigits.length == 10 && cleanedDigits.first() in '6'..'9' -> cleanedDigits
                cleanedDigits.length == 12 && cleanedDigits.startsWith("91") &&
                    cleanedDigits[2] in '6'..'9' -> cleanedDigits.substring(2)
                cleanedDigits.length == 11 && cleanedDigits.startsWith("0") &&
                    cleanedDigits[1] in '6'..'9' -> cleanedDigits.substring(1)
                else -> null
            }
            if (mobile != null) return ParsedContact.Mobile(mobile)
        }
        return ParsedContact.Invalid
    }

    fun isValidEmail(raw: String): Boolean = emailRegex.matches(raw.trim())

    fun normalizeMobileOrNull(raw: String): String? {
        return (parseEmailOrMobile(raw) as? ParsedContact.Mobile)?.normalized
    }
}
