package com.code7.wordoftheworld.ui.passport

import com.code7.wordoftheworld.data.pack.Continent
import com.code7.wordoftheworld.data.pack.Region
import com.code7.wordoftheworld.domain.quiz.Progress
import com.code7.wordoftheworld.domain.quiz.Stamp
import kotlinx.datetime.LocalDate

private fun stamp(
    title: String,
    region: Region,
    continent: Continent,
    date: String,
) = StampItem(
    wordId = title,
    title = title,
    countryIso2 = region.countryIso2,
    country = region.name,
    date = LocalDate.parse(date),
    continent = continent,
    region = region,
    canOpen = true,
)

/** Newest first; Singapore has no outline on the map, so it becomes a pin. */
internal val StampFixtures =
    listOf(
        stamp("komorebi", Region("JP", "Japan", 36.2, 138.3), Continent.ASIA, "2027-01-08"),
        stamp("sisu", Region("FI", "Finland", 64.0, 26.0), Continent.EUROPE, "2027-01-07"),
        stamp("ubuntu", Region("ZA", "South Africa", -29.0, 24.0), Continent.AFRICA, "2027-01-06"),
        stamp("aroha", Region("NZ", "New Zealand", -41.0, 174.0), Continent.OCEANIA, "2027-01-05"),
        stamp("sobremesa", Region("MX", "Mexico", 23.6, -102.5), Continent.NORTH_AMERICA, "2027-01-04"),
        stamp("saudade", Region("BR", "Brazil", -14.2, -51.9), Continent.SOUTH_AMERICA, "2027-01-03"),
        stamp("kiasu", Region("SG", "Singapore", 1.35, 103.8), Continent.ASIA, "2027-01-02"),
    )

internal fun readyState(
    stamps: List<StampItem> = StampFixtures,
    xp: Int = 368,
    streak: Int = 7,
) = PassportUiState.Ready(
    progress = Progress(xp, streak, stamps.map { Stamp(it.wordId, it.countryIso2, it.date) }),
    stamps = stamps,
    remaining = 6,
)
