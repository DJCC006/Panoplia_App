package com.panoplia.platform.notifications

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Construye y muestra la notificación del recordatorio. Al tocarla se abre la app. */
class ReminderNotifier @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    @SuppressLint("MissingPermission") // areNotificationsEnabled() incluye el permiso.
    fun show(habit: String, readingDone: Boolean, dueReviews: Int) {
        val manager = NotificationManagerCompat.from(context)
        if (!manager.areNotificationsEnabled()) return
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(context.getString(R.string.notifications_channel_reminder))
                .build(),
        )
        val text = text(habit, readingDone, dueReviews)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.notifications_ic_shield)
            .setContentTitle(context.getString(R.string.notifications_reminder_title))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setContentIntent(openApp())
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    internal fun text(habit: String, readingDone: Boolean, dueReviews: Int): String {
        val pending = when {
            readingDone -> context.resources.getQuantityString(R.plurals.notifications_reminder_reviews, dueReviews, dueReviews)
            dueReviews > 0 -> context.resources.getQuantityString(R.plurals.notifications_reminder_reading_and_reviews, dueReviews, dueReviews)
            else -> context.getString(R.string.notifications_reminder_reading)
        }
        return if (habit.isBlank()) {
            pending.replaceFirstChar(Char::titlecase)
        } else {
            context.getString(R.string.notifications_reminder_with_habit, habit.trim(), pending)
        }
    }

    private fun openApp(): PendingIntent? =
        context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        }

    companion object {
        const val CHANNEL_ID = "daily_reminder"
        const val NOTIFICATION_ID = 1
    }
}
