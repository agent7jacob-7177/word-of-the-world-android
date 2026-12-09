package com.code7.wordoftheworld.ui

import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Formats [date] with a CLDR [pattern] in [locale], so month and weekday names are in the user's language.
 *
 * kotlinx-datetime's format DSL only has English names, so this is the one place the app still uses java.time.
 * An iOS version needs its own implementation (NSDateFormatter).
 */
internal fun formatLocalized(
    date: LocalDate,
    pattern: String,
    locale: Locale,
): String = DateTimeFormatter.ofPattern(pattern, locale).format(date.toJavaLocalDate())
