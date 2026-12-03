@file:Suppress("TooManyFunctions")

package com.code7.wordoftheworld.ui.explore

import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.ui.components.fitScale
import com.code7.wordoftheworld.ui.components.flagEmoji
import com.code7.wordoftheworld.ui.quiz.rememberReduceMotion
import com.code7.wordoftheworld.ui.theme.ContinentPalette
import com.code7.wordoftheworld.ui.word.wordSharedBounds
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

private object Sheet {
    const val SCRIM_ALPHA = 0.32f
    const val ENTER_MS = 350
    const val RING_MS = 1100
    const val SHIMMER_MS = 800
    const val SHIMMER_MIN_ALPHA = 0.45f
    const val FULL_CIRCLE = 360f
    const val RING_START = -90f
    const val CARDS = 4
    const val CARDS_PER_KIND = 2
    const val FIT_CHARS = 9
    const val PEEK_FIT_CHARS = 10
    const val BADGE_ALPHA = 0.22f
    val corner = 28.dp
    val cardHeight = 128.dp
    val teaserBars = listOf(64.dp, 40.dp, 52.dp)
    val cardBars = listOf(34.dp, 22.dp)
}

/**
 * Everything a locked word may show. It deliberately has no word, language or meaning, so no locked
 * surface can render them.
 */
data class LockedTeaser(
    val countryIso: String,
    val countryName: String,
    val continent: Continent,
    val unlockDate: LocalDate,
    val daysUntil: Int,
)

fun LockedWordEntry.toTeaser(): LockedTeaser =
    LockedTeaser(countryIso, countryName, word.continent, unlockDate, daysUntilUnlock)

/** How much of the wait from [launch] to [unlockDate] is already over, from 0 to 1, for the countdown ring. */
fun countdownFraction(
    launch: LocalDate,
    unlockDate: LocalDate,
    daysUntil: Int,
): Float {
    val unlockDayNumber = ChronoUnit.DAYS.between(launch, unlockDate) + 1
    if (unlockDayNumber <= 0) return 0f
    return (1f - daysUntil.toFloat() / unlockDayNumber).coerceIn(0f, 1f)
}

/**
 * A country's words for [CountrySheet].
 *
 * @property unlocked unlocked words of this country, newest first.
 * @property locked locked words of this country, soonest first.
 */
data class CountryWords(
    val iso: String,
    val name: String,
    val continent: Continent,
    val unlocked: List<WordEntry>,
    val locked: List<LockedTeaser>,
)

/**
 * Bottom sheet with a scrim, closed by tapping the scrim or going back. It is drawn in the screen's own
 * layout, not in a dialog window, so [wordSharedBounds] can carry the peek card into the word page.
 * Place it last in a full-screen `Box`.
 */
@Composable
fun ExploreSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    BackHandler(onBack = onDismiss)
    val reduceMotion = rememberReduceMotion()
    val enter = remember { Animatable(if (reduceMotion) 1f else 0f) }
    LaunchedEffect(Unit) { enter.animateTo(1f, tween(Sheet.ENTER_MS)) }
    val closeLabel = stringResource(R.string.explore_sheet_close)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = enter.value }
                    .background(Color.Black.copy(alpha = Sheet.SCRIM_ALPHA))
                    .clickable(onClickLabel = closeLabel, onClick = onDismiss)
                    .semantics { contentDescription = closeLabel },
        )
        Surface(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = (LocalConfiguration.current.screenHeightDp * 3 / 4).dp)
                    .graphicsLayer { translationY = (1f - enter.value) * size.height }
                    // Taps on the sheet itself must not reach the scrim or the map behind it.
                    .pointerInput(Unit) { detectTapGestures {} }
                    .semantics { isTraversalGroup = true },
            shape = RoundedCornerShape(topStart = Sheet.corner, topEnd = Sheet.corner),
            color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 22.dp),
            ) {
                Box(
                    modifier =
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .size(width = 36.dp, height = 4.dp)
                            .background(MaterialTheme.colorScheme.outlineVariant, CircleShape),
                )
                Spacer(Modifier.height(12.dp))
                content()
            }
        }
    }
}

/**
 * Peek card of an unlocked word. [unlockDate] is left out when null (e.g. before launch, when today's
 * word has a future calendar date).
 */
@Composable
fun UnlockedPeek(
    word: Word,
    unlockDate: LocalDate?,
    onOpen: (String) -> Unit,
) {
    val colors = ContinentPalette.of(word.continent)
    val flag =
        flagEmoji(
            word.regions
                .firstOrNull()
                ?.countryIso2
                .orEmpty(),
        )
    val kicker = stringResource(R.string.word_kicker, flag, word.language.name, word.partOfSpeech.name.lowercase())
    Column(
        modifier =
            Modifier
                .wordSharedBounds(word.id)
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(colors.brush)
                .clickable { onOpen(word.id) }
                .padding(18.dp),
    ) {
        Text(
            text = kicker.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = Color.White,
        )
        Text(
            text = word.word,
            style = MaterialTheme.typography.displaySmall,
            fontSize = 42.sp * fitScale(word.word, Sheet.PEEK_FIT_CHARS),
            lineHeight = 52.sp,
            fontWeight = FontWeight.Black,
            color = Color.White,
        )
        Text(
            text = word.meaning,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
        )
        PeekFooter(unlockDate, colors.accent) { onOpen(word.id) }
    }
}

