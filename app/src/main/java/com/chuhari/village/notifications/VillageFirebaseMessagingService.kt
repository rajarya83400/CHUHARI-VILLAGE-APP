package com.chuhari.village.notifications

import com.chuhari.village.data.VillageSampleData
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * High-Priority Firebase Cloud Messaging (FCM) receiver.
 * Handles incoming data/notification pushes for Village Notices, News, and Complaints,
 * wakes the screen when OFF, and displays a high-priority heads-up notification.
 */
class VillageFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        subscribeToVillageTopics()
        saveTokenForCurrentUser(token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val type = data["type"].orEmpty().lowercase()
        val id = data["id"].orEmpty().ifBlank {
            message.messageId ?: System.currentTimeMillis().toString()
        }

        val title = data["title"].orEmpty().ifBlank { message.notification?.title.orEmpty() }
        val body = data["body"].orEmpty().ifBlank { message.notification?.body.orEmpty() }
        val author = data["author"].orEmpty()
        val ward = data["wardLocation"].orEmpty()
        val status = data["status"].orEmpty()
        val isBreaking = data["isBreaking"].equals("true", ignoreCase = true) || type == "notice"
        val isUpdated = data["isUpdated"].equals("true", ignoreCase = true)

        when (type) {
            "complaint" -> {
                VillageNotificationHelper.showComplaintNotification(
                    context = applicationContext,
                    complaintId = id,
                    title = title.ifBlank { "नई ग्राम शिकायत" },
                    wardLocation = ward,
                    reporterName = author,
                    statusLabel = status,
                    remark = body,
                    isUpdated = isUpdated
                )
            }
            "news", "notice" -> {
                VillageNotificationHelper.showNewsNotification(
                    context = applicationContext,
                    newsId = id,
                    title = title.ifBlank { "चुहड़ी गाँव सूचना" },
                    summary = body,
                    author = author,
                    isBreaking = isBreaking,
                    isUpdated = isUpdated
                )
            }
            else -> {
                val openTab = data["open_tab"].orEmpty().ifBlank { "news" }
                VillageNotificationHelper.showFcmAlert(
                    context = applicationContext,
                    alertId = id,
                    title = title,
                    body = body,
                    openTab = openTab
                )
            }
        }
    }

    companion object {
        val VILLAGE_TOPICS = listOf(
            "chuhari_all",
            "chuhari_notices",
            "chuhari_news",
            "chuhari_complaints"
        )

        fun subscribeToVillageTopics() {
            val messaging = FirebaseMessaging.getInstance()
            VILLAGE_TOPICS.forEach { topic ->
                runCatching { messaging.subscribeToTopic(topic) }
            }
            runCatching {
                messaging.token.addOnSuccessListener { token ->
                    if (!token.isNullOrBlank()) {
                        saveTokenForCurrentUser(token)
                    }
                }
            }
        }

        fun saveTokenForCurrentUser(token: String) {
            val uid = FirebaseAuth.getInstance().currentUser?.uid ?: return
            runCatching {
                FirebaseDatabase.getInstance(VillageSampleData.RTDB_URL)
                    .reference
                    .child("users")
                    .child(uid)
                    .child("fcmToken")
                    .setValue(token)
            }
        }
    }
}
