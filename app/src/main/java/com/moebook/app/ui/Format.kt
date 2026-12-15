package com.moebook.app.ui

import com.moebook.app.i18n.AppLanguage
import com.moebook.app.i18n.Loc
import com.moebook.app.i18n.trf
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeOnly = DateTimeFormatter.ofPattern("HH:mm")
private val monthDayEnglish = DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH)
private val yearMonthDayEnglish = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH)

fun formatNoteTime(millis: Long): String {
    val zone = ZoneId.systemDefault()
    val date = Instant.ofEpochMilli(millis).atZone(zone).toLocalDate()
    val today = LocalDate.now()
    val time = Instant.ofEpochMilli(millis).atZone(zone).format(timeOnly)
    return when {
        date == today -> trf("今天 %1\$s", time)
        date == today.minusDays(1) -> trf("昨天 %1\$s", time)
        Loc.language == AppLanguage.ENGLISH -> {
            val label = date.format(if (date.year == today.year) monthDayEnglish else yearMonthDayEnglish)
            "$label $time"
        }
        else -> {
            val label = if (date.year == today.year) {
                "${date.monthValue}月${date.dayOfMonth}日"
            } else {
                "${date.year}年${date.monthValue}月${date.dayOfMonth}日"
            }
            "$label $time"
        }
    }
}

fun formatMinutes(totalSeconds: Long): String {
    val totalMinutes = totalSeconds / 60
    return if (totalMinutes < 60) {
        trf("%1\$s 分钟", totalMinutes)
    } else {
        trf("%1\$s 小时 %2\$s 分", totalMinutes / 60, totalMinutes % 60)
    }
}

fun formatHoursDecimal(totalSeconds: Long): String {
    val hours = totalSeconds / 3600f
    return if (hours < 10f) String.format(Locale.CHINA, "%.1f", hours) else hours.toInt().toString()
}

fun formatClock(totalSeconds: Long): String = formatMinutes(totalSeconds)

fun readingStreak(dailySeconds: Map<String, Long>): Int {
    var streak = 0
    var day = LocalDate.now()
    while ((dailySeconds[day.toString()] ?: 0L) > 0) {
        streak++
        day = day.minusDays(1)
    }
    return streak
}
