package com.code7.wordoftheworld.notify

import com.code7.wordoftheworld.data.pack.PackRepository
import com.code7.wordoftheworld.domain.DailyWordSelector
import com.code7.wordoftheworld.platform.AppLog
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.notification_daily_word_text
import com.code7.wordoftheworld.resources.notification_daily_word_title
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.getString
import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import kotlin.time.Clock

/**
 * Daily word notifications on iOS. An app cannot run code when a local notification fires, so instead of a
 * daily job (Android's WorkManager) the next [DAYS_AHEAD] notifications are scheduled up front, each with
 * that day's word. Every app start re-syncs them (NotificationSync), which keeps the queue topped up.
 */
class IosDailyReminders(
    private val packRepository: PackRepository,
    private val scope: CoroutineScope,
) : DailyReminders {
    private val center = UNUserNotificationCenter.currentNotificationCenter()
    private var job: Job? = null

    override fun schedule(time: LocalTime) {
        job?.cancel()
        job =
            scope.launch {
                val pack = packRepository.pack.filterNotNull().first()
                center.removePendingNotificationRequestsWithIdentifiers(identifiers())
                val zone = TimeZone.currentSystemDefault()
                val now = Clock.System.now().toLocalDateTime(zone)
                val today = Clock.System.todayIn(zone)
                val upcoming =
                    (0 until DAYS_AHEAD)
                        .map { offset -> offset to today.plus(offset, DateTimeUnit.DAY) }
                        .filter { (_, date) -> LocalDateTime(date, time) > now }
                        .mapNotNull { (offset, date) ->
                            runCatching { Triple(offset, date, DailyWordSelector.wordFor(pack, date)) }
                                .onFailure { AppLog.w(TAG, "No word for $date", it) }
                                .getOrNull()
                        }
                for ((offset, date, word) in upcoming) {
                    val content =
                        UNMutableNotificationContent().apply {
                            setTitle(getString(Res.string.notification_daily_word_title, word.word))
                            setBody(
                                getString(Res.string.notification_daily_word_text, word.meaning, word.language.name),
                            )
                            setSound(UNNotificationSound.defaultSound)
                        }
                    val trigger =
                        UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
                            components(date, time),
                            false,
                        )
                    center.addNotificationRequest(
                        UNNotificationRequest.requestWithIdentifier(identifier(offset), content, trigger),
                    ) { error -> if (error != null) AppLog.w(TAG, "Could not schedule $date: $error") }
                }
            }
    }

    override fun cancel() {
        job?.cancel()
        center.removePendingNotificationRequestsWithIdentifiers(identifiers())
    }

    private fun components(
        date: LocalDate,
        time: LocalTime,
    ): NSDateComponents =
        NSDateComponents().apply {
            setYear(date.year.toLong())
            setMonth(date.month.ordinal.toLong() + 1)
            setDay(date.day.toLong())
            setHour(time.hour.toLong())
            setMinute(time.minute.toLong())
        }

    private fun identifiers(): List<String> = (0 until DAYS_AHEAD).map(::identifier)

    private fun identifier(offset: Int) = "daily-word-$offset"

    private companion object {
        const val TAG = "IosDailyReminders"

        /** iOS keeps at most 64 pending local notifications per app. */
        const val DAYS_AHEAD = 30
    }
}
