package com.code7.wordoftheworld.screenshots

import com.code7.wordoftheworld.data.pack.Category
import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.data.pack.EtymologyStage
import com.code7.wordoftheworld.data.pack.Example
import com.code7.wordoftheworld.data.pack.Fact
import com.code7.wordoftheworld.data.pack.Language
import com.code7.wordoftheworld.data.pack.PartOfSpeech
import com.code7.wordoftheworld.data.pack.Region
import com.code7.wordoftheworld.data.pack.Review
import com.code7.wordoftheworld.data.pack.ReviewStatus
import com.code7.wordoftheworld.data.pack.Source
import com.code7.wordoftheworld.data.pack.Word

// Sample words for scripts that the fixture pack lacks. They exist to exercise text rendering only.

internal val ArabicWord: Word =
    scriptWord(
        word = "طَرَب",
        transliteration = "ṭarab",
        meaning = "A state of rapture brought on by music",
        example = Example("أطربني صوت العود.", "The sound of the oud enraptured me."),
        language =
            Language(
                name = "Arabic",
                nativeName = "العربية",
                iso6393 = "ara",
                familyPath = listOf("Afro-Asiatic", "Semitic"),
                script = "Arabic",
                speakersApprox = "about 370 million",
            ),
        region = Region(countryIso2 = "EG", name = "Egypt", lat = 26.8, lon = 30.8),
    )

internal val HindiWord: Word =
    scriptWord(
        word = "जुगाड़",
        transliteration = "jugāṛ",
        meaning = "An inventive, improvised fix made with whatever is at hand",
        example = Example("हमने कोई जुगाड़ कर लिया।", "We worked out some kind of fix."),
        language =
            Language(
                name = "Hindi",
                nativeName = "हिन्दी",
                iso6393 = "hin",
                familyPath = listOf("Indo-European", "Indo-Aryan"),
                script = "Devanagari",
                speakersApprox = "about 600 million",
            ),
        region = Region(countryIso2 = "IN", name = "India", lat = 20.6, lon = 79.0),
    )

internal val ThaiWord: Word =
    scriptWord(
        word = "เกรงใจ",
        transliteration = "kreng chai",
        meaning = "A considerate reluctance to trouble or impose on someone",
        example = Example("ฉันเกรงใจเพื่อนบ้าน", "I don't want to trouble the neighbours."),
        language =
            Language(
                name = "Thai",
                nativeName = "ภาษาไทย",
                iso6393 = "tha",
                familyPath = listOf("Kra-Dai", "Tai"),
                script = "Thai",
                speakersApprox = "about 60 million",
            ),
        region = Region(countryIso2 = "TH", name = "Thailand", lat = 15.9, lon = 101.0),
    )

@Suppress("LongParameterList")
private fun scriptWord(
    word: String,
    transliteration: String,
    meaning: String,
    example: Example,
    language: Language,
    region: Region,
): Word =
    Word(
        id = "sample-${language.iso6393}",
        word = word,
        transliteration = transliteration,
        partOfSpeech = PartOfSpeech.NOUN,
        meaning = meaning,
        example = example,
        language = language,
        regions = listOf(region),
        continent = Continent.ASIA,
        category = Category.EVERYDAY,
        etymology =
            listOf(
                EtymologyStage(
                    stage = 1,
                    form = word,
                    language = language.name,
                    era = "unknown",
                    note = "Sample etymology note for $word (${language.nativeName}).",
                ),
            ),
        culture = "Sample culture text for $word, written in ${language.nativeName}.",
        facts = listOf(Fact("Sample fact about $word.", "https://example.com/fact")),
        relatedEnglish = emptyList(),
        sources = listOf(Source("Sample source — $word", "https://example.com/source", "CC BY-SA 4.0", 1)),
        review = Review(status = ReviewStatus.DRAFT),
    )
