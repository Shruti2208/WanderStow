package com.shruti.wanderstow.trips.reminder

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZonedDateTime

internal fun resolveReminderTime(
    dateTime: LocalDateTime,
    tripStart: LocalDate,
    now: ZonedDateTime,
): Instant? {
    if (dateTime.toLocalDate() !in now.toLocalDate()..tripStart) return null
    return now.zone.rules.getValidOffsets(dateTime)
        .map(dateTime::toInstant)
        .firstOrNull { it > now.toInstant() }
}
