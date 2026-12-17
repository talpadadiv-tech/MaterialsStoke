package com.amanvilla.materialsstoke.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import com.amanvilla.materialsstoke.MainActivity
import com.amanvilla.materialsstoke.R
import com.amanvilla.materialsstoke.data.PendingWorkWidgetStore
import com.amanvilla.materialsstoke.data.toWorkAssignment
import com.amanvilla.materialsstoke.model.MainTab
import com.amanvilla.materialsstoke.util.SiteUpdateNotificationHelper
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class PendingWorkWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)

        if (PendingWorkWidgetStore.loadPendingWork(context).isEmpty()) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    fetchPendingWorkFromFirestore(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val pendingResult = goAsync()
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    fetchPendingWorkFromFirestore(context)
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    private suspend fun fetchPendingWorkFromFirestore(context: Context) {
        try {
            val app = if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseApp.getInstance()
            } else {
                FirebaseApp.initializeApp(context)
            } ?: return

            if (FirebaseAuth.getInstance(app).currentUser == null) {
                notifyDataChanged(context)
                return
            }

            val snap = FirebaseFirestore.getInstance(app)
                .collection(COL_WORK_ASSIGNMENTS)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .get()
                .await()

            val mapped = snap.documents.map { it.toWorkAssignment() }
            PendingWorkWidgetStore.saveAndNotify(context, mapped)
        } catch (_: Exception) {
            notifyDataChanged(context)
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.amanvilla.materialsstoke.widget.ACTION_REFRESH"
        const val EXTRA_OPEN_ADD_WORK = "open_add_work"
        private const val COL_WORK_ASSIGNMENTS = "workAssignments"

        fun notifyDataChanged(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, PendingWorkWidgetProvider::class.java)
            val widgetIds = manager.getAppWidgetIds(component)
            if (widgetIds.isEmpty()) return

            updateWidgets(appContext, manager, widgetIds)
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val pendingItems = PendingWorkWidgetStore.loadPendingWork(context)
            val countText = pendingItems.size.toString()

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_pending_work)
                views.setTextViewText(R.id.widget_count, countText)

                val serviceIntent = Intent(context, PendingWorkWidgetService::class.java).apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                    data = Uri.parse(toUri(Intent.URI_INTENT_SCHEME))
                }
                views.setRemoteAdapter(R.id.widget_work_list, serviceIntent)
                views.setEmptyView(R.id.widget_work_list, R.id.widget_empty_view)

                // Tapping header or empty view opens the Work tab
                val openWorkPendingIntent = createOpenWorkPendingIntent(
                    context = context,
                    requestCode = 1001,
                    openAddWork = false
                )
                views.setOnClickPendingIntent(R.id.widget_header, openWorkPendingIntent)
                views.setOnClickPendingIntent(R.id.widget_empty_view, openWorkPendingIntent)

                // Tapping + opens the Work tab with Add Work dialog open
                val addWorkPendingIntent = createOpenWorkPendingIntent(
                    context = context,
                    requestCode = 1002,
                    openAddWork = true
                )
                views.setOnClickPendingIntent(R.id.widget_btn_add, addWorkPendingIntent)

                // Tapping Refresh fetches latest pending work from Firestore
                val refreshIntent = Intent(context, PendingWorkWidgetProvider::class.java).apply {
                    action = ACTION_REFRESH
                }
                val refreshPendingIntent = PendingIntent.getBroadcast(
                    context,
                    1003,
                    refreshIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPendingIntent)

                // Item click template (explicit Intent so FLAG_MUTABLE is valid on API 34+)
                val itemTemplateIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                val mutableFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    PendingIntent.FLAG_MUTABLE
                } else {
                    0
                }
                val itemTemplatePendingIntent = PendingIntent.getActivity(
                    context,
                    1004,
                    itemTemplateIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or mutableFlag
                )
                views.setPendingIntentTemplate(R.id.widget_work_list, itemTemplatePendingIntent)

                appWidgetManager.updateAppWidget(widgetId, views)
            }
            appWidgetManager.notifyAppWidgetViewDataChanged(appWidgetIds, R.id.widget_work_list)
        }

        private fun createOpenWorkPendingIntent(
            context: Context,
            requestCode: Int,
            openAddWork: Boolean
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(SiteUpdateNotificationHelper.EXTRA_OPEN_TAB, MainTab.WORK.name)
                if (openAddWork) {
                    putExtra(EXTRA_OPEN_ADD_WORK, true)
                }
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}
