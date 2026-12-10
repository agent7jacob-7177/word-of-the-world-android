package com.code7.wordoftheworld.notify

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.code7.wordoftheworld.MainActivity
import com.code7.wordoftheworld.R
import com.code7.wordoftheworld.WotwApp
import com.code7.wordoftheworld.data.pack.Word
import com.code7.wordoftheworld.domain.DailyWordSelector
import com.code7.wordoftheworld.resources.Res
import com.code7.wordoftheworld.resources.notification_channel_daily_word
import com.code7.wordoftheworld.resources.notification_daily_word_text
import com.code7.wordoftheworld.resources.notification_daily_word_title
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.getString
import kotlin.time.Clock

class DailyWordWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val repository = (applicationContext as WotwApp).container.packRepository
        if (repository.pack.value == null) repository.load()
        val pack = repository.pack.value
        if (pack == null) {
            Log.w(TAG, "No word pack available; skipping notification")
            return Result.success()
        }
        runCatching { DailyWordSelector.wordFor(pack, Clock.System.todayIn(TimeZone.currentSystemDefault())) }
            .onFailure { Log.w(TAG, "No word for today; skipping notification", it) }
            .getOrNull()
            ?.let { post(it) }
        return Result.success()
    }

    private suspend fun post(word: Word) {
        val context = applicationContext
        if (!NotificationPermission.isGranted(context)) return

        val manager = context.getSystemService(NotificationManager::class.java)
        // Creating an existing channel is a no-op, so the user's channel settings are kept.
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(Res.string.notification_channel_daily_word),
                NotificationManager.IMPORTANCE_DEFAULT,
            ),
        )

        // A fresh task opens the app on its start destination, Today.
        val openToday =
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val contentIntent =
            PendingIntent.getActivity(
                context,
                0,
                openToday,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val text = getString(Res.string.notification_daily_word_text, word.meaning, word.language.name)
        val notification =
            Notification
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(getString(Res.string.notification_daily_word_title, word.word))
                .setContentText(text)
                .setStyle(Notification.BigTextStyle().bigText(text))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "daily_word"
        private const val NOTIFICATION_ID = 1
        private const val TAG = "DailyWordWorker"
    }
}
