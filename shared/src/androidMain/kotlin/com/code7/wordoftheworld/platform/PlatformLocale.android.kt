package com.code7.wordoftheworld.platform

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

actual typealias PlatformLocale = Locale

@Composable
actual fun currentLocale(): PlatformLocale = LocalConfiguration.current.locales[0]

actual fun formatLocalized(
    date: LocalDate,
    pattern: String,
    locale: PlatformLocale,
): String = DateTimeFormatter.ofPattern(pattern, locale).format(date.toJavaLocalDate())

actual fun bestDatePattern(
    locale: PlatformLocale,
    skeleton: String,
): String = DateFormat.getBestDateTimePattern(locale, skeleton)

actual fun uppercaseIn(
    text: String,
    locale: PlatformLocale,
): String = text.uppercase(locale)

actual fun englishCountryName(iso2: String): String =
    Locale
        .Builder()
        .setRegion(iso2)
        .build()
        .getDisplayCountry(Locale.ENGLISH)

actual fun formatInteger(
    value: Long,
    locale: PlatformLocale,
): String = String.format(locale, "%d", value)
