package com.example.core

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object FcfaFormatter {
    private val symbols = DecimalFormatSymbols(Locale.FRANCE).apply {
        groupingSeparator = ' '
    }
    private val formatter = DecimalFormat("#,##0", symbols)

    fun format(amountXof: Long, currency: String = "FCFA"): String {
        return "${formatter.format(amountXof)} $currency"
    }

    fun formatCompact(amountXof: Long): String {
        return when {
            amountXof >= 1_000_000L -> String.format(Locale.FRANCE, "%.1fM", amountXof / 1_000_000.0)
            amountXof >= 1_000L -> String.format(Locale.FRANCE, "%.0fk", amountXof / 1_000.0)
            else -> amountXof.toString()
        }
    }
}

object DateFormatter {
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE)
    private val dateTimeFormat = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRANCE)
    private val monthShortFormat = SimpleDateFormat("MMM", Locale.FRANCE)
    private val monthYearFormat = SimpleDateFormat("MMMM yyyy", Locale.FRANCE)

    fun formatDate(millis: Long): String = dateFormat.format(Date(millis))

    fun formatDateTime(millis: Long): String = dateTimeFormat.format(Date(millis))

    fun formatMonthShort(millis: Long): String {
        val raw = monthShortFormat.format(Date(millis)).replace(".", "")
        return raw.replaceFirstChar { it.uppercase(Locale.FRANCE) }
    }

    fun formatMonthYear(millis: Long): String {
        val raw = monthYearFormat.format(Date(millis))
        return raw.replaceFirstChar { it.uppercase(Locale.FRANCE) }
    }

    fun parseDate(value: String): Long? {
        return runCatching {
            val clean = value.trim()
            dateFormat.isLenient = false
            dateFormat.parse(clean)?.time
        }.getOrNull()
    }

    fun startOfToday(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun daysBetween(fromMillis: Long, toMillis: Long): Long {
        val diff = toMillis - fromMillis
        return if (diff <= 0L) 0L else diff / (1000L * 60L * 60L * 24L)
    }

    fun addDays(millis: Long, days: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        cal.add(Calendar.DAY_OF_YEAR, days)
        return cal.timeInMillis
    }
}

object InputValidator {
    private val emailRegex = Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
    private val senegalDigitsRegex = Regex("^(70|75|76|77|78|33)\\d{7}$")

    fun isValidEmail(email: String): Boolean = emailRegex.matches(email.trim())

    fun normalizeSenegalPhone(input: String): String {
        val digits = input.filter { it.isDigit() }
        return when {
            digits.startsWith("221") && digits.length == 12 -> "+$digits"
            digits.startsWith("00221") && digits.length == 14 -> "+${digits.drop(2)}"
            digits.length == 9 -> "+221$digits"
            else -> input.trim()
        }
    }

    fun isValidSenegalPhone(input: String): Boolean {
        val normalized = normalizeSenegalPhone(input)
        if (!normalized.startsWith("+221")) return false
        val local = normalized.removePrefix("+221")
        return senegalDigitsRegex.matches(local)
    }

    fun formatDisplayPhone(input: String): String {
        val normalized = normalizeSenegalPhone(input)
        if (!normalized.startsWith("+221") || normalized.length != 13) return input
        val local = normalized.removePrefix("+221")
        return "+221 ${local.substring(0, 2)} ${local.substring(2, 5)} ${local.substring(5, 7)} ${local.substring(7, 9)}"
    }

    fun validatePassword(password: String): String? {
        return when {
            password.length < 8 -> "Le mot de passe doit contenir au moins 8 caractères."
            !password.any { it.isDigit() } -> "Ajoutez au moins un chiffre au mot de passe."
            !password.any { it.isLetter() } -> "Ajoutez au moins une lettre au mot de passe."
            else -> null
        }
    }

    fun parseAmountXof(raw: String): Long? {
        val clean = raw.replace(" ", "").replace(",", "").replace(".", "").trim()
        val parsed = clean.toLongOrNull() ?: return null
        return if (parsed > 0L) parsed else null
    }
}
