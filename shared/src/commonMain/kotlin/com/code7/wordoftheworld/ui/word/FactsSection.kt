package com.code7.wordoftheworld.ui.word

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.data.pack.Fact
import com.code7.wordoftheworld.platform.rememberReduceMotion
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.fact_number
import com.code7.wordoftheworld.resources.fact_page_description
import com.code7.wordoftheworld.resources.fact_source_chip
import com.code7.wordoftheworld.resources.fact_source_description
import com.code7.wordoftheworld.resources.facts_heading
import com.code7.wordoftheworld.resources.source
import com.code7.wordoftheworld.resources.source_wikipedia
import com.code7.wordoftheworld.resources.source_wiktionary
import com.code7.wordoftheworld.ui.components.GradientHero
import com.code7.wordoftheworld.ui.quiz.QuizMotion
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.theme.ContinentPalette

private object Facts {
    const val CHIP_ALPHA = 0.18f
    const val DOT_MS = 250
}

/**
 * "Did you know?" cards in a horizontal pager with page dots. The first card has the colours of
 * [continent]; the following cards take those of the other continents.
 */
@Composable
fun FactsSection(
    facts: List<Fact>,
    onOpenSource: (String) -> Unit,
    modifier: Modifier = Modifier,
    continent: Continent = Continent.ASIA,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            stringResource(Res.string.facts_heading),
            Modifier.padding(horizontal = 4.dp).semantics { heading() },
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
        )
        if (facts.isEmpty()) return@Column
        val pager = rememberPagerState { facts.size }
        HorizontalPager(
            state = pager,
            // The next card peeks in from the side to show that there is more.
            contentPadding = PaddingValues(end = if (facts.size > 1) 44.dp else 0.dp),
            pageSpacing = 12.dp,
            // All pages are measured, so the pager keeps the height of the tallest card.
            beyondViewportPageCount = facts.size - 1,
            verticalAlignment = Alignment.Top,
        ) { page ->
            val colorIndex = (continent.ordinal + page) % Continent.entries.size
            FactCard(page + 1, facts[page], Continent.entries[colorIndex], onOpenSource)
        }
        if (facts.size > 1) PageDots(pager, Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun FactCard(
    number: Int,
    fact: Fact,
    continent: Continent,
    onOpenSource: (String) -> Unit,
) {
    GradientHero(
        ContinentPalette.of(continent),
        Modifier.fillMaxWidth(),
        cornerRadius = 24.dp,
        contentPadding = 18.dp,
    ) {
        Column(Modifier.fillMaxWidth().heightIn(min = 168.dp)) {
            Text(
                stringResource(Res.string.fact_number, number),
                color = Color.White,
                style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, fontWeight = FontWeight.Black),
            )
            Text(
                fact.text,
                Modifier.padding(top = 4.dp),
                color = Color.White,
                style = MaterialTheme.typography.bodyMedium,
            )
            SourceChip(number, fact.sourceUrl, onOpenSource)
        }
    }
}

@Composable
private fun SourceChip(
    number: Int,
    url: String,
    onOpenSource: (String) -> Unit,
) {
    val name =
        stringResource(
            when {
                "wiktionary.org" in url -> Res.string.source_wiktionary
                "wikipedia.org" in url -> Res.string.source_wikipedia
                else -> Res.string.source
            },
        )
    val description = stringResource(Res.string.fact_source_description, number)
    Surface(
        onClick = { onOpenSource(url) },
        modifier = Modifier.padding(top = 8.dp).semantics { contentDescription = description },
        shape = CircleShape,
        color = Color.White.copy(alpha = Facts.CHIP_ALPHA),
        contentColor = Color.White,
    ) {
        Text(
            stringResource(Res.string.fact_source_chip, name),
            Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@Composable
private fun PageDots(
    pager: PagerState,
    modifier: Modifier = Modifier,
) {
    val reduceMotion = rememberReduceMotion()
    val description = stringResource(Res.string.fact_page_description, pager.currentPage + 1, pager.pageCount)
    Row(
        modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        repeat(pager.pageCount) { page ->
            val selected = page == pager.currentPage
            val width by animateDpAsState(
                if (selected) 20.dp else 7.dp,
                QuizMotion.smooth(reduceMotion, Facts.DOT_MS),
                label = "dot",
            )
            val color =
                if (selected) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                }
            Box(Modifier.height(7.dp).width(width).background(color, CircleShape))
        }
    }
}
