package com.code7.wordoftheworld.notify

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NotificationToggleTest {
    @Test
    fun turningOffNeverNeedsPermission() {
        assertEquals(NotificationToggle.Decision.TurnOff, NotificationToggle.decide(enabled = true, allowed = true))
        assertEquals(NotificationToggle.Decision.TurnOff, NotificationToggle.decide(enabled = true, allowed = false))
    }

    @Test
    fun turningOnWhenAllowedJustEnables() {
        assertEquals(NotificationToggle.Decision.TurnOn, NotificationToggle.decide(enabled = false, allowed = true))
    }

    @Test
    fun turningOnWithoutPermissionAsks() {
        assertEquals(
            NotificationToggle.Decision.AskPermission,
            NotificationToggle.decide(enabled = false, allowed = false),
        )
    }

    @Test
    fun hintShowsOnlyWhenEnabledButBlocked() {
        assertTrue(NotificationToggle.isBlocked(enabled = true, allowed = false))
        assertFalse(NotificationToggle.isBlocked(enabled = true, allowed = true))
        assertFalse(NotificationToggle.isBlocked(enabled = false, allowed = false))
    }
}
