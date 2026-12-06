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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.domain.quiz.Progress
import java.time.LocalDate
import java.time.format.DateTimeFormatter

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
    val locale = LocalConfiguration.current.locales[0]
    val pattern = stringResource(R.string.today_date_pattern)
    Row(
        modifier.fillMaxWidth().padding(start = 20.dp, end = 18.dp, top = 10.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            DateTimeFormatter.ofPattern(pattern, locale).format(date),
            Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Black),
        )
        Pill(
            stringResource(R.string.today_streak_pill, progress.streak),
            stringResource(R.string.today_streak_description, progress.streak),
        )
        Pill(
            stringResource(R.string.today_xp_pill, progress.xp),
            stringResource(R.string.today_xp_description, progress.xp),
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
