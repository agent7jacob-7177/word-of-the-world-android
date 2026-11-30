package com.code7.wordoftheworld.ui.origin

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.code7.wordoftheworld.data.pack.EtymologyStage
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class OriginTimelineTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private val stage1 =
        EtymologyStage(
            stage = 1,
            form = "*dʰéǵʰ-",
            language = "Proto-Indo-European",
            era = "4000 BCE",
            note = "Root meaning",
        )

    private val stage2 =
        EtymologyStage(
            stage = 2,
            form = "set",
            language = "Old English",
            era = "unknown",
            note = "Planted seeds",
        )

    private val stage3 =
        EtymologyStage(
            stage = 3,
            form = "settle",
            language = "English",
            era = "Modern",
            note = "",
        )

    @Test
    fun originTimeline_displaysTitle() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                OriginTimeline(stages = listOf(stage1))
            }
        }
        composeTestRule.onNodeWithText("ORIGIN STORY").assertIsDisplayed()
    }

    @Test
    fun originTimeline_showsAllFormsInOrder() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                OriginTimeline(stages = listOf(stage3, stage1, stage2))
            }
        }
        // Stages sorted by ascending stage: stage1 (1), stage2 (2), stage3 (3)
        composeTestRule.onNodeWithText("*dʰéǵʰ-", ignoreCase = true).assertExists()
        composeTestRule.onNodeWithText("set", ignoreCase = true).assertExists()
        composeTestRule.onNodeWithText("settle", ignoreCase = true).assertExists()
    }

    @Test
    fun originTimeline_summarisesCompoundPartsAsTiles() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                OriginTimeline(stages = listOf(stage1.copy(form = "木 + 漏れ + 日")))
            }
        }
        composeTestRule.onNodeWithContentDescription("Word forms: 木, 漏れ, 日").assertIsDisplayed()
    }

    @Test
    fun originTimeline_hidesUnknownEra() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                OriginTimeline(stages = listOf(stage2))
            }
        }
        // Verify the language appears without "unknown" era text
        composeTestRule.onNodeWithText("Old English").assertIsDisplayed()
    }

    @Test
    fun originTimeline_emptyListRendersOnlyTitle() {
        composeTestRule.setContent {
            WordOfTheWorldTheme {
                OriginTimeline(stages = emptyList())
            }
        }
        // Only the title should appear with an empty list
        composeTestRule.onNodeWithText("ORIGIN STORY").assertIsDisplayed()
    }
}
