package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.data.pack.EnglishUsage
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.english_usage_credit
import com.code7.wordoftheworld.resources.english_usage_title
import com.code7.wordoftheworld.resources.source_open_label
import com.code7.wordoftheworld.ui.components.SectionCard
import com.code7.wordoftheworld.ui.res.stringResource

/**
 * "Use in a sentence": one English sentence that uses the word (task 552), with the English headword in bold.
 * Shown only for words used in English; a sentence taken from Wiktionary is credited with a link to the entry.
 */
@Composable
fun EnglishUsageSection(
    english: EnglishUsage,
    onOpenSource: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        stringResource(Res.string.english_usage_title),
        Icons.Outlined.Translate,
        modifier.testTag(WordPageKeys.ENGLISH_USAGE_TAG),
    ) {
        Text(highlighted(english.example, english.word), style = MaterialTheme.typography.bodyLarge)
        if (english.exampleFromWiktionary) {
            Text(
                stringResource(Res.string.english_usage_credit),
                Modifier
                    .clickable(onClickLabel = stringResource(Res.string.source_open_label)) {
                        onOpenSource(english.url)
                    }.heightIn(min = 48.dp)
                    .padding(vertical = 14.dp),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

/** [sentence] with each use of [word] (any case, with an -s or 's ending) in bold. */
internal fun highlighted(
    sentence: String,
    word: String,
) = buildAnnotatedString {
    val uses = Regex("(?<![\\p{L}'’-])${Regex.escape(word)}(?:s|es|'s|’s)?(?![\\p{L}'’-])", RegexOption.IGNORE_CASE)
    var start = 0
    uses.findAll(sentence).forEach { match ->
        append(sentence.substring(start, match.range.first))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(match.value) }
        start = match.range.last + 1
    }
    append(sentence.substring(start))
}
