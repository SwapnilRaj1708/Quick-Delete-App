package com.example.swipedeletegallery.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object DateFormatUtil {
    private val dayFormat = SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault())
    private val dateTimeFormat = SimpleDateFormat("d MMM yyyy, HH:mm", Locale.getDefault())

    fun formatDay(millis: Long): String {
        if (millis <= 0L) return ""
        return dayFormat.format(Date(millis))
    }

    fun formatDateTime(millis: Long): String {
        if (millis <= 0L) return ""
        return dateTimeFormat.format(Date(millis))
    }
}
