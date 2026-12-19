package com.example.yunzhangben.ui.format

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatAmount(cents: Long): String =
    String.format(Locale.CHINA, "%,.2f", cents / 100.0)

fun formatMoney(cents: Long): String = "¥ " + formatAmount(cents)

fun formatSignedMoney(cents: Long, income: Boolean): String =
    (if (income) "+" else "-") + formatAmount(cents)

fun parseAmountToCents(input: String): Long? {
    if (input.isBlank() || input == ".") return null
    val value = input.toBigDecimalOrNull() ?: return null
    if (value < BigDecimal.ZERO) return null
    return value.movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
}

fun formatSyncTime(timestamp: Long): String {
    if (timestamp <= 0) return "从未同步"
    val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.CHINA)
    return fmt.format(Date(timestamp))
}

fun todayIso(): String = SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(Date())

fun nowMonth(): String = SimpleDateFormat("yyyy-MM", Locale.CHINA).format(Date())
