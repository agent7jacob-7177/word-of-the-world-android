package com.code7.wordoftheworld.ui.origin

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.data.pack.EtymologyStage
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme

@Composable
fun OriginTimeline(
    stages: List<EtymologyStage>,
    modifier: Modifier = Modifier,
) {
    val title = stringResource(R.string.origin_title)

    Column(modifier = modifier) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp).semantics { heading() },
        )

        val sortedStages = stages.sortedBy { it.stage }

        sortedStages.forEachIndexed { index, stage ->
            val isLast = index == sortedStages.size - 1
            TimelineRow(stage = stage, isLast = isLast)
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun TimelineRow(
    stage: EtymologyStage,
    isLast: Boolean,
) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        TimelineVisual(isLast = isLast)
        TimelineContent(stage = stage)
    }
}

@Composable
private fun TimelineVisual(isLast: Boolean) {
    val primaryColor = MaterialTheme.colorScheme.primary
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            modifier = Modifier.width(2.dp).height(if (isLast) 32.dp else 56.dp),
        ) {
            drawLine(
                color = Color.Gray.copy(alpha = 0.4f),
                start = Offset(0f, 0f),
                end = Offset(0f, size.height),
                strokeWidth = 2.dp.toPx(),
            )
        }
        Canvas(modifier = Modifier.size(12.dp)) {
            drawCircle(
                color = primaryColor,
                radius = 6.dp.toPx(),
            )
        }
    }
}

@Composable
private fun TimelineContent(stage: EtymologyStage) {
    Column(
        modifier =
            Modifier
                .padding(start = 16.dp)
                .semantics(mergeDescendants = true, properties = {}),
    ) {
        Text(
            text = stage.form,
            style = MaterialTheme.typography.titleMedium,
            textDecoration = TextDecoration.Underline,
        )
        val eraText =
            if (stage.era.lowercase() == "unknown") {
                stage.language
            } else {
                "${stage.language} · ${stage.era}"
            }
        Text(
            text = eraText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (stage.note.isNotBlank()) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stage.note,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OriginTimelinePreview() {
    WordOfTheWorldTheme {
        val previewStages =
            listOf(
                EtymologyStage(
                    stage = 1,
                    form = "*dʰéǵʰ- (to root)",
                    language = "Proto-Indo-European",
                    era = "4000 BCE",
                    note = "The reconstructed root meaning 'to root, to set down'",
                ),
                EtymologyStage(
                    stage = 2,
                    form = "dʰé-set",
                    language = "Proto-Germanic",
                    era = "500 BCE",
                    note = "",
                ),
                EtymologyStage(
                    stage = 3,
                    form = "set",
                    language = "Old English",
                    era = "unknown",
                    note = "Planted seeds, placed in the earth",
                ),
            )
        OriginTimeline(stages = previewStages)
    }
}
