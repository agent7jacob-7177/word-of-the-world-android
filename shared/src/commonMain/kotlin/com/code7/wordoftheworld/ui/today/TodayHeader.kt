package com.code7.wordoftheworld.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.platform.currentLocale
import com.code7.wordoftheworld.platform.formatLocalized
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.today_date_pattern
import com.code7.wordoftheworld.resources.today_streak_description
import com.code7.wordoftheworld.resources.today_streak_pill
import com.code7.wordoftheworld.resources.today_xp_description
import com.code7.wordoftheworld.resources.today_xp_pill
import com.code7.wordoftheworld.ui.res.stringResource
import kotlinx.datetime.LocalDate

/**
 * The date on the left, the streak and XP pills on the right. There is one word per day, so the date alone says which
 * word this is (the old "Word #N" counter was dropped, task 550).
 */
@Composable
internal fun TodayHeader(
    date: LocalDate,
    progress: Progress,
    modifier: Modifier = Modifier,
) {
    val locale = currentLocale()
    val pattern = stringResource(Res.string.today_date_pattern)
    Row(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 18.dp, top = 10.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            formatLocalized(date, pattern, locale),
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
        )
        Pill(
            stringResource(Res.string.today_streak_pill, progress.streak),
            stringResource(Res.string.today_streak_description, progress.streak),
        )
        Pill(
            stringResource(Res.string.today_xp_pill, progress.xp),
            stringResource(Res.string.today_xp_description, progress.xp),
        )
    }
}

@Composable
private fun Pill(
    text: String,
    description: String,
) {
    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
        Text(
            text,
            Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clearAndSetSemantics { contentDescription = description },
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
        )
    }
}
