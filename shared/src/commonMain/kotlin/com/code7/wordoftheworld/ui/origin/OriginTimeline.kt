package com.code7.wordoftheworld.ui.origin

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.EtymologyStage
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.section_origin_story
import com.code7.wordoftheworld.ui.components.SectionCard
import com.code7.wordoftheworld.ui.res.stringResource
import com.code7.wordoftheworld.ui.theme.WordOfTheWorldTheme
import com.code7.wordoftheworld.ui.word.formParts
import com.code7.wordoftheworld.ui.word.isolateRtlRuns

private val DotSize = 12.dp
private val StageSpacing = 12.dp

@Composable
fun OriginTimeline(
    stages: List<EtymologyStage>,
    modifier: Modifier = Modifier,
) {
    val sortedStages = stages.sortedBy { it.stage }
    SectionCard(stringResource(Res.string.section_origin_story), Icons.Outlined.Spa, modifier) {
        val tiles =
            sortedStages.flatMap { stage -> formParts(stage.form).map { FormTile(it, stage.language) } }
        if (tiles.isNotEmpty()) OriginTiles(tiles)
        Column {
            sortedStages.forEachIndexed { index, stage ->
                TimelineRow(stage = stage, isLast = index == sortedStages.size - 1)
            }
        }
    }
}

@Composable
private fun TimelineRow(
    stage: EtymologyStage,
    isLast: Boolean,
) {
    val dotColor = MaterialTheme.colorScheme.primary
    val titleLineHeight = MaterialTheme.typography.titleMedium.lineHeight
    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .drawBehind {
                    val radius = DotSize.toPx() / 2
                    val x = if (layoutDirection == LayoutDirection.Ltr) radius else size.width - radius
                    // The dot sits on the middle of the stage title's first line.
                    val dot = Offset(x, titleLineHeight.toPx() / 2)
                    if (!isLast) {
                        // Runs past the bottom of this row to the next row's dot.
                        drawLine(
                            color = Color.Gray.copy(alpha = 0.4f),
                            start = dot,
                            end = Offset(x, size.height + dot.y),
                            strokeWidth = 2.dp.toPx(),
                        )
                    }
                    drawCircle(color = dotColor, radius = radius, center = dot)
                },
    ) {
        TimelineContent(stage = stage, isLast = isLast)
    }
}

@Composable
private fun TimelineContent(
    stage: EtymologyStage,
    isLast: Boolean,
) {
    Column(
        modifier =
            Modifier
                .padding(start = DotSize + 16.dp, bottom = if (isLast) 0.dp else StageSpacing)
                .semantics(mergeDescendants = true, properties = {}),
    ) {
        Text(
            text = isolateRtlRuns(stage.form),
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
