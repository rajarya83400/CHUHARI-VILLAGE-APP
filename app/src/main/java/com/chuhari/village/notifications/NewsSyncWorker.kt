package com.chuhari.village.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.chuhari.village.data.VillagePreferences
import com.chuhari.village.data.VillageSampleData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Lightweight background worker backup so users receive high-priority alerts
 * for new/updated village news, notices, AND complaints even when FCM Cloud Function isn't deployed yet.
 */
class NewsSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = VillagePreferences(applicationContext)
        val newsOk = syncNews(prefs)
        val complaintsOk = syncComplaints(prefs)
        if (newsOk || complaintsOk) Result.success() else Result.retry()
    }

    private fun fetchJsonObject(path: String): JSONObject? {
        return runCatching {
            val url = URL("${VillageSampleData.RTDB_URL}/$path.json")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 8000
                requestMethod = "GET"
            }
            val code = conn.responseCode
            if (code !in 200..299) {
                conn.disconnect()
                return null
            }
            val raw = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            if (raw.isBlank() || raw == "null") null else JSONObject(raw)
        }.getOrNull()
    }

    private fun syncNews(prefs: VillagePreferences): Boolean {
        val root = fetchJsonObject("news") ?: return false
        val seen = prefs.loadSeenNewsSignatures()
        val initialized = prefs.hasInitializedNewsSync()
        val updatedSeen = seen.toMutableMap()

        val keys = root.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            val obj = root.optJSONObject(id) ?: continue
            val title = obj.optString("title", "").trim()
            if (title.isBlank()) continue
            val fullBody = obj.optString("fullBody", "").trim()
            val summary = obj.optString("summary", "").ifBlank { fullBody.take(140) }
            val author = obj.optString("author", "")
            val isBreaking = obj.optBoolean("isBreaking", false)
            val sig = VillagePreferences.newsSignature(title, fullBody, isBreaking)

            val prevSig = seen[id]
            if (initialized && prevSig != sig) {
                VillageNotificationHelper.showNewsNotification(
                    context = applicationContext,
                    newsId = id,
                    title = title,
                    summary = summary,
                    author = author,
                    isBreaking = isBreaking,
                    isUpdated = prevSig != null
                )
            }
            updatedSeen[id] = sig
        }

        prefs.saveSeenNewsSignatures(updatedSeen)
        if (!initialized) prefs.setInitializedNewsSync()
        return true
    }

    private fun syncComplaints(prefs: VillagePreferences): Boolean {
        val root = fetchJsonObject("complaints") ?: return false
        val seen = prefs.loadSeenComplaintSignatures()
        val initialized = prefs.hasInitializedComplaintsSync()
        val updatedSeen = seen.toMutableMap()

        val keys = root.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            val obj = root.optJSONObject(id) ?: continue
            val title = obj.optString("title", "").trim()
            if (title.isBlank()) continue
            val ward = obj.optString("wardLocation", "")
            val reporter = obj.optString("reporterName", "")
            val status = obj.optString("status", "SUBMITTED")
            val remark = obj.optString("officialRemark", "")
            val sig = VillagePreferences.complaintSignature(title, status, remark)

            val prevSig = seen[id]
            if (initialized && prevSig != sig) {
                VillageNotificationHelper.showComplaintNotification(
                    context = applicationContext,
                    complaintId = id,
                    title = title,
                    wardLocation = ward,
                    reporterName = reporter,
                    statusLabel = statusToHindiLabel(status),
                    remark = remark,
                    isUpdated = prevSig != null
                )
            }
            updatedSeen[id] = sig
        }

        prefs.saveSeenComplaintSignatures(updatedSeen)
        if (!initialized) prefs.setInitializedComplaintsSync()
        return true
    }

    private fun statusToHindiLabel(status: String): String = when (status.uppercase()) {
        "IN_REVIEW" -> "जाँच में"
        "IN_PROGRESS" -> "काम जारी"
        "RESOLVED" -> "हल हो गई"
        else -> "दर्ज हुई"
    }
}
