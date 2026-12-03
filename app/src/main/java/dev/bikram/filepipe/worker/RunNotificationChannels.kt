package dev.bikram.filepipe.worker

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import dev.bikram.filepipe.R
import dev.bikram.filepipe.notifications.NotificationGroup

/**
 * Single definition + creation point for the rule-run notification channels (progress + summary).
 * The same two channels were previously created with identical, copy-pasted definitions in
 * FileOrganizerWorker, RunAllScheduledRulesWorker, ManualRunForegroundService, and
 * DevOptionsViewModel. Idempotent — safe to call before every notification. Each channel is created every time, not
 * only the first: that is what moves an existing channel into its group (see [NotificationGroup]), and it changes
 * nothing else about a channel that exists.
 */
object RunNotificationChannels {
    fun ensure(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationGroup.RUNS.assign(
                context,
                NotificationChannel(
                    FileOrganizerWorker.CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                },
            ),
        )
        manager.createNotificationChannel(
            NotificationGroup.RUNS.assign(
                context,
                NotificationChannel(
                    FileOrganizerWorker.SUMMARY_CHANNEL_ID,
                    context.getString(R.string.notification_summary_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.notification_summary_channel_desc)
                },
            ),
        )
    }
}
