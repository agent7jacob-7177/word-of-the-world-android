package com.code7.wordoftheworld.notify

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class InitialDelayTest {
    private fun at(
        dateTime: String,
        zone: String = "UTC",
    ): ZonedDateTime = LocalDateTime.parse(dateTime).atZone(ZoneId.of(zone))

    private fun delay(
        now: ZonedDateTime,
        time: String,
    ): Duration = NotificationScheduler.initialDelay(now, LocalTime.parse(time))

    @Test
    fun laterTodayUsesToday() {
        assertEquals(Duration.ofMinutes(90), delay(at("2027-01-10T06:30"), "08:00"))
    }

    @Test
    fun earlierTimeUsesTomorrow() {
        assertEquals(Duration.ofHours(23), delay(at("2027-01-10T09:00"), "08:00"))
    }

    @Test
    fun exactlyNowWaitsFullDay() {
        assertEquals(Duration.ofHours(24), delay(at("2027-01-10T08:00"), "08:00"))
    }

    @Test
    fun springForwardShortensTheDay() {
        // New York skips 02:00-03:00 on 2027-03-14.
        val now = at("2027-03-13T08:00", "America/New_York")
        assertEquals(Duration.ofHours(23), delay(now, "08:00"))
    }

    @Test
    fun timeInsideSpringForwardGapMovesForward() {
        // 02:30 does not exist that day, so it resolves to 03:30 EDT.
        val now = at("2027-03-14T01:00", "America/New_York")
        assertEquals(Duration.ofMinutes(90), delay(now, "02:30"))
    }
}
