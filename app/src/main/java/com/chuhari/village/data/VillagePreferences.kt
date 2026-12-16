package com.chuhari.village.data

import android.content.Context
import android.content.SharedPreferences
import com.chuhari.village.model.AppLanguage
import org.json.JSONObject

/**
 * Stores lightweight local UI preferences (language) and seen news/notice
 * signatures so real-time & background notifications only alert on genuinely
 * new or updated village news/notices.
 * All village data, users, roles, and records live in Firebase Realtime Database.
 */
class VillagePreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("chuhari_village_prefs", Context.MODE_PRIVATE)

    fun loadLanguage(): AppLanguage {
        val raw = prefs.getString(KEY_LANGUAGE, AppLanguage.HINDI.name)
        return runCatching { AppLanguage.valueOf(raw ?: AppLanguage.HINDI.name) }
            .getOrDefault(AppLanguage.HINDI)
    }

    fun saveLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.name).apply()
    }

    fun hasInitializedNewsSync(): Boolean = prefs.getBoolean(KEY_NEWS_SYNC_INIT, false)

    fun setInitializedNewsSync() {
        prefs.edit().putBoolean(KEY_NEWS_SYNC_INIT, true).apply()
    }

    fun loadSeenNewsSignatures(): MutableMap<String, String> {
        val raw = prefs.getString(KEY_SEEN_NEWS_SIGS, null) ?: return mutableMapOf()
        return runCatching {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optString(k, "")
            }
            map
        }.getOrDefault(mutableMapOf())
    }

    fun saveSeenNewsSignatures(map: Map<String, String>) {
        val obj = JSONObject()
        // Keep latest 200 entries so prefs stay tiny
        map.entries.take(200).forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_SEEN_NEWS_SIGS, obj.toString()).apply()
    }

    fun markNewsAsSeen(newsId: String, signature: String) {
        val current = loadSeenNewsSignatures()
        current[newsId] = signature
        saveSeenNewsSignatures(current)
    }

    fun hasInitializedComplaintsSync(): Boolean = prefs.getBoolean(KEY_COMPLAINTS_SYNC_INIT, false)

    fun setInitializedComplaintsSync() {
        prefs.edit().putBoolean(KEY_COMPLAINTS_SYNC_INIT, true).apply()
    }

    fun loadSeenComplaintSignatures(): MutableMap<String, String> {
        val raw = prefs.getString(KEY_SEEN_COMPLAINT_SIGS, null) ?: return mutableMapOf()
        return runCatching {
            val obj = JSONObject(raw)
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optString(k, "")
            }
            map
        }.getOrDefault(mutableMapOf())
    }

    fun saveSeenComplaintSignatures(map: Map<String, String>) {
        val obj = JSONObject()
        map.entries.take(200).forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_SEEN_COMPLAINT_SIGS, obj.toString()).apply()
    }

    companion object {
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_NEWS_SYNC_INIT = "news_sync_initialized"
        private const val KEY_SEEN_NEWS_SIGS = "seen_news_signatures"
        private const val KEY_COMPLAINTS_SYNC_INIT = "complaints_sync_initialized"
        private const val KEY_SEEN_COMPLAINT_SIGS = "seen_complaint_signatures"

        fun newsSignature(title: String, fullBody: String, isBreaking: Boolean): String =
            "${title.trim()}|${fullBody.trim()}|$isBreaking"

        fun complaintSignature(title: String, status: String, remark: String): String =
            "${title.trim()}|${status.trim()}|${remark.trim()}"
    }
}
