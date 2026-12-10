package com.code7.wordoftheworld.ui.word

import kotlin.test.Test
import kotlin.test.assertEquals

class BidiIsolationTest {
    @Test
    fun isolatesTheArabicScriptRunOfAMixedForm() {
        assertEquals(
            "⁨قهوه آلتی⁩ (ḳahve altı)",
            isolateRtlRuns("قهوه آلتی (ḳahve altı)"),
        )
    }

    @Test
    fun isolatesEachRightToLeftRunSeparately() {
        assertEquals(
            "⁨שלום⁩ (shalom) / ⁨سلام⁩ (salām)",
            isolateRtlRuns("שלום (shalom) / سلام (salām)"),
        )
    }

    @Test
    fun leavesSingleDirectionTextAlone() {
        listOf("kahvaltı", "木漏れ日 (komorebi)", "قهوه آلتی", "*dʰéǵʰ- (to root)").forEach {
            assertEquals(it, isolateRtlRuns(it))
        }
    }
}
