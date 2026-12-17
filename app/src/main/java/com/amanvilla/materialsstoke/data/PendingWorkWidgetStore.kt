package com.amanvilla.materialsstoke.data

import android.content.Context
import com.amanvilla.materialsstoke.model.WorkAssignment
import com.amanvilla.materialsstoke.model.WorkStatus
import com.amanvilla.materialsstoke.widget.PendingWorkWidgetProvider
import org.json.JSONArray
import org.json.JSONObject

object PendingWorkWidgetStore {

    private const val PREFS_NAME = "materials_stoke_widget_prefs"
    private const val KEY_ITEMS = "pending_work_items"
    private val LOCK = Any()

    fun filterPendingForWidget(items: List<WorkAssignment>): List<WorkAssignment> {
        return items
            .filter { it.status == WorkStatus.PENDING || it.status == WorkStatus.IN_PROGRESS }
            .sortedByDescending { it.updatedAt }
    }

    fun formatWidgetItemLines(work: WorkAssignment): Pair<String, String> {
        val house = work.houseNumber.trim()
        val title = work.title.trim()
        val primary = when {
            house.isNotEmpty() && title.isNotEmpty() -> "$house — $title"
            title.isNotEmpty() -> title
            else -> house
        }
        val secondaryParts = buildList {
            val agency = work.agencyName.trim()
            if (agency.isNotEmpty()) add(agency)
            if (work.status == WorkStatus.IN_PROGRESS) add("In Progress")
        }
        return primary to secondaryParts.joinToString(" • ")
    }

    fun savePendingWork(context: Context, items: List<WorkAssignment>) {
        val filtered = filterPendingForWidget(items)
        val arr = JSONArray()
        filtered.forEach { w ->
            arr.put(
                JSONObject().apply {
                    put("id", w.id)
                    put("houseNumber", w.houseNumber)
                    put("agencyName", w.agencyName)
                    put("title", w.title)
                    put("status", w.status.firestoreValue)
                    put("updatedAt", w.updatedAt)
                }
            )
        }
        synchronized(LOCK) {
            prefs(context).edit().putString(KEY_ITEMS, arr.toString()).commit()
        }
    }

    fun saveAndNotify(context: Context, items: List<WorkAssignment>) {
        savePendingWork(context, items)
        PendingWorkWidgetProvider.notifyDataChanged(context)
    }

    fun loadPendingWork(context: Context): List<WorkAssignment> {
        val raw = synchronized(LOCK) {
            prefs(context).getString(KEY_ITEMS, null)
        } ?: return emptyList()

        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        WorkAssignment(
                            id = o.optString("id"),
                            houseNumber = o.optString("houseNumber"),
                            agencyName = o.optString("agencyName"),
                            title = o.optString("title"),
                            status = WorkStatus.fromString(o.optString("status")),
                            updatedAt = o.optLong("updatedAt")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun clearAndNotify(context: Context) {
        synchronized(LOCK) {
            prefs(context).edit().remove(KEY_ITEMS).commit()
        }
        PendingWorkWidgetProvider.notifyDataChanged(context)
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
}
