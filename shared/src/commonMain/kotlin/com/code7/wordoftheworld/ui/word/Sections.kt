package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.Example
import com.code7.wordoftheworld.data.pack.Source
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.culture_example_label
import com.code7.wordoftheworld.resources.culture_section_title
import com.code7.wordoftheworld.resources.source_open_label
import com.code7.wordoftheworld.resources.sources_license_fmt
import com.code7.wordoftheworld.resources.sources_section_title
import com.code7.wordoftheworld.ui.components.SectionCard
import com.code7.wordoftheworld.ui.res.stringResource

private val QuoteBarWidth = 4.dp

/** The culture note as a pull-quote, followed by the example sentence when there is one. */
@Composable
fun CultureSection(
    text: String,
    modifier: Modifier = Modifier,
    example: Example? = null,
) {
    SectionCard(stringResource(Res.string.culture_section_title), Icons.Outlined.FormatQuote, modifier) {
        val barColor = MaterialTheme.colorScheme.tertiary
        Text(
            text,
            Modifier
                .drawBehind {
                    val width = QuoteBarWidth.toPx()
                    val x = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - width
                    drawRoundRect(barColor, Offset(x, 0f), Size(width, size.height), CornerRadius(width / 2))
                }.padding(start = 16.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
        example?.let { ExampleSentence(it) }
    }
}

@Composable
private fun ExampleSentence(example: Example) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            stringResource(Res.string.culture_example_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary,
        )
        Text(example.text, style = MaterialTheme.typography.bodyMedium)
        Text(
            example.translation,
            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
fun SourcesFooter(
    sources: List<Source>,
    license: String = "CC BY-SA 4.0",
    onOpenSource: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        stringResource(Res.string.sources_section_title),
        Icons.AutoMirrored.Outlined.MenuBook,
        modifier,
    ) {
        Column {
            sources.forEach { source -> SourceRow(source) { onOpenSource(source.url) } }
        }
        Text(
            stringResource(Res.string.sources_license_fmt, license),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SourceRow(
    source: Source,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(Res.string.source_open_label), onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(36.dp)
                .background(MaterialTheme.colorScheme.secondaryContainer, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                source.title.take(1).uppercase(),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(source.title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold))
            Text(
                source.license,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.AutoMirrored.Outlined.OpenInNew,
            null,
            Modifier.size(18.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}
