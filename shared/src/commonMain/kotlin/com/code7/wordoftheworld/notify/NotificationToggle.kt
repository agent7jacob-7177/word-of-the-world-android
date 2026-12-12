package com.code7.wordoftheworld.notify

/** Pure rules for the daily-notification switch in Settings. */
object NotificationToggle {
    enum class Decision { TurnOn, TurnOff, AskPermission }

    /** What tapping the switch does, given its current state and whether the platform allows notifying. */
    fun decide(
        enabled: Boolean,
        allowed: Boolean,
    ): Decision =
        when {
            enabled -> Decision.TurnOff
            allowed -> Decision.TurnOn
            else -> Decision.AskPermission
        }

    /** The switch is on but the platform will drop the notifications. */
    fun isBlocked(
        enabled: Boolean,
        allowed: Boolean,
    ): Boolean = enabled && !allowed
}
