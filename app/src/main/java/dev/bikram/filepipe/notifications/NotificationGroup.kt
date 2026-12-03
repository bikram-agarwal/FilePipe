package dev.bikram.filepipe.notifications

import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.content.Context
import androidx.annotation.StringRes
import dev.bikram.filepipe.R

/**
 * The headings the app's notification channels are listed under in Android's notification settings. A channel that
 * belongs to no group is shown under "Other", so every channel is put in one of these as it is created.
 *
 * A channel that already exists and has no group is moved into its group by creating it again (nothing else about it
 * changes), so a channel is created again each time rather than only the first time.
 * PARITY: Remember has the same file, with its own groups.
 */
enum class NotificationGroup(
    val id: String,
    @param:StringRes private val labelRes: Int,
) {
    /** The rule-run notifications: progress, and the summary after a run. */
    RUNS("group_runs", R.string.notification_group_runs),

    /** The app itself: update alerts. */
    APP("group_app", R.string.notification_group_app),
    ;

    /** Creates this group (and renames it if its label changed), then puts [channel] in it. Call before creating [channel]. */
    fun assign(
        context: Context,
        channel: NotificationChannel,
    ): NotificationChannel {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return channel
        manager.createNotificationChannelGroup(NotificationChannelGroup(id, context.getString(labelRes)))
        channel.group = id
        return channel
    }
}
