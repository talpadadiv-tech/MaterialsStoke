package com.amanvilla.materialsstoke.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.floor

data class BillingPeriod(
    val id: String,
    val title: String,
    val subtitle: String,
    val startDate: String, // YYYY-MM-DD
    val endDate: String,   // YYYY-MM-DD
    val isLunar: Boolean = true
)

object LunarCycleHelper {

    // Reference New Moon: Jan 18, 2026 18:52 UTC = 1768762320000 ms
    private const val REF_NEW_MOON_MS = 1768762320000L
    private const val SYNODIC_MONTH_MS = 29.530588853 * 24.0 * 60.0 * 60.0 * 1000.0

    private val isoFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getDefault()
        }

    private val displayFormat: SimpleDateFormat
        get() = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).apply {
            timeZone = TimeZone.getDefault()
        }

    fun getNewMoonTimestamp(k: Long): Long {
        return (REF_NEW_MOON_MS + (k * SYNODIC_MONTH_MS)).toLong()
    }

    fun getCycleForDate(targetDate: Date = Date()): BillingPeriod {
        val targetMs = targetDate.time
        val kEstimate = floor((targetMs - REF_NEW_MOON_MS) / SYNODIC_MONTH_MS).toLong()
        val startMs = getNewMoonTimestamp(kEstimate)
        val endMs = getNewMoonTimestamp(kEstimate + 1)

        val startDateStr = isoFormat.format(Date(startMs))
        val endDateStr = isoFormat.format(Date(endMs))

        val startDisplay = displayFormat.format(Date(startMs))
        val endDisplay = displayFormat.format(Date(endMs))

        return BillingPeriod(
            id = "lunar_$kEstimate",
            title = "New Moon Cycle",
            subtitle = "$startDisplay – $endDisplay",
            startDate = startDateStr,
            endDate = endDateStr,
            isLunar = true
        )
    }

    fun getRecentLunarCycles(): List<BillingPeriod> {
        val now = System.currentTimeMillis()
        val currentK = floor((now - REF_NEW_MOON_MS) / SYNODIC_MONTH_MS).toLong()

        val cycles = mutableListOf<BillingPeriod>()
        for (offset in 2 downTo -5) {
            val k = currentK + offset
            val startMs = getNewMoonTimestamp(k)
            val endMs = getNewMoonTimestamp(k + 1)

            val startDate = Date(startMs)
            val endDate = Date(endMs)

            val startStr = isoFormat.format(startDate)
            val endStr = isoFormat.format(endDate)

            val startDisplay = displayFormat.format(startDate)
            val endDisplay = displayFormat.format(endDate)

            val title = when (offset) {
                0 -> "Current New Moon Cycle (Amavasya)"
                1 -> "Next New Moon Cycle"
                -1 -> "Previous New Moon Cycle"
                else -> "New Moon Cycle (${SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(startDate)})"
            }

            cycles.add(
                BillingPeriod(
                    id = "lunar_$k",
                    title = title,
                    subtitle = "$startDisplay → $endDisplay",
                    startDate = startStr,
                    endDate = endStr,
                    isLunar = true
                )
            )
        }
        return cycles
    }

    fun getCalendarMonthPeriod(calendar: Calendar = Calendar.getInstance()): BillingPeriod {
        val cal = calendar.clone() as Calendar
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val startStr = isoFormat.format(cal.time)
        val startDisplay = displayFormat.format(cal.time)

        cal.set(Calendar.DAY_OF_MONTH, cal.getActualMaximum(Calendar.DAY_OF_MONTH))
        val endStr = isoFormat.format(cal.time)
        val endDisplay = displayFormat.format(cal.time)

        val monthName = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(calendar.time)

        return BillingPeriod(
            id = "month_${SimpleDateFormat("yyyy_MM", Locale.US).format(calendar.time)}",
            title = "$monthName (Monthly)",
            subtitle = "$startDisplay – $endDisplay",
            startDate = startStr,
            endDate = endStr,
            isLunar = false
        )
    }

    fun getTodayIsoString(): String {
        return isoFormat.format(Date())
    }

    fun formatDateForDisplay(isoDate: String): String {
        return try {
            val date = isoFormat.parse(isoDate)
            if (date != null) displayFormat.format(date) else isoDate
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatShortDate(isoDate: String): String {
        return try {
            val date = isoFormat.parse(isoDate)
            val format = SimpleDateFormat("dd MMM", Locale.getDefault())
            if (date != null) format.format(date) else isoDate
        } catch (_: Exception) {
            isoDate
        }
    }
}
