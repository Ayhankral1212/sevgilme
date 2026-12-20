package com.example.util

import com.example.data.model.CurrencyDisplay
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale

object MoneyFormatter {
    private val turkishLocale = Locale("tr", "TR")

    private fun buildFormat(): DecimalFormat {
        val symbols = DecimalFormatSymbols(turkishLocale).apply {
            groupingSeparator = '.'
            decimalSeparator = ','
        }
        return DecimalFormat("#,##0.00", symbols).apply {
            roundingMode = RoundingMode.HALF_UP
        }
    }

    /** Formats kuruş into Turkish currency representation e.g. "12.500,00 ₺" */
    fun format(
        kurus: Long,
        display: CurrencyDisplay = CurrencyDisplay.SYMBOL_AFTER,
        showPlus: Boolean = false,
    ): String {
        val negative = kurus < 0L
        val absValue = BigDecimal(Math.abs(kurus)).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        val formattedNumber = buildFormat().format(absValue)
        val sign = when {
            negative -> "-"
            showPlus && kurus > 0L -> "+"
            else -> ""
        }
        return "$sign$formattedNumber ${display.suffix}"
    }

    /** Formats kuruş without currency symbol e.g. "12.500,00" (for inputs / tight charts) */
    fun formatNumberOnly(kurus: Long): String {
        val value = BigDecimal(kurus).divide(BigDecimal(100), 2, RoundingMode.HALF_UP)
        return buildFormat().format(value)
    }

    /** Compact Turkish label for chart axes e.g. "12,5B" or "500" */
    fun formatCompact(kurus: Long): String {
        val tl = kurus / 100.0
        val absTl = Math.abs(tl)
        val sign = if (tl < 0) "-" else ""
        return when {
            absTl >= 1_000_000 -> String.format(turkishLocale, "%s%.1fM", sign, absTl / 1_000_000.0)
            absTl >= 1_000 -> {
                val k = absTl / 1_000.0
                if (k == Math.floor(k)) {
                    String.format(turkishLocale, "%s%.0fB", sign, k)
                } else {
                    String.format(turkishLocale, "%s%.1fB", sign, k)
                }
            }
            else -> String.format(turkishLocale, "%s%.0f", sign, absTl)
        }
    }

