package com.lqanh.exhibitionboothlayoutdesigner.ui

import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

fun nowMillis(): Long = Clock.System.now().toEpochMilliseconds()

/** dd/MM/yyyy HH:mm in the device's time zone. */
fun formatTime(millis: Long): String {
    val t = Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault())
    fun two(n: Int) = n.toString().padStart(2, '0')
    return "${two(t.dayOfMonth)}/${two(t.monthNumber)}/${t.year} ${two(t.hour)}:${two(t.minute)}"
}
