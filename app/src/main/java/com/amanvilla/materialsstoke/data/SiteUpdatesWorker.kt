package com.amanvilla.materialsstoke.data

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.amanvilla.materialsstoke.util.SiteUpdateNotificationHelper
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

class SiteUpdatesWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        if (!SiteUpdateNotificationHelper.hasNotificationPermission(context)) {
            return Result.success()
        }

        return try {
            val app = if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseApp.getInstance()
            } else {
                FirebaseApp.initializeApp(context)
            } ?: return Result.success()

            val user = FirebaseAuth.getInstance(app).currentUser ?: return Result.success()
            val firestore = FirebaseFirestore.getInstance(app)
            val syncState = NotificationSyncState(context)
            val displayName = user.displayName.orEmpty().ifBlank {
                user.email.orEmpty().substringBefore("@")
            }

            val lastWorkTs = syncState.getLastWorkTimestamp(user.uid)
            val lastSiteTs = syncState.getLastSiteTimestamp(user.uid)

            if (lastWorkTs > 0L) {
                val workSnap = firestore.collection(COL_WORK_ASSIGNMENTS)
                    .whereGreaterThan("updatedAt", lastWorkTs)
                    .get()
                    .await()
                val fetchedWorks = workSnap.documents.map { it.toWorkAssignment() }
                val newWorks = syncState.consumeNewWorkUpdates(
                    uid = user.uid,
                    currentDisplayName = displayName,
                    items = fetchedWorks
                )
                SiteUpdateNotificationHelper.notifyWorkUpdates(context, newWorks)
            }

            if (lastSiteTs > 0L) {
                val siteSnap = firestore.collection(COL_SITES)
                    .whereGreaterThan("updatedAt", lastSiteTs)
                    .get()
                    .await()
                val fetchedSites = siteSnap.documents.map { it.toSite() }
                val newSites = syncState.consumeNewSiteUpdates(
                    uid = user.uid,
                    currentDisplayName = displayName,
                    sites = fetchedSites
                )
                SiteUpdateNotificationHelper.notifySiteUpdates(context, newSites)
            }

            Result.success()
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                e.code == FirebaseFirestoreException.Code.UNAUTHENTICATED
            ) {
                Result.success()
            } else {
                Result.retry()
            }
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "materials_stoke_site_updates"
        private const val COL_SITES = "sites"
        private const val COL_WORK_ASSIGNMENTS = "workAssignments"

        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<SiteUpdatesWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }

        fun cancel(context: Context) {
            WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