    /**
     * Parses Turkish/standard user monetary input strictly into Long kuruş.
     * Supports: "12.500,50", "12500,50", "12500.50", "12500", "1.250", "1250,5".
     * Returns null on invalid or malformed text.
     */
    fun parseToKurus(raw: String): Long? {
        val cleaned = raw.trim()
            .replace("₺", "")
            .replace("TL", "", ignoreCase = true)
            .replace("tl", "", ignoreCase = true)
            .replace(" ", "")
        if (cleaned.isEmpty()) return null

        // Reject multiple signs or non-numeric garbage
        if (!Regex("^[+-]?[0-9.,]+$").matches(cleaned)) return null

        val lastComma = cleaned.lastIndexOf(',')
        val lastDot = cleaned.lastIndexOf('.')

        val normalized = when {
            // Both comma and dot present -> whichever is last is decimal separator
            lastComma >= 0 && lastDot >= 0 -> {
                if (lastComma > lastDot) {
                    cleaned.replace(".", "").replace(",", ".")
                } else {
                    cleaned.replace(",", "")
                }
            }
            // Only comma -> Turkish decimal separator
            lastComma >= 0 -> {
                if (cleaned.count { it == ',' } > 1) return null
                cleaned.replace(",", ".")
            }
            // Only dot -> if 3 digits after single dot (e.g. "15.000") or multiple dots -> thousands separator
            lastDot >= 0 -> {
                val dotCount = cleaned.count { it == '.' }
                if (dotCount > 1) {
                    cleaned.replace(".", "")
                } else {
                    val afterDot = cleaned.substringAfter('.')
                    if (afterDot.length == 3) {
                        cleaned.replace(".", "")
                    } else {
                        cleaned
                    }
                }
            }
            else -> cleaned
        }

        return try {
            val bd = BigDecimal(normalized)
            // Keep max 2 decimal places precision without float drift
            val scaled = bd.setScale(2, RoundingMode.HALF_UP)
            scaled.multiply(BigDecimal(100)).longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    /** Formats kuruş for pre-filling an editable TextField (e.g. 1250050 -> "12500,50", 1250000 -> "12500") */
    fun toEditableInput(kurus: Long): String {
        if (kurus == 0L) return ""
        val abs = Math.abs(kurus)
        val whole = abs / 100L
        val frac = abs % 100L
        val sign = if (kurus < 0L) "-" else ""
        return if (frac == 0L) {
            "$sign$whole"
        } else {
            val fracStr = frac.toString().padStart(2, '0')
            "$sign$whole,$fracStr"
        }
    }
}

object DateUtils {
    private val turkishLocale = Locale("tr", "TR")

    private val monthNames = arrayOf(
        "Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran",
        "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık",
    )

    private val monthShortNames = arrayOf(
        "Oca", "Şub", "Mar", "Nis", "May", "Haz",
        "Tem", "Ağu", "Eyl", "Eki", "Kas", "Ara",
    )

    private val dayShortNames = arrayOf(
        "Paz", "Pzt", "Sal", "Çar", "Per", "Cum", "Cmt",
    )

    fun todayKey(): String = millisToDateKey(System.currentTimeMillis())

    fun currentMonthPrefix(): String = todayKey().substring(0, 7) // YYYY-MM

    fun millisToDateKey(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun dateKeyToMillis(dateKey: String, preserveCurrentTime: Boolean = false): Long {
        val parts = dateKey.split("-")
        if (parts.size != 3) return System.currentTimeMillis()
        val cal = Calendar.getInstance()
        val hour = if (preserveCurrentTime) cal.get(Calendar.HOUR_OF_DAY) else 12
        val min = if (preserveCurrentTime) cal.get(Calendar.MINUTE) else 0
        val sec = if (preserveCurrentTime) cal.get(Calendar.SECOND) else 0
        cal.set(
            parts[0].toIntOrNull() ?: 2026,
            ((parts[1].toIntOrNull() ?: 1) - 1).coerceIn(0, 11),
            (parts[2].toIntOrNull() ?: 1).coerceIn(1, 31),
            hour,
            min,
            sec,
        )
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    fun isValidDateKey(dateKey: String): Boolean {
        val match = Regex("^(\\d{4})-(\\d{2})-(\\d{2})$").matchEntire(dateKey) ?: return false
        val y = match.groupValues[1].toIntOrNull() ?: return false
        val m = match.groupValues[2].toIntOrNull() ?: return false
        val d = match.groupValues[3].toIntOrNull() ?: return false
        if (y !in 2000..2100 || m !in 1..12 || d !in 1..31) return false
        val cal = Calendar.getInstance().apply {
            isLenient = false
            set(y, m - 1, d)
        }
        return try {
            cal.timeInMillis
            true
        } catch (_: Exception) {
            false
        }
    }

    fun shiftDateKey(dateKey: String, deltaDays: Int): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = dateKeyToMillis(dateKey)
            add(Calendar.DAY_OF_MONTH, deltaDays)
        }
        return millisToDateKey(cal.timeInMillis)
    }

    fun shiftMonthPrefix(monthPrefix: String, deltaMonths: Int): String {
        val parts = monthPrefix.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance().apply {
            set(y, m, 1, 12, 0, 0)
            add(Calendar.MONTH, deltaMonths)
        }
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun formatDateLong(dateKey: String): String {
        val parts = dateKey.split("-")
        if (parts.size != 3) return dateKey
        val y = parts[0].toIntOrNull() ?: return dateKey
        val m = (parts[1].toIntOrNull() ?: return dateKey).coerceIn(1, 12)
        val d = parts[2].toIntOrNull() ?: return dateKey
        return "$d ${monthNames[m - 1]} $y"
    }

    fun formatDateShort(dateKey: String): String {
        val parts = dateKey.split("-")
        if (parts.size != 3) return dateKey
        val m = (parts[1].toIntOrNull() ?: return dateKey).coerceIn(1, 12)
        val d = parts[2].toIntOrNull() ?: return dateKey
        return "$d ${monthShortNames[m - 1]}"
    }

    fun formatMonthYear(monthPrefix: String): String {
        val parts = monthPrefix.split("-")
        if (parts.size != 2) return monthPrefix
        val y = parts[0].toIntOrNull() ?: return monthPrefix
        val m = (parts[1].toIntOrNull() ?: return monthPrefix).coerceIn(1, 12)
        return "${monthNames[m - 1]} $y"
    }

    fun formatDayOfWeekShort(dateKey: String): String {
        val cal = Calendar.getInstance().apply { timeInMillis = dateKeyToMillis(dateKey) }
        val dow = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sun
        return dayShortNames[dow.coerceIn(0, 6)]
    }

    fun formatFriendlyDate(dateKey: String, todayKey: String = todayKey()): String {
        return when (dateKey) {
            todayKey -> "Bugün"
            shiftDateKey(todayKey, -1) -> "Dün"
            else -> formatDateLong(dateKey)
        }
    }

    fun daysInMonth(monthPrefix: String): Int {
        val parts = monthPrefix.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance().apply {
            set(y, m, 1, 12, 0, 0)
        }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    /** Returns 0 for Monday .. 6 for Sunday (Turkish calendar week start) */
    fun firstWeekdayOffsetMondayBased(monthPrefix: String): Int {
        val parts = monthPrefix.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
        val cal = Calendar.getInstance().apply {
            set(y, m, 1, 12, 0, 0)
        }
        val sunBased = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2, ..., Sat=7
        return (sunBased + 5) % 7
    }

    fun lastNDatesEndingAt(endDateKey: String, count: Int): List<String> {
        return (count - 1 downTo 0).map { offset -> shiftDateKey(endDateKey, -offset) }
    }

    fun formatTime(hour: Int, minute: Int): String =
        String.format(turkishLocale, "%02d:%02d", hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}
