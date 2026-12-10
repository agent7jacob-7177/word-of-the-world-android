package com.code7.wordoftheworld.platform

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.intl.Locale
import kotlinx.cinterop.BetaInteropApi
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toNSDate
import platform.Foundation.NSDateFormatter
import platform.Foundation.NSLocale
import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSString
import platform.Foundation.NSTimeZone
import platform.Foundation.create
import platform.Foundation.timeZoneForSecondsFromGMT
import platform.Foundation.uppercaseStringWithLocale

actual typealias PlatformLocale = NSLocale

@Composable
actual fun currentLocale(): PlatformLocale = NSLocale(localeIdentifier = Locale.current.toLanguageTag())

actual fun formatLocalized(
    date: LocalDate,
    pattern: String,
    locale: PlatformLocale,
): String {
    val formatter = NSDateFormatter()
    formatter.locale = locale
    formatter.timeZone = NSTimeZone.timeZoneForSecondsFromGMT(0)
    formatter.dateFormat = pattern
    return formatter.stringFromDate(date.atStartOfDayIn(TimeZone.UTC).toNSDate())
}

actual fun bestDatePattern(
    locale: PlatformLocale,
    skeleton: String,
): String = NSDateFormatter.dateFormatFromTemplate(skeleton, 0u, locale) ?: skeleton

@OptIn(BetaInteropApi::class)
actual fun uppercaseIn(
    text: String,
    locale: PlatformLocale,
): String = NSString.create(string = text).uppercaseStringWithLocale(locale)

actual fun englishCountryName(iso2: String): String =
    requireNotNull(NSLocale(localeIdentifier = "en").displayNameForKey(platform.Foundation.NSLocaleCountryCode, iso2)) {
        "No country name for $iso2"
    }

actual fun formatInteger(
    value: Long,
    locale: PlatformLocale,
): String {
    val formatter = NSNumberFormatter()
    formatter.locale = locale
    formatter.usesGroupingSeparator = false
    return formatter.stringFromNumber(NSNumber(longLong = value)) ?: value.toString()
}
