package com.amanvilla.materialsstoke.data

import android.content.Context
import com.amanvilla.materialsstoke.model.Site
import com.amanvilla.materialsstoke.model.WorkAssignment
import com.amanvilla.materialsstoke.model.normalizeName

class NotificationSyncState(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    fun hasAskedNotificationPermission(): Boolean {
        return prefs.getBoolean(KEY_ASKED_NOTIF_PERM, false)
    }

    fun markNotificationPermissionAsked() {
        prefs.edit().putBoolean(KEY_ASKED_NOTIF_PERM, true).apply()
    }

    fun getLastWorkTimestamp(uid: String): Long {
        if (uid.isBlank()) return 0L
        return synchronized(LOCK) {
            prefs.getLong(workKey(uid), 0L)
        }
    }

    fun getLastSiteTimestamp(uid: String): Long {
        if (uid.isBlank()) return 0L
        return synchronized(LOCK) {
            prefs.getLong(siteKey(uid), 0L)
        }
    }

    /**
     * Thread-safely checks for work updates newer than the stored watermark for [uid].
     * On first run (watermark == 0L), seeds the watermark without emitting notifications
     * for historical records.
     */
    fun consumeNewWorkUpdates(
        uid: String,
        currentDisplayName: String,
        items: List<WorkAssignment>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<WorkAssignment> {
        if (uid.isBlank()) return emptyList()
        return synchronized(LOCK) {
            val key = workKey(uid)
            val lastTs = prefs.getLong(key, 0L)
            val maxItemTs = items.maxOfOrNull { it.updatedAt } ?: 0L
            if (lastTs <= 0L) {
                val seedTs = maxOf(maxItemTs, nowMillis)
                prefs.edit().putLong(key, seedTs).apply()
                return@synchronized emptyList()
            }

            if (maxItemTs > lastTs) {
                prefs.edit().putLong(key, maxItemTs).apply()
            }

            filterUnseenWorkUpdates(
                items = items,
                lastSeenTs = lastTs,
                currentUid = uid,
                currentDisplayName = currentDisplayName
            )
        }
    }

    /**
     * Thread-safely checks for site updates newer than the stored watermark for [uid].
     * On first run (watermark == 0L), seeds the watermark without emitting notifications
     * for historical records.
     */
    fun consumeNewSiteUpdates(
        uid: String,
        currentDisplayName: String,
        sites: List<Site>,
        nowMillis: Long = System.currentTimeMillis()
    ): List<Site> {
        if (uid.isBlank()) return emptyList()
        return synchronized(LOCK) {
            val key = siteKey(uid)
            val lastTs = prefs.getLong(key, 0L)
            val maxItemTs = sites.maxOfOrNull { it.updatedAt } ?: 0L
            if (lastTs <= 0L) {
                val seedTs = maxOf(maxItemTs, nowMillis)
                prefs.edit().putLong(key, seedTs).apply()
                return@synchronized emptyList()
            }

            if (maxItemTs > lastTs) {
                prefs.edit().putLong(key, maxItemTs).apply()
            }

            filterUnseenSiteUpdates(
                sites = sites,
                lastSeenTs = lastTs,
                currentUid = uid,
                currentDisplayName = currentDisplayName
            )
        }
    }

    private fun workKey(uid: String) = "last_work_ts_$uid"
    private fun siteKey(uid: String) = "last_site_ts_$uid"

    companion object {
        private const val PREFS_NAME = "materials_stoke_notif_prefs"
        private const val KEY_ASKED_NOTIF_PERM = "asked_notif_permission"
        private val LOCK = Any()

        fun isOwnUpdate(
            updatedByUid: String,
            updatedByName: String,
            currentUid: String,
            currentDisplayName: String
        ): Boolean {
            if (updatedByUid.isNotBlank() && currentUid.isNotBlank()) {
                return updatedByUid == currentUid
            }
            val cleanActor = normalizeName(updatedByName)
            val cleanMe = normalizeName(currentDisplayName)
            return cleanActor.isNotEmpty() && cleanMe.isNotEmpty() && cleanActor == cleanMe
        }

        fun filterUnseenWorkUpdates(
            items: List<WorkAssignment>,
            lastSeenTs: Long,
            currentUid: String,
            currentDisplayName: String
        ): List<WorkAssignment> {
            return items
                .filter { work ->
                    work.updatedAt > lastSeenTs &&
                        !isOwnUpdate(work.updatedByUid, work.updatedByName, currentUid, currentDisplayName)
                }
                .sortedBy { it.updatedAt }
        }

        fun filterUnseenSiteUpdates(
            sites: List<Site>,
            lastSeenTs: Long,
            currentUid: String,
            currentDisplayName: String
        ): List<Site> {
            return sites
                .filter { site ->
                    site.updatedAt > lastSeenTs &&
                        !isOwnUpdate(site.updatedByUid, site.updatedBy, currentUid, currentDisplayName)
                }
                .sortedBy { it.updatedAt }
        }
    }
}
