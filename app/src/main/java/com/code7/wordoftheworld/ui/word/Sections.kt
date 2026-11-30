package com.code7.wordoftheworld.ui.word

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.data.pack.Fact
import com.code7.wordoftheworld.data.pack.Language
import com.code7.wordoftheworld.data.pack.Region
import com.code7.wordoftheworld.data.pack.Source

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSection(
    language: Language,
    regions: List<Region>,
    modifier: Modifier = Modifier,
) {
    val familyText = language.familyPath.joinToString(" › ")
    val regionNames = regions.joinToString(", ") { it.name }

    OutlinedCard(
        modifier = modifier.padding(16.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.language_section_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = language.name,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = language.nativeName,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = stringResource(R.string.language_family, familyText),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = stringResource(R.string.script, language.script),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = stringResource(R.string.speakers, language.speakersApprox),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 2.dp),
            )
            Text(
                text = stringResource(R.string.spoken_in, regionNames),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CultureSection(
    text: String,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        modifier = modifier.padding(16.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.culture_section_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FactsSection(
    facts: List<Fact>,
    onOpenSource: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        modifier = modifier.padding(16.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(R.string.facts_section_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            if (facts.isNotEmpty()) {
                // Plain Column: this card sits inside the page's LazyColumn, and a nested
                // vertically scrolling list crashes with an infinite height constraint.
                Column(
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    facts.forEachIndexed { index, fact ->
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(
                                text = "${index + 1}. ${fact.text}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            TextButton(
                                onClick = { onOpenSource(fact.sourceUrl) },
                                modifier = Modifier.padding(start = 8.dp, top = 2.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.source),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SourcesFooter(
    sources: List<Source>,
    license: String = "CC BY-SA 4.0",
    onOpenSource: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(
        modifier = modifier.padding(16.dp),
    ) {
        Column(
            modifier =
                Modifier
                    .padding(16.dp)
                    .fillMaxWidth(),
        ) {
            Text(
                text = stringResource(R.string.sources_section_title),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
            )
            sources.forEach { source ->
                Text(
                    text = source.title,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier =
                        Modifier
                            .padding(top = 2.dp)
                            .clickable { onOpenSource(source.url) },
                )
            }
            Text(
                text = "Text available under $license",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
fun SectionsPreviews() {
    Column {
        LanguageSection(
            language =
                Language(
                    name = "Japanese",
                    nativeName = "日本語",
                    iso6393 = "jpn",
                    familyPath = listOf("Japonic", "Altaic", "Indo-European"),
                    script = "Hiragana, Katakana, Kanji",
                    speakersApprox = "125 million",
                ),
            regions =
                listOf(
                    Region(
                        countryIso2 = "JP",
                        name = "Japan",
                        lat = 36.0,
                        lon = 138.0,
                    ),
                ),
        )
        CultureSection(
            text = "Greeting from women in the afternoon.",
        )
        FactsSection(
            facts =
                listOf(
                    Fact(
                        text = "Originated as polite greeting in Edo period.",
                        sourceUrl = "https://example.com/fact1",
                    ),
                    Fact(
                        text = "Used during daytime hours only.",
                        sourceUrl = "https://example.com/fact2",
                    ),
                ),
            onOpenSource = { /* no-op */ },
        )
        SourcesFooter(
            sources =
                listOf(
                    Source(
                        title = "Etymological Dictionary of Japanese",
                        url = "https://example.com/source1",
                        license = "CC BY-SA 4.0",
                        revid = 12345,
                    ),
                ),
            license = "CC BY-SA 4.0",
            onOpenSource = { /* no-op */ },
        )
    }
}
