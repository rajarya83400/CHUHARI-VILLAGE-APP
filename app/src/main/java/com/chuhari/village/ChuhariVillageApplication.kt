package com.chuhari.village

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.chuhari.village.data.VillagePreferences
import com.chuhari.village.data.VillageSampleData
import com.chuhari.village.notifications.NewsSyncWorker
import com.chuhari.village.notifications.VillageFirebaseMessagingService
import com.chuhari.village.notifications.VillageNotificationHelper
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit

class ChuhariVillageApplication : Application(), ImageLoaderFactory {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var newsListener: ValueEventListener? = null
    private var complaintsListener: ValueEventListener? = null

    override fun onCreate() {
        super.onCreate()
        VillageNotificationHelper.ensureChannels(this)

        val db = FirebaseDatabase.getInstance(VillageSampleData.RTDB_URL)
        runCatching { db.setPersistenceEnabled(true) }
        db.goOnline()

        attachRealtimeNewsNotifications(db)
        attachRealtimeComplaintNotifications(db)

        // Subscribe to FCM village topics & schedule WorkManager off the main thread
        appScope.launch(Dispatchers.IO) {
            VillageFirebaseMessagingService.subscribeToVillageTopics()
            scheduleBackgroundNewsSync()
        }
    }

    /**
     * Global tuned Coil ImageLoader: 25% memory cache + 60MB disk cache + hardware bitmaps
     * so images scroll at buttery 60/120 FPS with zero stutter.
     */
    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "village_image_cache"))
                    .maxSizeBytes(100L * 1024L * 1024L)
                    .build()
            }
            .allowHardware(true)
            .allowRgb565(true)
            .respectCacheHeaders(false)
            .crossfade(false)
            .build()
    }

    /**
     * Real-time Firebase RTDB observer on `/news` — runs diffing off the main thread
     * and wakes screen with a high-priority heads-up alert on any new/updated news or notice.
     */
    private fun attachRealtimeNewsNotifications(db: FirebaseDatabase) {
        val prefs = VillagePreferences(this)
        val newsRef = db.reference.child("news")
        newsRef.keepSynced(true)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                appScope.launch(Dispatchers.IO) {
                    val items = snapshot.children.mapNotNull { child ->
                        val id = child.key ?: return@mapNotNull null
                        val title = child.child("title").value?.toString().orEmpty().trim()
                        if (title.isBlank()) return@mapNotNull null
                        val fullBody = child.child("fullBody").value?.toString().orEmpty().trim()
                        val summary = child.child("summary").value?.toString().orEmpty()
                            .ifBlank { fullBody.take(140) }
                        val author = child.child("author").value?.toString().orEmpty()
                        val breakingRaw = child.child("isBreaking").value
                        val isBreaking = when (breakingRaw) {
                            is Boolean -> breakingRaw
                            is String -> breakingRaw.equals("true", ignoreCase = true)
                            is Number -> breakingRaw.toInt() != 0
                            else -> false
                        }
                        NewsNotifPayload(id, title, fullBody, summary, author, isBreaking)
                    }

                    val seen = prefs.loadSeenNewsSignatures()
                    val initialized = prefs.hasInitializedNewsSync()
                    val updatedSeen = seen.toMutableMap()

                    for (item in items) {
                        val sig = VillagePreferences.newsSignature(item.title, item.fullBody, item.isBreaking)
                        val prevSig = seen[item.id]
                        if (initialized && prevSig != sig) {
                            VillageNotificationHelper.showNewsNotification(
                                context = this@ChuhariVillageApplication,
                                newsId = item.id,
                                title = item.title,
                                summary = item.summary,
                                author = item.author,
                                isBreaking = item.isBreaking,
                                isUpdated = prevSig != null
                            )
                        }
                        updatedSeen[item.id] = sig
                    }

                    prefs.saveSeenNewsSignatures(updatedSeen)
                    if (!initialized) {
                        prefs.setInitializedNewsSync()
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) { /* Keep listening */ }
        }
        newsRef.addValueEventListener(listener)
        newsListener = listener
    }

    /**
     * Real-time Firebase RTDB observer on `/complaints` — fires high-priority alert
     * whenever a new village complaint is submitted or Mukhiya updates complaint status/remark.
     */
    private fun attachRealtimeComplaintNotifications(db: FirebaseDatabase) {
        val prefs = VillagePreferences(this)
        val complaintsRef = db.reference.child("complaints")
        complaintsRef.keepSynced(true)

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                appScope.launch(Dispatchers.IO) {
                    val items = snapshot.children.mapNotNull { child ->
                        val id = child.key ?: return@mapNotNull null
                        val title = child.child("title").value?.toString().orEmpty().trim()
                        if (title.isBlank()) return@mapNotNull null
                        val ward = child.child("wardLocation").value?.toString().orEmpty()
                        val reporter = child.child("reporterName").value?.toString().orEmpty()
                        val status = child.child("status").value?.toString().orEmpty().ifBlank { "SUBMITTED" }
                        val remark = child.child("officialRemark").value?.toString().orEmpty()
                        ComplaintNotifPayload(id, title, ward, reporter, status, remark)
                    }

                    val seen = prefs.loadSeenComplaintSignatures()
                    val initialized = prefs.hasInitializedComplaintsSync()
                    val updatedSeen = seen.toMutableMap()

                    for (item in items) {
                        val sig = VillagePreferences.complaintSignature(item.title, item.status, item.remark)
                        val prevSig = seen[item.id]
                        if (initialized && prevSig != sig) {
                            val statusHi = when (item.status.uppercase()) {
                                "IN_REVIEW" -> "जाँच में"
                                "IN_PROGRESS" -> "काम जारी"
                                "RESOLVED" -> "हल हो गई"
                                else -> "दर्ज हुई"
                            }
                            VillageNotificationHelper.showComplaintNotification(
                                context = this@ChuhariVillageApplication,
                                complaintId = item.id,
                                title = item.title,
                                wardLocation = item.ward,
                                reporterName = item.reporter,
                                statusLabel = statusHi,
                                remark = item.remark,
                                isUpdated = prevSig != null
                            )
                        }
                        updatedSeen[item.id] = sig
                    }

                    prefs.saveSeenComplaintSignatures(updatedSeen)
                    if (!initialized) {
                        prefs.setInitializedComplaintsSync()
                    }
                }
            }

            override fun onCancelled(error: DatabaseError) { /* Keep listening */ }
        }
        complaintsRef.addValueEventListener(listener)
        complaintsListener = listener
    }

    private fun scheduleBackgroundNewsSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<NewsSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "chuhari_village_news_sync",
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    private data class NewsNotifPayload(
        val id: String,
        val title: String,
        val fullBody: String,
        val summary: String,
        val author: String,
        val isBreaking: Boolean
    )

    private data class ComplaintNotifPayload(
        val id: String,
        val title: String,
        val ward: String,
        val reporter: String,
        val status: String,
        val remark: String
    )
}
