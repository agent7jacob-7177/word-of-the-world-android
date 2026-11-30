package com.code7.wordoftheworld.ui.map

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.code7.wordoftheworld.data.pack.Region
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WorldMapTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sectionShowsTitleCaptionAndDescribedMap() {
        composeRule.setContent {
            WorldMapSection(
                regions =
                    listOf(
                        Region(countryIso2 = "JP", name = "Japan", lat = 36.0, lon = 138.0),
                        Region(countryIso2 = "MV", name = "Malé Atoll", lat = 3.2, lon = 73.2),
                    ),
            )
        }
        val description = "Map highlighting Japan, Maldives"

        composeRule.waitUntil(LOAD_TIMEOUT_MS) {
            composeRule
                .onAllNodes(hasContentDescription(description))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNodeWithContentDescription(description).assertIsDisplayed()
        composeRule.onNodeWithText("Where it's spoken").assertIsDisplayed()
        composeRule.onNodeWithText("Japan, Malé Atoll").assertIsDisplayed()
    }

    private companion object {
        const val LOAD_TIMEOUT_MS = 5_000L
    }
}