@Composable
private fun PeekFooter(
    unlockDate: LocalDate?,
    accent: Color,
    onOpen: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text =
                unlockDate
                    ?.let { stringResource(R.string.explore_sheet_unlocked_on, shortDate(it)) }
                    .orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            modifier = Modifier.weight(1f),
        )
        Button(
            onClick = onOpen,
            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = accent),
        ) {
            Text(stringResource(R.string.explore_sheet_open_word), fontWeight = FontWeight.ExtraBold)
        }
    }
}

/** Teaser of a locked word: where it comes from and when it unlocks. */
@Composable
fun LockedTeaserContent(
    teaser: LockedTeaser,
    ringFraction: Float,
) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.Lock, null, tint = muted, modifier = Modifier.align(Alignment.TopEnd))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = flagEmoji(teaser.countryIso), fontSize = 44.sp)
            Text(
                text = teaser.countryName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
            )
            ContinentLine(teaser.continent)
            // Always the same bars, so they give away nothing about the word's length.
            HiddenBars(Sheet.teaserBars, 22.dp, Modifier.padding(top = 9.dp))
            Countdown(teaser, ringFraction)
            Text(
                text = stringResource(R.string.explore_teaser_note),
                style = MaterialTheme.typography.bodySmall,
                color = muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun Countdown(
    teaser: LockedTeaser,
    ringFraction: Float,
) {
    val tomorrow = teaser.daysUntil == 1
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier =
            Modifier
                .padding(top = 16.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .semantics(mergeDescendants = true) {}
                .padding(start = 12.dp, end = 20.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        CountdownRing(ringFraction)
        Column {
            val label = if (tomorrow) R.string.explore_teaser_unlocks else R.string.explore_teaser_unlocks_in
            Text(stringResource(label), style = MaterialTheme.typography.labelMedium, color = muted)
            Text(
                text =
                    if (tomorrow) {
                        stringResource(R.string.explore_tomorrow)
                    } else {
                        pluralStringResource(R.plurals.explore_teaser_days, teaser.daysUntil, teaser.daysUntil)
                    },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(shortDate(teaser.unlockDate), style = MaterialTheme.typography.bodySmall, color = muted)
        }
    }
}

@Composable
private fun CountdownRing(fraction: Float) {
    val reduceMotion = rememberReduceMotion()
    val sweep = remember(fraction) { Animatable(if (reduceMotion) fraction else 0f) }
    LaunchedEffect(fraction) { sweep.animateTo(fraction, tween(Sheet.RING_MS)) }
    val track = MaterialTheme.colorScheme.outlineVariant
    val arc = MaterialTheme.colorScheme.primary
    Canvas(modifier = Modifier.size(58.dp).padding(3.dp)) {
        val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(color = track, radius = size.minDimension / 2, style = stroke)
        drawArc(
            color = arc,
            startAngle = Sheet.RING_START,
            sweepAngle = Sheet.FULL_CIRCLE * sweep.value,
            useCenter = false,
            style = stroke,
        )
    }
}

@Composable
private fun HiddenBars(
    widths: List<androidx.compose.ui.unit.Dp>,
    barHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val shimmer =
        if (rememberReduceMotion()) {
            null
        } else {
            rememberInfiniteTransition(label = "shimmer").animateFloat(
                initialValue = 1f,
                targetValue = Sheet.SHIMMER_MIN_ALPHA,
                animationSpec =
                    infiniteRepeatable(tween(Sheet.SHIMMER_MS, easing = LinearEasing), RepeatMode.Reverse),
                label = "shimmerAlpha",
            )
        }
    Row(
        modifier = modifier.clearAndSetSemantics {}.graphicsLayer { alpha = shimmer?.value ?: 1f },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        widths.forEach { width ->
            Box(
                Modifier
                    .size(width = width, height = barHeight)
                    .background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(8.dp)),
            )
        }
    }
}

@Composable
private fun ContinentLine(continent: Continent) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.size(9.dp).background(ContinentPalette.of(continent).accent, CircleShape))
        Text(
            text = ExploreViewModel.label(continent),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A country's words: unlocked cards first, then locked teasers, then "See all" when some do not fit. */
@Composable
fun CountrySheet(
    country: CountryWords,
    onOpen: (String) -> Unit,
    onLocked: (LockedTeaser) -> Unit,
    onSeeAll: () -> Unit,
) {
    val total = country.unlocked.size + country.locked.size
    // Two of each when possible; the other kind fills the places one kind cannot.
    val unlockedShown =
        minOf(country.unlocked.size, maxOf(Sheet.CARDS_PER_KIND, Sheet.CARDS - country.locked.size))
    val lockedShown = minOf(country.locked.size, Sheet.CARDS - unlockedShown)

    CountryHeader(country, total)
    val cards: List<@Composable (Modifier) -> Unit> =
        country.unlocked.take(unlockedShown).map { entry ->
            @Composable { modifier: Modifier -> UnlockedCard(entry, onOpen, modifier) }
        } +
            country.locked.take(lockedShown).map { teaser ->
                @Composable { modifier: Modifier -> LockedCard(teaser, onLocked, modifier) }
            }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        cards.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { card -> card(Modifier.weight(1f)) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }

    val moreUnlocked = country.unlocked.size - unlockedShown
    val moreLocked = country.locked.size - lockedShown
    if (moreUnlocked + moreLocked > 0) {
        val parts =
            listOfNotNull(
                moreUnlocked.takeIf { it > 0 }?.let { stringResource(R.string.explore_country_more_unlocked, it) },
                moreLocked.takeIf { it > 0 }?.let { stringResource(R.string.explore_country_more_locked, it) },
            )
        TextButton(onClick = onSeeAll, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text(
                text = stringResource(R.string.explore_country_see_all, total, parts.joinToString()),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun CountryHeader(
    country: CountryWords,
    total: Int,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(text = flagEmoji(country.iso), fontSize = 34.sp)
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text =
                    stringResource(
                        R.string.explore_country_title,
                        country.name,
                        ExploreViewModel.label(country.continent),
                    ),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = stringResource(R.string.explore_country_progress, country.unlocked.size, total),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    val fraction = if (total > 0) country.unlocked.size.toFloat() / total else 0f
    Box(
        Modifier
            .padding(top = 10.dp, bottom = 12.dp)
            .fillMaxWidth()
            .height(5.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction)
                .height(5.dp)
                .background(ContinentPalette.of(country.continent).accent),
        )
    }
}

@Composable
private fun UnlockedCard(
    entry: WordEntry,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .wordSharedBounds(entry.id)
                .height(Sheet.cardHeight)
                .clip(RoundedCornerShape(20.dp))
                .background(ContinentPalette.of(entry.word.continent).brush)
                .clickable(onClickLabel = stringResource(R.string.a11y_open_word)) { onOpen(entry.id) }
                .padding(horizontal = 13.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = entry.wordText,
                fontSize = 22.sp * fitScale(entry.wordText, Sheet.FIT_CHARS),
                fontWeight = FontWeight.Black,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = flagEmoji(entry.countryIso),
                style = MaterialTheme.typography.labelSmall,
                modifier =
                    Modifier
                        .background(Color.White.copy(alpha = Sheet.BADGE_ALPHA), RoundedCornerShape(7.dp))
                        .padding(horizontal = 6.dp, vertical = 1.dp),
            )
        }
        Text(entry.languageName, style = MaterialTheme.typography.labelSmall, color = Color.White)
        Text(
            text = entry.meaning,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}

@Composable
private fun LockedCard(
    teaser: LockedTeaser,
    onClick: (LockedTeaser) -> Unit,
    modifier: Modifier = Modifier,
) {
    val wait =
        if (teaser.daysUntil == 1) {
            stringResource(R.string.explore_tomorrow)
        } else {
            pluralStringResource(R.plurals.explore_in_days, teaser.daysUntil, teaser.daysUntil)
        }
    val description =
        stringResource(
            R.string.explore_locked_card,
            teaser.countryName,
            ExploreViewModel.label(teaser.continent),
            wait,
        )
    Column(
        modifier =
            modifier
                .height(Sheet.cardHeight)
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                .dashedOutline(MaterialTheme.colorScheme.outlineVariant)
                .clickable { onClick(teaser) }
                .semantics { contentDescription = description }
                .padding(horizontal = 13.dp, vertical = 10.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(text = flagEmoji(teaser.countryIso), fontSize = 18.sp, modifier = Modifier.weight(1f))
            Icon(
                Icons.Default.Lock,
                null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp),
            )
        }
        Text(
            text = teaser.countryName,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        ContinentLine(teaser.continent)
        HiddenBars(Sheet.cardBars, 9.dp, Modifier.padding(top = 6.dp))
        Spacer(Modifier.weight(1f))
        Text(
            text = wait,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier =
                Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
        )
    }
}

private fun Modifier.dashedOutline(color: Color): Modifier =
    drawBehind {
        val dash = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
        drawRoundRect(
            color = color,
            cornerRadius = CornerRadius(20.dp.toPx()),
            style = Stroke(width = 3.dp.toPx(), pathEffect = dash),
        )
    }

@Composable
internal fun shortDate(date: LocalDate): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(date, locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEdMMM"), locale).format(date)
    }
}
