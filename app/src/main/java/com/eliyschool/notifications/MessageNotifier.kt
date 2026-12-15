package com.eliyschool.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.eliyschool.MainActivity
import com.eliyschool.R
import com.eliyschool.data.local.AppDatabase
import com.eliyschool.data.local.StudyGroupMessageEntity
import com.eliyschool.data.preferences.UserPreferencesRepository
import com.eliyschool.data.remote.GroupsRepository
import com.eliyschool.data.remote.UnreadInGroup
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/** True while an ELIYSCHOOL screen is visible; the app then shows its own in-app banner instead. */
object AppVisibility {
    @Volatile
    var foreground: Boolean = false
}

object MessageNotifier {
    const val CHANNEL_ID = "study_hub_messages"
    private const val WORK_NAME = "study-hub-message-check"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Study Hub messages", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "New messages and quiz challenges from your study groups"
            }
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    /** Checks for new group messages about every 15 minutes while the app is closed. */
    fun schedule(context: Context) {
        val request = PeriodicWorkRequestBuilder<MessageCheckWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    /** Short readable text for a message: challenges and scores are stored as JSON or plain text. */
    fun preview(m: StudyGroupMessageEntity): String = when (m.messageType) {
        "CHALLENGE" -> "sent a quiz challenge. Can you beat it?"
        else -> m.content.take(140)
    }

    fun show(context: Context, group: UnreadInGroup) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val last = group.fresh.lastOrNull() ?: return
        val intent = Intent(context, MainActivity::class.java).apply {
            data = Uri.parse("eliyschool://open?group=${Uri.encode(group.groupId)}")
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pending = PendingIntent.getActivity(
            context, group.groupId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val style = NotificationCompat.InboxStyle()
        group.unread.takeLast(5).forEach { style.addLine("${it.senderName}: ${preview(it)}") }
        val count = group.unread.size
        style.setSummaryText(if (count == 1) "1 new message" else "$count new messages")
        val n = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_message)
            .setContentTitle(group.groupName)
            .setContentText("${last.senderName}: ${preview(last)}")
            .setStyle(style)
            .setNumber(count)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setContentIntent(pending)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(group.groupId.hashCode(), n)
    }

    fun cancel(context: Context, groupId: String) {
        NotificationManagerCompat.from(context).cancel(groupId.hashCode())
    }
}

class MessageCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (AppVisibility.foreground) return Result.success()
        return runCatching {
            val ctx = applicationContext
            val repo = GroupsRepository(ctx, AppDatabase.getInstance(ctx))
            if (!repo.hasAccount()) return Result.success()
            val name = UserPreferencesRepository(ctx).profileFlow.first().name
            repo.checkUnread(name).filter { it.fresh.isNotEmpty() }.forEach { MessageNotifier.show(ctx, it) }
            Result.success()
        }.getOrElse { Result.success() }
    }
}
