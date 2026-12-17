package com.amanvilla.materialsstoke.widget

import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import com.amanvilla.materialsstoke.R
import com.amanvilla.materialsstoke.data.PendingWorkWidgetStore
import com.amanvilla.materialsstoke.model.MainTab
import com.amanvilla.materialsstoke.model.WorkAssignment
import com.amanvilla.materialsstoke.util.SiteUpdateNotificationHelper

class PendingWorkWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        return PendingWorkRemoteViewsFactory(applicationContext)
    }
}

private class PendingWorkRemoteViewsFactory(
    private val context: Context
) : RemoteViewsService.RemoteViewsFactory {

    private var items: List<WorkAssignment> = emptyList()

    override fun onCreate() {
        items = PendingWorkWidgetStore.loadPendingWork(context)
    }

    override fun onDataSetChanged() {
        items = PendingWorkWidgetStore.loadPendingWork(context)
    }

    override fun onDestroy() {
        items = emptyList()
    }

    override fun getCount(): Int = items.size

    override fun getViewAt(position: Int): RemoteViews? {
        if (position !in items.indices) return null
        val item = items[position]
        val (primary, secondary) = PendingWorkWidgetStore.formatWidgetItemLines(item)

        val views = RemoteViews(context.packageName, R.layout.widget_pending_work_item)
        views.setTextViewText(R.id.widget_item_title, primary)
        if (secondary.isNotBlank()) {
            views.setViewVisibility(R.id.widget_item_subtitle, View.VISIBLE)
            views.setTextViewText(R.id.widget_item_subtitle, secondary)
        } else {
            views.setViewVisibility(R.id.widget_item_subtitle, View.GONE)
        }

        val fillInIntent = Intent().apply {
            putExtra(SiteUpdateNotificationHelper.EXTRA_OPEN_TAB, MainTab.WORK.name)
        }
        views.setOnClickFillInIntent(R.id.widget_item_root, fillInIntent)
        return views
    }

    override fun getLoadingView(): RemoteViews? = null

    override fun getViewTypeCount(): Int = 1

    override fun getItemId(position: Int): Long {
        return items.getOrNull(position)?.id?.hashCode()?.toLong() ?: position.toLong()
    }

    override fun hasStableIds(): Boolean = true
}
