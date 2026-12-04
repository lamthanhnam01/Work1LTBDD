package com.example.mindjar.core.common

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal fun localDay(timestamp: Long): Long = Calendar.getInstance().apply {
    timeInMillis = timestamp
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.timeInMillis

internal fun shiftDay(day: Long, count: Int): Long = localDay(Calendar.getInstance().apply {
    timeInMillis = day
    add(Calendar.DAY_OF_YEAR, count)
}.timeInMillis)

internal fun dateLabel(timestamp: Long, pattern: String): String =
    SimpleDateFormat(pattern, Locale.forLanguageTag("vi-VN")).format(Date(timestamp))
