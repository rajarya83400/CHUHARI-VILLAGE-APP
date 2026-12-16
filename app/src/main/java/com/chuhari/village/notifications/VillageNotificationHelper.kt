package com.chuhari.village.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.chuhari.village.MainActivity
import com.chuhari.village.R
import java.util.concurrent.ConcurrentHashMap

object VillageNotificationHelper {

    // Fresh high-importance channel ID so Android always uses MAX heads-up + lock-screen visibility
    const val HIGH_ALERTS_CHANNEL_ID = "chuhari_village_high_alerts_v2"
    const val EXTRA_OPEN_TAB = "open_tab"

    private val VIBRATION_PATTERN = longArrayOf(0L, 300L, 180L, 300L)
    private val recentAlertTimestamps = ConcurrentHashMap<String, Long>()

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val channel = NotificationChannel(
                HIGH_ALERTS_CHANNEL_ID,
                "चुहड़ी गाँव ज़रूरी अलर्ट (News, Notices & Complaints)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "गाँव के नोटिस, समाचार और शिकायतों की हाई-प्रायोरिटी सूचना (स्क्रीन ऑन अलर्ट सहित)"
                enableVibration(true)
                vibrationPattern = VIBRATION_PATTERN
                enableLights(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(soundUri, audioAttrs)
            }
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Briefly wakes up the device screen (4.5s) when a high-priority village notice,
     * news, or complaint arrives while the phone screen is OFF.
     */
    @Suppress("DEPRECATION")
    fun wakeScreenBriefly(context: Context) {
        runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            if (!pm.isInteractive) {
                val wakeLock = pm.newWakeLock(
                    PowerManager.SCREEN_BRIGHT_WAKE_LOCK or
                        PowerManager.ACQUIRE_CAUSES_WAKEUP or
                        PowerManager.ON_AFTER_RELEASE,
                    "ChuhariVillage:HighPriorityAlert"
                )
                wakeLock.acquire(4_500L)
            }
        }
    }

    private fun shouldSuppressDuplicate(dedupeKey: String): Boolean {
        val now = System.currentTimeMillis()
        val prev = recentAlertTimestamps.put(dedupeKey, now)
        if (recentAlertTimestamps.size > 100) {
            recentAlertTimestamps.entries.removeIf { now - it.value > 60_000L }
        }
        return prev != null && (now - prev) < 25_000L
    }

    private fun hasPostPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    fun showNewsNotification(
        context: Context,
        newsId: String,
        title: String,
        summary: String,
        author: String,
        isBreaking: Boolean,
        isUpdated: Boolean
    ) {
        val dedupeKey = "news_${newsId}_${title}_${isUpdated}"
        if (shouldSuppressDuplicate(dedupeKey)) return

        val headerTitle = when {
            isUpdated -> "🔄 नोटिस / समाचार अपडेट: $title"
            isBreaking -> "🚨 ज़रूरी गाँव नोटिस: $title"
            else -> "📰 नया गाँव समाचार: $title"
        }
        val bodyText = buildString {
            append(summary.ifBlank { title })
            if (author.isNotBlank()) {
                append("\n— ")
                append(author)
            }
        }
        postHighPriorityNotification(
            context = context,
            notificationId = "news_$newsId".hashCode(),
            title = headerTitle,
            shortText = summary.ifBlank { title },
            bigText = bodyText,
            openTab = "news"
        )
    }

    fun showComplaintNotification(
        context: Context,
        complaintId: String,
        title: String,
        wardLocation: String,
        reporterName: String,
        statusLabel: String,
        remark: String,
        isUpdated: Boolean
    ) {
        val dedupeKey = "complaint_${complaintId}_${statusLabel}_${remark}"
        if (shouldSuppressDuplicate(dedupeKey)) return

        val headerTitle = if (isUpdated) {
            "🏛️ शिकायत अपडेट ($statusLabel): $title"
        } else {
            "📢 नई ग्राम शिकायत: $title"
        }
        val shortText = when {
            isUpdated && remark.isNotBlank() -> remark
            wardLocation.isNotBlank() -> "स्थान: $wardLocation"
            else -> title
        }
        val bigText = buildString {
            if (wardLocation.isNotBlank()) append("📍 स्थान: $wardLocation\n")
            if (reporterName.isNotBlank()) append("👤 शिकायतकर्ता: $reporterName\n")
            if (isUpdated && statusLabel.isNotBlank()) append("✅ स्थिति: $statusLabel\n")
            if (remark.isNotBlank()) append("💬 टिप्पणी: $remark")
        }.trim().ifBlank { title }

        postHighPriorityNotification(
            context = context,
            notificationId = "complaint_$complaintId".hashCode(),
            title = headerTitle,
            shortText = shortText,
            bigText = bigText,
            openTab = "complaints"
        )
    }

    fun showFcmAlert(
        context: Context,
        alertId: String,
        title: String,
        body: String,
        openTab: String
    ) {
        val dedupeKey = "fcm_${alertId}_${title}"
        if (shouldSuppressDuplicate(dedupeKey)) return

        postHighPriorityNotification(
            context = context,
            notificationId = "fcm_$alertId".hashCode(),
            title = title.ifBlank { "चुहड़ी गाँव सूचना" },
            shortText = body.ifBlank { title },
            bigText = body.ifBlank { title },
            openTab = openTab
        )
    }

    private fun postHighPriorityNotification(
        context: Context,
        notificationId: Int,
        title: String,
        shortText: String,
        bigText: String,
        openTab: String
    ) {
        ensureChannels(context)
        if (!hasPostPermission(context)) return

        // Wake the screen briefly if currently OFF so the villager sees the alert immediately!
        wakeScreenBriefly(context)

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_TAB, openTab)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, HIGH_ALERTS_CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(shortText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVibrate(VIBRATION_PATTERN)
            .setContentIntent(pendingIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }
}
