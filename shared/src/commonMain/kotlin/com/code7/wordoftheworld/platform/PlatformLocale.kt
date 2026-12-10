package com.code7.wordoftheworld.platform

import androidx.compose.runtime.Composable
import kotlinx.datetime.LocalDate

/** The platform's locale type (`java.util.Locale` on Android, `NSLocale` on iOS). */
expect class PlatformLocale

/** The locale the UI is shown in; recomposes when it changes. */
@Composable
expect fun currentLocale(): PlatformLocale

/** Formats [date] with a CLDR [pattern] in [locale], so month and weekday names are in the user's language. */
expect fun formatLocalized(
    date: LocalDate,
    pattern: String,
    locale: PlatformLocale,
): String

/** The locale's preferred pattern for a CLDR [skeleton] such as `dMMM`. */
expect fun bestDatePattern(
    locale: PlatformLocale,
    skeleton: String,
): String

/** [text] in upper case using [locale]'s rules. */
expect fun uppercaseIn(
    text: String,
    locale: PlatformLocale,
): String

/** English name of the country with ISO 3166-1 alpha-2 [iso2]; throws if the platform has none. */
expect fun englishCountryName(iso2: String): String

/** [value] as `String.format(locale, "%d", value)` writes it (the locale's digits, no grouping). */
expect fun formatInteger(
    value: Long,
    locale: PlatformLocale,
): String
