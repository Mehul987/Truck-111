package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object IndianFormatting {
  private const val DATE_PATTERN = "dd-MM-yyyy"
  private const val MONTH_KEY_PATTERN = "yyyy-MM"

  fun todayDateString(nowMillis: Long = System.currentTimeMillis()): String {
    val sdf = SimpleDateFormat(DATE_PATTERN, Locale.US)
    return sdf.format(Date(nowMillis))
  }

  fun currentMonthKey(nowMillis: Long = System.currentTimeMillis()): String {
    val sdf = SimpleDateFormat(MONTH_KEY_PATTERN, Locale.US)
    return sdf.format(Date(nowMillis))
  }

  fun formatMillisToDate(millis: Long): String {
    val sdf = SimpleDateFormat(DATE_PATTERN, Locale.US)
    return sdf.format(Date(millis))
  }

  fun parseDateToMillis(dateStr: String): Long? {
    if (dateStr.isBlank()) return null
    val formats = listOf("dd-MM-yyyy", "yyyy-MM-dd", "dd/MM/yyyy")
    for (fmt in formats) {
      try {
        val sdf = SimpleDateFormat(fmt, Locale.US)
        sdf.isLenient = false
        val parsed = sdf.parse(dateStr.trim())
        if (parsed != null) return parsed.time
      } catch (_: Exception) {
      }
    }
    return null
  }

  fun daysBetween(fromDateStr: String, toDateStr: String): Int {
    val from = parseDateToMillis(fromDateStr) ?: return 0
    val to = parseDateToMillis(toDateStr) ?: return 0
    val diff = to - from
    return (diff / (1000L * 60L * 60L * 24L)).toInt()
  }

  fun daysUntilDate(targetDateStr: String, todayDateStr: String = todayDateString()): Int? {
    val target = parseDateToMillis(targetDateStr) ?: return null
    val today = parseDateToMillis(todayDateStr) ?: return null
    return ((target - today) / (1000L * 60L * 60L * 24L)).toInt()
  }

  fun daysInMonth(monthKey: String = currentMonthKey()): Int {
    return try {
      val parts = monthKey.split("-")
      val year = parts[0].toInt()
      val month = parts[1].toInt() - 1
      val cal = Calendar.getInstance()
      cal.set(Calendar.YEAR, year)
      cal.set(Calendar.MONTH, month)
      cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    } catch (_: Exception) {
      30
    }
  }

  fun matchesMonth(dateStr: String, monthKey: String): Boolean {
    val ms = parseDateToMillis(dateStr) ?: return false
    val sdf = SimpleDateFormat(MONTH_KEY_PATTERN, Locale.US)
    return sdf.format(Date(ms)) == monthKey
  }

  fun rupeesToPaise(rupeesInput: String): Long {
    val cleaned = rupeesInput.replace(",", "").replace("₹", "").trim()
    val value = cleaned.toDoubleOrNull() ?: return 0L
    return (value * 100.0).roundToLong()
  }

  fun paiseToPlainRupeesString(paise: Long): String {
    if (paise == 0L) return ""
    val rupees = paise / 100.0
    return if (paise % 100L == 0L) (paise / 100L).toString()
    else String.format(Locale.US, "%.2f", rupees)
  }

  /**
   * Formats integer paise in Indian numbering system:
   * 12500000 paise -> "₹1,25,000" (or "₹1,25,000.50" when non-zero decimals exist).
   */
  fun formatInr(paise: Long, showPlusSign: Boolean = false, includeDecimalsIfZero: Boolean = false): String {
    val negative = paise < 0L
    val absPaise = abs(paise)
    val wholeRupees = absPaise / 100L
    val remPaise = (absPaise % 100L).toInt()
    val formattedInt = formatIndianInteger(wholeRupees)
    val decPart = when {
      remPaise > 0 -> String.format(Locale.US, ".%02d", remPaise)
      includeDecimalsIfZero -> ".00"
      else -> ""
    }
    val prefix = when {
      negative -> "-₹"
      showPlusSign && paise > 0L -> "+₹"
      else -> "₹"
    }
    return "$prefix$formattedInt$decPart"
  }

  fun formatIndianInteger(value: Long): String {
    val digits = abs(value).toString()
    if (digits.length <= 3) return digits
    val lastThree = digits.takeLast(3)
    var rest = digits.dropLast(3)
    val sb = StringBuilder()
    while (rest.length > 2) {
      sb.insert(0, ",${rest.takeLast(2)}")
      rest = rest.dropLast(2)
    }
    sb.insert(0, rest)
    sb.append(",").append(lastThree)
    return sb.toString()
  }

  fun isValidVehicleRegNo(input: String): Boolean {
    val normalized = input.uppercase().replace(" ", "").replace("-", "")
    return Regex("^[A-Z]{2}[0-9]{2}[A-Z]{1,3}[0-9]{4}$").matches(normalized)
  }

  fun isValidMobile(input: String): Boolean {
    val digits = input.filter { it.isDigit() }
    return digits.length == 10 && digits.first() in '6'..'9'
  }

  fun isValidGstin(input: String): Boolean {
    if (input.isBlank()) return true
    return Regex("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$")
      .matches(input.uppercase().trim())
  }
}
