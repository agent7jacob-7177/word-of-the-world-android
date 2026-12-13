package com.code7.wordoftheworld.ui.settings

import kotlin.test.Test
import kotlin.test.assertEquals

class SettingsLinksTest {
    /** The in-app link must match the policy published for the store listings (task 1004). */
    @Test
    fun privacyPolicyPointsAtThePublishedPage() {
        assertEquals("https://agent7jacob.com/privacy/wordoftheworld", SettingsLinks.PRIVACY_POLICY)
    }

    @Test
    fun issuesLinkIsTheRepositoryIssueTracker() {
        assertEquals("https://github.com/agent7jacob-7177/word-of-the-world-android/issues", SettingsLinks.ISSUES)
    }
}
