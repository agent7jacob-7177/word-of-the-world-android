package com.code7.wordoftheworld.data.pack

import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ── Enums ────────────────────────────────────────────────────────────────────

@Serializable
enum class PartOfSpeech {
    @SerialName("noun")
    NOUN,

    @SerialName("verb")
    VERB,

    @SerialName("adjective")
    ADJECTIVE,

    @SerialName("adverb")
    ADVERB,

    @SerialName("interjection")
    INTERJECTION,

    @SerialName("phrase")
    PHRASE,

    @SerialName("other")
    OTHER,
}

@Serializable
enum class Continent {
    @SerialName("Africa")
    AFRICA,

    @SerialName("Europe")
    EUROPE,

    @SerialName("Asia")
    ASIA,

    @SerialName("Oceania")
    OCEANIA,

    @SerialName("North America")
    NORTH_AMERICA,

    @SerialName("South America")
    SOUTH_AMERICA,
}

@Serializable
enum class Category {
    @SerialName("nature")
    NATURE,

    @SerialName("food")
    FOOD,

    @SerialName("emotion")
    EMOTION,

    @SerialName("social")
    SOCIAL,

    @SerialName("philosophy")
    PHILOSOPHY,

    @SerialName("craft")
    CRAFT,

    @SerialName("weather")
    WEATHER,

    @SerialName("family")
    FAMILY,

    @SerialName("music")
    MUSIC,

    @SerialName("everyday")
    EVERYDAY,

    @SerialName("time")
    TIME,

    @SerialName("travel")
    TRAVEL,
}

@Serializable
enum class ReviewStatus {
    @SerialName("draft")
    DRAFT,

    @SerialName("checked")
    CHECKED,

    @SerialName("approved")
    APPROVED,
}

// ── Data classes ─────────────────────────────────────────────────────────────

@Serializable
data class Review(
    val status: ReviewStatus,
    @SerialName("drafted_by")
    val draftedBy: String? = null,
    @SerialName("checked_by")
    val checkedBy: String? = null,
    @SerialName("approved_by")
    val approvedBy: String? = null,
    val flags: List<String> = emptyList(),
)

@Serializable
data class Example(
    val text: String,
    val translation: String,
)

@Serializable
data class Language(
    val name: String,
    @SerialName("native_name")
    val nativeName: String,
    @SerialName("iso639_3")
    val iso6393: String,
    @SerialName("family_path")
    val familyPath: List<String>,
    val script: String,
    @SerialName("speakers_approx")
    val speakersApprox: String,
)

@Serializable
data class Region(
    @SerialName("country_iso2")
    val countryIso2: String,
    val name: String,
    val lat: Double,
    val lon: Double,
)

@Serializable
data class EtymologyStage(
    val stage: Int,
    val form: String,
    val language: String,
    val era: String,
    val note: String,
)

@Serializable
data class Fact(
    val text: String,
    @SerialName("source_url")
    val sourceUrl: String,
)

@Serializable
data class Source(
    val title: String,
    val url: String,
    val license: String,
    val revid: Int,
)

/** The word as it is used in English (`english` in docs/CONTENT_FORMAT.md). */
@Serializable
data class EnglishUsage(
    /** The English headword, e.g. `komorebi` for 木漏れ日; spoken with the English voice. */
    val word: String,
    /** Its en.wiktionary page, `#English`. */
    val url: String,
    val revid: Long,
    /** One English sentence that uses [word], shown under "Use in a sentence". */
    val example: String,
    /** `wiktionary` (credited to [url]), `written` or `draft:<model>`. */
    @SerialName("example_from")
    val exampleFrom: String,
) {
    val exampleFromWiktionary: Boolean get() = exampleFrom == "wiktionary"
}

/** A bundled pronunciation clip and its credit (`audio` in docs/CONTENT_FORMAT.md). */
@Serializable
data class Audio(
    /** Path relative to the app's assets, e.g. `audio/saudade-por.ogg`. */
    val file: String,
    /** The Wikimedia Commons file page. */
    @SerialName("source_url")
    val sourceUrl: String,
    val author: String,
    val licence: String,
    @SerialName("licence_url")
    val licenceUrl: String,
    val modified: Boolean,
)

@Serializable
data class Word(
    val id: String,
    val word: String,
    val transliteration: String,
    val ipa: String? = null,
    @SerialName("part_of_speech")
    val partOfSpeech: PartOfSpeech,
    val meaning: String,
    @SerialName("literal_meaning")
    val literalMeaning: String? = null,
    val example: Example? = null,
    val language: Language,
    val regions: List<Region>,
    val continent: Continent,
    val category: Category,
    val etymology: List<EtymologyStage>,
    val culture: String,
    val facts: List<Fact>,
    @SerialName("related_english")
    val relatedEnglish: List<String>,
    val sources: List<Source>,
    val review: Review,
    /** Null when the word has no bundled clip. */
    val audio: Audio? = null,
    /** Null when the word is not used in English (tasks 552, 553). */
    val english: EnglishUsage? = null,
)

@Serializable
data class Pack(
    @SerialName("pack_version")
    val packVersion: Int,
    @SerialName("generated_at")
    val generatedAt: String,
    @SerialName("launch_date")
    val launchDate: String,
    val license: String,
    val attribution: String,
    val schedule: List<String>,
    val words: List<Word>,
)

// ── Extensions ───────────────────────────────────────────────────────────────

val Pack.launchLocalDate: LocalDate
    get() = LocalDate.parse(launchDate)
