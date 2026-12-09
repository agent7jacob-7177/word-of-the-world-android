package com.code7.wordoftheworld.notify

import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

class InitialDelayTest {
    private class Now(
        val instant: Instant,
        val zone: TimeZone,
    )

    private fun at(
        dateTime: String,
        zone: String = "UTC",
    ): Now = TimeZone.of(zone).let { Now(LocalDateTime.parse(dateTime).toInstant(it), it) }

    private fun delay(
        now: Now,
        time: String,
    ): Duration = NotificationScheduler.initialDelay(now.instant, now.zone, LocalTime.parse(time))

    @Test
    fun laterTodayUsesToday() {
        assertEquals(90.minutes, delay(at("2027-01-10T06:30"), "08:00"))
    }

    @Test
    fun earlierTimeUsesTomorrow() {
        assertEquals(23.hours, delay(at("2027-01-10T09:00"), "08:00"))
    }

    @Test
    fun exactlyNowWaitsFullDay() {
        assertEquals(24.hours, delay(at("2027-01-10T08:00"), "08:00"))
    }

    @Test
    fun springForwardShortensTheDay() {
        // New York skips 02:00-03:00 on 2027-03-14.
        val now = at("2027-03-13T08:00", "America/New_York")
        assertEquals(23.hours, delay(now, "08:00"))
    }

    @Test
    fun timeInsideSpringForwardGapMovesForward() {
        // 02:30 does not exist that day, so it resolves to 03:30 EDT.
        val now = at("2027-03-14T01:00", "America/New_York")
        assertEquals(90.minutes, delay(now, "02:30"))
    }

    /**
     * Recorded with the java.time version (`ZonedDateTime` and `java.time.Duration`) before the move to
     * kotlinx-datetime: DST gaps and overlaps in several zones, a 30-minute DST shift, a half-hour offset and a
     * year boundary.
     */
    @Test
    fun matchesTheJavaTimeImplementation() {
        val recorded =
            listOf(
                Recorded("2027-01-10T06:30", "UTC", "08:00", 5400000L),
                Recorded("2027-03-13T08:00", "America/New_York", "08:00", 82800000L),
                Recorded("2027-03-14T01:00", "America/New_York", "02:30", 5400000L),
                Recorded("2027-03-14T01:30", "America/New_York", "01:15", 81900000L),
                Recorded("2027-11-06T09:00", "America/New_York", "08:00", 86400000L),
                Recorded("2027-11-07T00:30", "America/New_York", "01:30", 3600000L),
                Recorded("2027-11-07T01:30", "America/New_York", "01:30", 90000000L),
                Recorded("2027-03-27T21:00", "Europe/Berlin", "02:30", 19800000L),
                Recorded("2027-10-30T23:00", "Europe/Berlin", "02:30", 12600000L),
                Recorded("2027-04-03T12:00", "Australia/Lord_Howe", "02:00", 52200000L),
                Recorded("2027-10-02T12:00", "Australia/Lord_Howe", "02:15", 51300000L),
                Recorded("2028-02-28T22:00", "Asia/Kolkata", "07:45", 35100000L),
                Recorded("2027-12-31T23:59", "Pacific/Kiritimati", "00:00", 60000L),
                Recorded("2027-12-31T23:59:30", "UTC", "23:59", 86370000L),
            )
        recorded.forEach { r ->
            assertEquals(r.toString(), r.millis, delay(at(r.dateTime, r.zone), r.time).inWholeMilliseconds)
        }
    }

    private data class Recorded(
        val dateTime: String,
        val zone: String,
        val time: String,
        val millis: Long,
    )
}
