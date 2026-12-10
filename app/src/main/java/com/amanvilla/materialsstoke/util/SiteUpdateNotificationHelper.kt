package com.amanvilla.materialsstoke.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.amanvilla.materialsstoke.MainActivity
import com.amanvilla.materialsstoke.R
import com.amanvilla.materialsstoke.model.MainTab
import com.amanvilla.materialsstoke.model.Site
import com.amanvilla.materialsstoke.model.WorkAssignment
import kotlin.math.abs

object SiteUpdateNotificationHelper {

    const val CHANNEL_ID = "site_updates"
    const val EXTRA_OPEN_TAB = "open_tab"
    private const val MAX_INDIVIDUAL_NOTIFICATIONS = 3

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Work & Site Updates",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Alerts when team members assign or update work and sites"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun notifyWorkUpdates(context: Context, updates: List<WorkAssignment>) {
        if (updates.isEmpty() || !hasNotificationPermission(context)) return
        ensureChannel(context)

        if (updates.size > MAX_INDIVIDUAL_NOTIFICATIONS) {
            val latest = updates.last()
            val actor = latest.updatedByName.ifBlank { "Team" }
            postNotification(
                context = context,
                notificationId = SUMMARY_WORK_ID,
                title = "${updates.size} Work Updates",
                body = "Latest: ${latest.houseNumber} (${latest.agencyName}) • ${latest.status.label} by $actor",
                targetTab = MainTab.WORK
            )
            return
        }

        updates.forEach { work ->
            val actor = work.updatedByName.ifBlank { "Team" }
            val isNew = work.createdAt > 0L && abs(work.updatedAt - work.createdAt) < 2_000L
            val prefix = if (isNew) "New Work" else "Work Update"
            val title = "$prefix • ${work.houseNumber}"
            val body = "${work.agencyName}: ${work.title} [${work.status.label}] — by $actor"
            postNotification(
                context = context,
                notificationId = ("work:" + work.id).hashCode(),
                title = title,
                body = body,
                targetTab = MainTab.WORK
            )
        }
    }

    fun notifySiteUpdates(context: Context, updates: List<Site>) {
        if (updates.isEmpty() || !hasNotificationPermission(context)) return
        ensureChannel(context)

        if (updates.size > MAX_INDIVIDUAL_NOTIFICATIONS) {
            val latest = updates.last()
            val actor = latest.updatedBy.ifBlank { "Team" }
            postNotification(
                context = context,
                notificationId = SUMMARY_SITE_ID,
                title = "${updates.size} Site Updates",
                body = "Latest: ${latest.name} updated by $actor",
                targetTab = MainTab.STOCK
            )
            return
        }

        updates.forEach { site ->
            val actor = site.updatedBy.ifBlank { "Team" }
            val isNew = site.createdAt > 0L && abs(site.updatedAt - site.createdAt) < 2_000L
            val prefix = if (isNew) "New Site" else "Site Update"
            val title = "$prefix • ${site.name}"
            val locationPart = site.location.trim().ifEmpty { "Site details updated" }
            val body = "$locationPart — by $actor"
            postNotification(
                context = context,
                notificationId = ("site:" + site.id).hashCode(),
                title = title,
                body = body,
                targetTab = MainTab.STOCK
            )
        }
    }

    private fun postNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        targetTab: MainTab
    ) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_TAB, targetTab.name)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            targetTab.ordinal + 100,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Permission revoked between check and notify
        }
    }

    private const val SUMMARY_WORK_ID = 9001
    private const val SUMMARY_SITE_ID = 9002
}
