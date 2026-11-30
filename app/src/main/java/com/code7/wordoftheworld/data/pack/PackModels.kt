package com.code7.wordoftheworld.data.pack

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate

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

@Suppress("ConstructorParameterNaming")
@Serializable
data class Review(
    val status: ReviewStatus,
    val drafted_by: String? = null,
    val checked_by: String? = null,
    val approved_by: String? = null,
    val flags: List<String> = emptyList(),
)

@Serializable
data class Example(
    val text: String,
    val translation: String,
)

@Suppress("ConstructorParameterNaming")
@Serializable
data class Language(
    val name: String,
    val native_name: String,
    val iso639_3: String,
    val family_path: List<String>,
    val script: String,
    val speakers_approx: String,
)

@Suppress("ConstructorParameterNaming")
@Serializable
data class Region(
    val country_iso2: String,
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

@Suppress("ConstructorParameterNaming")
@Serializable
data class Fact(
    val text: String,
    val source_url: String,
)

@Serializable
data class Source(
    val title: String,
    val url: String,
    val license: String,
    val revid: Int,
)

@Suppress("ConstructorParameterNaming")
@Serializable
data class Word(
    val id: String,
    val word: String,
    val transliteration: String,
    val ipa: String? = null,
    val part_of_speech: PartOfSpeech,
    val meaning: String,
    val literal_meaning: String? = null,
    val example: Example? = null,
    val language: Language,
    val regions: List<Region>,
    val continent: Continent,
    val category: Category,
    val etymology: List<EtymologyStage>,
    val culture: String,
    val facts: List<Fact>,
    val related_english: List<String>,
    val sources: List<Source>,
    val review: Review,
)

@Suppress("ConstructorParameterNaming")
@Serializable
data class Pack(
    val pack_version: Int,
    val generated_at: String,
    val launch_date: String,
    val license: String,
    val attribution: String,
    val schedule: List<String>,
    val words: List<Word>,
)

// ── Extensions ───────────────────────────────────────────────────────────────

val Pack.launchLocalDate: LocalDate
    get() = LocalDate.parse(launch_date)
