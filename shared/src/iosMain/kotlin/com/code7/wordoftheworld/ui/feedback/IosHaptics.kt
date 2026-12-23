package com.code7.wordoftheworld.ui.feedback

/**
 * Every iOS impact style and intensity in one place, for tuning on the device (docs/TOUCH_FEEDBACK.md): very subtle,
 * when in doubt weaker.
 */
internal object IosHaptics {
    /** A generator style and the intensity (0..1) it is fired with. */
    data class Impact(
        val soft: Boolean,
        val intensity: Double,
    )

    private val light = Impact(soft = false, intensity = 0.4)
    private val soft = Impact(soft = true, intensity = 0.5)
    private val firm = Impact(soft = true, intensity = 0.8)

    fun impactFor(kind: VibrationKind): Impact =
        when (kind) {
            VibrationKind.LIGHT -> light
            VibrationKind.SOFT -> soft
            VibrationKind.FIRM -> firm
        }
}
