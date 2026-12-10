package com.amanvilla.materialsstoke.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.amanvilla.materialsstoke.model.AgencyPeriodSummary
import com.amanvilla.materialsstoke.model.CANONICAL_AGENCY_ORDER
import com.amanvilla.materialsstoke.model.DailyLaborEntry
import com.amanvilla.materialsstoke.model.LaborAgency
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DailyReportData(
    val siteName: String,
    val date: String,
    val entries: List<DailyLaborEntry>
)

data class CycleReportData(
    val siteName: String,
    val cycleTitle: String,
    val dateRange: String,
    val summaries: List<AgencyPeriodSummary>,
    val totalDays: Int
)

object JpgReportExporter {

    fun buildCompleteDailyEntries(
        agencies: List<LaborAgency>,
        existingEntries: List<DailyLaborEntry>,
        date: String
    ): List<DailyLaborEntry> {
        val entryMap = existingEntries.associateBy { it.agencyId }
        return agencies.map { agency ->
            entryMap[agency.id] ?: DailyLaborEntry(
                id = "",
                date = date,
                agencyId = agency.id,
                agencyName = agency.name,
                agencyType = agency.agencyType,
                locationOrTask = agency.trade
            )
        }
    }

    fun buildCompleteCycleSummaries(
        agencies: List<LaborAgency>,
        existingSummaries: List<AgencyPeriodSummary>
    ): List<AgencyPeriodSummary> {
        val summaryMap = existingSummaries.associateBy { it.agencyId }
        return agencies.map { agency ->
            summaryMap[agency.id] ?: AgencyPeriodSummary(
                agencyId = agency.id,
                agencyName = agency.name,
                agencyType = agency.agencyType,
                totalKarigar = 0,
                totalMajur = 0,
                totalWorkers = 0,
                daysPresent = 0
            )
        }
    }

    fun generateDailyReportBitmap(data: DailyReportData): Bitmap {
        val width = 1240
        val headerHeight = 180
        val kpiHeight = 150
        val tableHeaderHeight = 65
        val rowHeight = 84
        val totalRowHeight = 72
        val footerHeight = 60

        val activeEntries = data.entries.filter { it.totalWorkers > 0 }
        val rowCount = activeEntries.size.coerceAtLeast(1)
        val calculatedHeight = headerHeight + kpiHeight + tableHeaderHeight + (rowCount * rowHeight) + totalRowHeight + footerHeight + 40
        val height = maxOf(900, calculatedHeight)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.drawColor(Color.rgb(248, 250, 252))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = Color.rgb(15, 23, 42)
        canvas.drawRect(0f, 0f, width.toFloat(), headerHeight.toFloat(), paint)

        paint.color = Color.rgb(245, 158, 11)
        canvas.drawRect(0f, headerHeight.toFloat(), width.toFloat(), headerHeight.toFloat() + 12f, paint)

        paint.color = Color.WHITE
        paint.textSize = 44f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("DAILY SITE LABOR REPORT", 50f, 75f, paint)

        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.rgb(226, 232, 240)
        canvas.drawText("Project / Site: ${data.siteName.ifBlank { "Amanvilla" }}", 50f, 122f, paint)

        val formattedDate = LunarCycleHelper.formatDateForDisplay(data.date)
        paint.textSize = 26f
        paint.color = Color.rgb(203, 213, 225)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Date: $formattedDate", 50f, 160f, paint)

        val totalKarigar = activeEntries.sumOf { it.totalKarigar }
        val totalMajur = activeEntries.sumOf { it.totalMajur }
        val grandTotal = totalKarigar + totalMajur
        val activeAgenciesCount = activeEntries.size

        val cardTop = 220f
        val cardH = 125f
        val cardW = 260f
        val spacing = 28f

        drawKpiCard(canvas, 50f, cardTop, cardW, cardH, "કુલ વર્કર્સ (TOTAL)", "$grandTotal", Color.rgb(30, 58, 138), Color.rgb(239, 246, 255))
        drawKpiCard(canvas, 50f + cardW + spacing, cardTop, cardW, cardH, "કારીગર (SKILLED)", "$totalKarigar", Color.rgb(217, 119, 6), Color.rgb(254, 243, 199))
        drawKpiCard(canvas, 50f + (cardW + spacing) * 2, cardTop, cardW, cardH, "મજૂર (LABOUR)", "$totalMajur", Color.rgb(2, 132, 199), Color.rgb(224, 242, 254))
        drawKpiCard(canvas, 50f + (cardW + spacing) * 3, cardTop, cardW, cardH, "હાજર એજન્સીઓ", "$activeAgenciesCount", Color.rgb(71, 85, 105), Color.rgb(241, 245, 249))

        val tableTop = 380f
        val colWidths = floatArrayOf(50f, 350f, 320f, 140f, 140f, 140f)
        val colStarts = FloatArray(colWidths.size)
        colStarts[0] = 50f
        for (i in 1 until colWidths.size) {
            colStarts[i] = colStarts[i - 1] + colWidths[i - 1]
        }

        paint.color = Color.rgb(30, 41, 59)
        canvas.drawRoundRect(RectF(50f, tableTop, width - 50f, tableTop + tableHeaderHeight), 10f, 10f, paint)

        paint.color = Color.WHITE
        paint.textSize = 24f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        canvas.drawText("#", colStarts[0] + 12f, tableTop + 42f, paint)
        canvas.drawText("AGENCY", colStarts[1] + 10f, tableTop + 42f, paint)
        canvas.drawText("DETAILS (વિગત)", colStarts[2] + 10f, tableTop + 42f, paint)
        canvas.drawText("કારીગર", colStarts[3] + 25f, tableTop + 42f, paint)
        canvas.drawText("મજૂર", colStarts[4] + 30f, tableTop + 42f, paint)
        canvas.drawText("TOTAL", colStarts[5] + 25f, tableTop + 42f, paint)

        var currentY = tableTop + tableHeaderHeight

        if (activeEntries.isEmpty()) {
            paint.color = Color.WHITE
            canvas.drawRect(50f, currentY, width - 50f, currentY + rowHeight, paint)
            paint.color = Color.rgb(100, 116, 139)
            paint.textSize = 25f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("આ તારીખ માટે કોઈ હાજરી નોંધાયેલી નથી (No Attendance Recorded)", colStarts[1] + 10f, currentY + 52f, paint)
            currentY += rowHeight
        } else {
            activeEntries.forEachIndexed { index, entry ->
                val rowBg = if (index % 2 == 0) Color.WHITE else Color.rgb(241, 245, 249)
                paint.color = rowBg
                canvas.drawRect(50f, currentY, width - 50f, currentY + rowHeight, paint)

                paint.color = Color.rgb(226, 232, 240)
                paint.strokeWidth = 1.2f
                canvas.drawLine(50f, currentY + rowHeight, width - 50f, currentY + rowHeight, paint)

                paint.color = Color.rgb(71, 85, 105)
                paint.textSize = 24f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                canvas.drawText("${index + 1}", colStarts[0] + 12f, currentY + 52f, paint)

                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textSize = 27f
                paint.color = Color.rgb(15, 23, 42)
                val agencyDisplay = if (entry.agencyName.length > 22) entry.agencyName.take(20) + ".." else entry.agencyName
                canvas.drawText(agencyDisplay, colStarts[1] + 10f, currentY + 52f, paint)

                val detailsParts = mutableListOf<String>()
                if (entry.saliyaKarigarCount > 0 || entry.saliyaMajurCount > 0) {
                    val p = mutableListOf<String>()
                    if (entry.saliyaKarigarCount > 0) p.add("કા:${entry.saliyaKarigarCount}")
                    if (entry.saliyaMajurCount > 0) p.add("મ:${entry.saliyaMajurCount}")
                    detailsParts.add("સળિયા(${p.joinToString("+")})")
                }
                if (entry.sentingKarigarCount > 0 || entry.sentingMajurCount > 0) {
                    val p = mutableListOf<String>()
                    if (entry.sentingKarigarCount > 0) p.add("કા:${entry.sentingKarigarCount}")
                    if (entry.sentingMajurCount > 0) p.add("મ:${entry.sentingMajurCount}")
                    detailsParts.add("સેન્ટીંગ(${p.joinToString("+")})")
                }
                if (entry.epoxyCount > 0) detailsParts.add("Epoxy:${entry.epoxyCount}")
                if (entry.waterproofingCount > 0) detailsParts.add("Waterpr:${entry.waterproofingCount}")

                val detailsText = when {
                    detailsParts.isNotEmpty() -> detailsParts.joinToString(" | ")
                    entry.locationOrTask.isNotBlank() -> entry.locationOrTask
                    entry.agencyType.isNotBlank() -> entry.agencyType
                    else -> "-"
                }
                paint.color = Color.rgb(71, 85, 105)
                paint.textSize = 22f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                val displayDetails = if (detailsText.length > 25) detailsText.take(23) + ".." else detailsText
                canvas.drawText(displayDetails, colStarts[2] + 10f, currentY + 52f, paint)

                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textSize = 28f
                if (entry.totalKarigar > 0) {
                    paint.color = Color.rgb(217, 119, 6)
                    canvas.drawText("${entry.totalKarigar}", colStarts[3] + 45f, currentY + 52f, paint)
                }

                if (entry.totalMajur > 0) {
                    paint.color = Color.rgb(2, 132, 199)
                    canvas.drawText("${entry.totalMajur}", colStarts[4] + 45f, currentY + 52f, paint)
                }

                paint.textSize = 29f
                paint.color = Color.rgb(30, 58, 138)
                canvas.drawText("${entry.totalWorkers}", colStarts[5] + 45f, currentY + 52f, paint)

                currentY += rowHeight
            }
        }

        paint.color = Color.rgb(226, 232, 240)
        canvas.drawRect(50f, currentY, width - 50f, currentY + totalRowHeight, paint)

        paint.color = Color.rgb(15, 23, 42)
        paint.textSize = 26f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("SITE GRAND TOTAL (કુલ)", colStarts[1] + 10f, currentY + 48f, paint)

        paint.color = Color.rgb(217, 119, 6)
        paint.textSize = 30f
        canvas.drawText("$totalKarigar", colStarts[3] + 40f, currentY + 48f, paint)

        paint.color = Color.rgb(2, 132, 199)
        canvas.drawText("$totalMajur", colStarts[4] + 40f, currentY + 48f, paint)

        paint.color = Color.rgb(180, 83, 9)
        canvas.drawText("$grandTotal", colStarts[5] + 40f, currentY + 48f, paint)

        currentY += totalRowHeight

        val timeStamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        paint.color = Color.rgb(148, 163, 184)
        paint.textSize = 21f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Site Labor Report • Generated on $timeStamp", 50f, currentY + 36f, paint)

        return bitmap
    }

    fun generateCycleReportBitmap(data: CycleReportData): Bitmap {
        val width = 1240
        val headerHeight = 180
        val kpiHeight = 150
        val tableHeaderHeight = 65
        val rowHeight = 84
        val totalRowHeight = 72
        val footerHeight = 60

        val activeSummaries = data.summaries.filter { it.totalWorkers > 0 }
        val rowCount = activeSummaries.size.coerceAtLeast(1)
        val calculatedHeight = headerHeight + kpiHeight + tableHeaderHeight + (rowCount * rowHeight) + totalRowHeight + footerHeight + 40
        val height = maxOf(900, calculatedHeight)

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        canvas.drawColor(Color.rgb(248, 250, 252))

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = Color.rgb(15, 23, 42)
        canvas.drawRect(0f, 0f, width.toFloat(), headerHeight.toFloat(), paint)

        paint.color = Color.rgb(245, 158, 11)
        canvas.drawRect(0f, headerHeight.toFloat(), width.toFloat(), headerHeight.toFloat() + 12f, paint)

        paint.color = Color.WHITE
        paint.textSize = 42f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("LABOR CYCLE REPORT: ${data.cycleTitle.uppercase()}", 50f, 75f, paint)

        paint.textSize = 28f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.color = Color.rgb(226, 232, 240)
        canvas.drawText("Project / Site: ${data.siteName.ifBlank { "Amanvilla" }}", 50f, 122f, paint)

        paint.textSize = 26f
        paint.color = Color.rgb(203, 213, 225)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Period: ${data.dateRange}", 50f, 160f, paint)

        val totalKarigarDays = activeSummaries.sumOf { it.totalKarigar }
        val totalMajurDays = activeSummaries.sumOf { it.totalMajur }
        val grandTotalManDays = totalKarigarDays + totalMajurDays
        val activeAgenciesCount = activeSummaries.size

        val cardTop = 220f
        val cardH = 125f
        val cardW = 260f
        val spacing = 28f

        drawKpiCard(canvas, 50f, cardTop, cardW, cardH, "કુલ MAN-DAYS", "$grandTotalManDays", Color.rgb(30, 58, 138), Color.rgb(239, 246, 255))
        drawKpiCard(canvas, 50f + cardW + spacing, cardTop, cardW, cardH, "કારીગર DAYS", "$totalKarigarDays", Color.rgb(217, 119, 6), Color.rgb(254, 243, 199))
        drawKpiCard(canvas, 50f + (cardW + spacing) * 2, cardTop, cardW, cardH, "મજૂર DAYS", "$totalMajurDays", Color.rgb(2, 132, 199), Color.rgb(224, 242, 254))
        drawKpiCard(canvas, 50f + (cardW + spacing) * 3, cardTop, cardW, cardH, "હાજર એજન્સીઓ", "$activeAgenciesCount", Color.rgb(71, 85, 105), Color.rgb(241, 245, 249))

        val tableTop = 380f
        val colWidths = floatArrayOf(50f, 350f, 320f, 140f, 140f, 140f)
        val colStarts = FloatArray(colWidths.size)
        colStarts[0] = 50f
        for (i in 1 until colWidths.size) {
            colStarts[i] = colStarts[i - 1] + colWidths[i - 1]
        }

        paint.color = Color.rgb(30, 41, 59)
        canvas.drawRoundRect(RectF(50f, tableTop, width - 50f, tableTop + tableHeaderHeight), 10f, 10f, paint)

        paint.color = Color.WHITE
        paint.textSize = 24f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        canvas.drawText("#", colStarts[0] + 12f, tableTop + 42f, paint)
        canvas.drawText("AGENCY", colStarts[1] + 10f, tableTop + 42f, paint)
        canvas.drawText("DETAILS (વિગત)", colStarts[2] + 10f, tableTop + 42f, paint)
        canvas.drawText("કારીગર", colStarts[3] + 25f, tableTop + 42f, paint)
        canvas.drawText("મજૂર", colStarts[4] + 30f, tableTop + 42f, paint)
        canvas.drawText("TOTAL", colStarts[5] + 25f, tableTop + 42f, paint)

        var currentY = tableTop + tableHeaderHeight

        if (activeSummaries.isEmpty()) {
            paint.color = Color.WHITE
            canvas.drawRect(50f, currentY, width - 50f, currentY + rowHeight, paint)
            paint.color = Color.rgb(100, 116, 139)
            paint.textSize = 25f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("આ સમયગાળા માટે કોઈ હાજરી નોંધાયેલી નથી (No Attendance Recorded)", colStarts[1] + 10f, currentY + 52f, paint)
            currentY += rowHeight
        } else {
            activeSummaries.forEachIndexed { index, item ->
                val rowBg = if (index % 2 == 0) Color.WHITE else Color.rgb(241, 245, 249)
                paint.color = rowBg
                canvas.drawRect(50f, currentY, width - 50f, currentY + rowHeight, paint)

                paint.color = Color.rgb(226, 232, 240)
                paint.strokeWidth = 1.2f
                canvas.drawLine(50f, currentY + rowHeight, width - 50f, currentY + rowHeight, paint)

                paint.color = Color.rgb(71, 85, 105)
                paint.textSize = 24f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                canvas.drawText("${index + 1}", colStarts[0] + 12f, currentY + 52f, paint)

                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textSize = 27f
                paint.color = Color.rgb(15, 23, 42)
                val agencyDisplay = if (item.agencyName.length > 22) item.agencyName.take(20) + ".." else item.agencyName
                canvas.drawText(agencyDisplay, colStarts[1] + 10f, currentY + 52f, paint)

                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                paint.textSize = 21f
                paint.color = Color.rgb(71, 85, 105)
                val detailsParts = mutableListOf<String>()
                if (item.hasSubgangs) {
                    if (item.saliyaKarigar > 0 || item.saliyaMajur > 0) {
                        val p = mutableListOf<String>()
                        if (item.saliyaKarigar > 0) p.add("કા:${item.saliyaKarigar}")
                        if (item.saliyaMajur > 0) p.add("મ:${item.saliyaMajur}")
                        detailsParts.add("સળિયા(${p.joinToString("+")})")
                    }
                    if (item.sentingKarigar > 0 || item.sentingMajur > 0) {
                        val p = mutableListOf<String>()
                        if (item.sentingKarigar > 0) p.add("કા:${item.sentingKarigar}")
                        if (item.sentingMajur > 0) p.add("મ:${item.sentingMajur}")
                        detailsParts.add("સેન્ટીંગ(${p.joinToString("+")})")
                    }
                    if (item.generalKarigar > 0 || item.generalMajur > 0) {
                        val p = mutableListOf<String>()
                        if (item.generalKarigar > 0) p.add("કા:${item.generalKarigar}")
                        if (item.generalMajur > 0) p.add("મ:${item.generalMajur}")
                        detailsParts.add("સામાન્ય(${p.joinToString("+")})")
                    }
                } else if (item.isSpecialEpoxy) {
                    if (item.epoxyCount > 0) detailsParts.add("Epoxy:${item.epoxyCount}")
                    if (item.waterproofingCount > 0) detailsParts.add("Waterpr:${item.waterproofingCount}")
                }
                val detailsText = if (detailsParts.isNotEmpty()) {
                    detailsParts.joinToString(" | ")
                } else {
                    "${item.daysPresent} days (${item.agencyType})"
                }
                canvas.drawText(detailsText, colStarts[2] + 10f, currentY + 52f, paint)

                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.textSize = 28f
                if (item.totalKarigar > 0) {
                    paint.color = Color.rgb(217, 119, 6)
                    canvas.drawText("${item.totalKarigar}", colStarts[3] + 45f, currentY + 52f, paint)
                }

                if (item.totalMajur > 0) {
                    paint.color = Color.rgb(2, 132, 199)
                    canvas.drawText("${item.totalMajur}", colStarts[4] + 45f, currentY + 52f, paint)
                }

                paint.textSize = 29f
                paint.color = Color.rgb(30, 58, 138)
                canvas.drawText("${item.totalWorkers}", colStarts[5] + 45f, currentY + 52f, paint)

                currentY += rowHeight
            }
        }

        paint.color = Color.rgb(226, 232, 240)
        canvas.drawRect(50f, currentY, width - 50f, currentY + totalRowHeight, paint)

        paint.color = Color.rgb(15, 23, 42)
        paint.textSize = 26f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("PERIOD GRAND TOTAL (કુલ)", colStarts[1] + 10f, currentY + 48f, paint)

        paint.color = Color.rgb(217, 119, 6)
        paint.textSize = 30f
        canvas.drawText("$totalKarigarDays", colStarts[3] + 40f, currentY + 48f, paint)

        paint.color = Color.rgb(2, 132, 199)
        canvas.drawText("$totalMajurDays", colStarts[4] + 40f, currentY + 48f, paint)

        paint.color = Color.rgb(180, 83, 9)
        canvas.drawText("$grandTotalManDays", colStarts[5] + 40f, currentY + 48f, paint)

        currentY += totalRowHeight

        val timeStamp = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        paint.color = Color.rgb(148, 163, 184)
        paint.textSize = 21f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Site Labor Report • Generated on $timeStamp", 50f, currentY + 36f, paint)

        return bitmap
    }

    private fun drawKpiCard(
        canvas: Canvas,
        x: Float,
        y: Float,
        w: Float,
        h: Float,
        title: String,
        value: String,
        textColor: Int,
        bgColor: Int
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = bgColor
        canvas.drawRoundRect(RectF(x, y, x + w, y + h), 16f, 16f, paint)

        paint.color = textColor
        paint.textSize = 44f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(value, x + 20f, y + 58f, paint)

        paint.textSize = 20f
        paint.color = Color.rgb(71, 85, 105)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(title, x + 20f, y + 98f, paint)
    }

    fun generateDailyReportWhatsAppText(data: DailyReportData): String {
        val formattedDate = LunarCycleHelper.formatDateForDisplay(data.date)
        val activeEntries = data.entries.filter { it.totalWorkers > 0 }
        val totalKarigar = activeEntries.sumOf { it.totalKarigar }
        val totalMajur = activeEntries.sumOf { it.totalMajur }
        val grandTotal = totalKarigar + totalMajur

        val sb = StringBuilder()
        sb.append("🏗️ *DAILY SITE LABOR REPORT*\n")
        sb.append("📍 *Project:* ${data.siteName.ifBlank { "Amanvilla" }}\n")
        sb.append("📅 *Date:* $formattedDate\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("📊 *SUMMARY:*\n")
        sb.append("• *Total Workers (કુલ):* $grandTotal\n")
        if (totalKarigar > 0) sb.append("• *કારીગર (Skilled):* $totalKarigar\n")
        if (totalMajur > 0) sb.append("• *મજૂર (Labour):* $totalMajur\n")
        sb.append("• *Agencies Present:* ${activeEntries.size}\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")

        if (activeEntries.isEmpty()) {
            sb.append("ℹ️ *આ તારીખ માટે કોઈ હાજરી નોંધાયેલી નથી*\n")
            sb.append("━━━━━━━━━━━━━━━━━━━━\n")
            return sb.toString()
        }

        sb.append("📋 *AGENCY-WISE ATTENDANCE:*\n\n")

        val rawGrouped = activeEntries.groupBy { it.agencyType.ifEmpty { "Others" } }
        val grouped = linkedMapOf<String, List<DailyLaborEntry>>()
        CANONICAL_AGENCY_ORDER.forEach { cat -> rawGrouped[cat]?.let { grouped[cat] = it } }
        rawGrouped.forEach { (cat, list) -> if (cat !in grouped) grouped[cat] = list }

        grouped.forEach { (type, entriesInGroup) ->
            sb.append("🔹 *${type.uppercase()}*\n")
            entriesInGroup.forEachIndexed { i, entry ->
                sb.append("${i + 1}. *${entry.agencyName}* — *Total: ${entry.totalWorkers}*\n")
                if (entry.saliyaKarigarCount > 0 || entry.saliyaMajurCount > 0 || entry.sentingKarigarCount > 0 || entry.sentingMajurCount > 0) {
                    val genK = entry.karigarCount
                    val genM = entry.majurCount
                    if (genK > 0 || genM > 0) {
                        val parts = mutableListOf<String>()
                        if (genK > 0) parts.add("કારીગર-$genK")
                        if (genM > 0) parts.add("મજૂર-$genM")
                        sb.append("   • સામાન્ય: ${parts.joinToString(", ")}\n")
                    }
                    val salK = entry.saliyaKarigarCount
                    val salM = entry.saliyaMajurCount
                    if (salK > 0 || salM > 0) {
                        val parts = mutableListOf<String>()
                        if (salK > 0) parts.add("કારીગર-$salK")
                        if (salM > 0) parts.add("મજૂર-$salM")
                        sb.append("   • સળિયા: ${parts.joinToString(", ")}\n")
                    }
                    val senK = entry.sentingKarigarCount
                    val senM = entry.sentingMajurCount
                    if (senK > 0 || senM > 0) {
                        val parts = mutableListOf<String>()
                        if (senK > 0) parts.add("કારીગર-$senK")
                        if (senM > 0) parts.add("મજૂર-$senM")
                        sb.append("   • સેન્ટીંગ: ${parts.joinToString(", ")}\n")
                    }
                } else if (entry.epoxyCount > 0 || entry.waterproofingCount > 0) {
                    val parts = mutableListOf<String>()
                    if (entry.epoxyCount > 0) parts.add("Epoxy-${entry.epoxyCount}")
                    if (entry.waterproofingCount > 0) parts.add("Waterproofing-${entry.waterproofingCount}")
                    sb.append("   • ${parts.joinToString(", ")}\n")
                } else {
                    val parts = mutableListOf<String>()
                    if (entry.karigarCount > 0) parts.add("કારીગર: ${entry.karigarCount}")
                    if (entry.majurCount > 0) parts.add("મજૂર: ${entry.majurCount}")
                    if (parts.isNotEmpty()) {
                        sb.append("   • ${parts.joinToString(", ")}\n")
                    }
                }
                if (entry.locationOrTask.isNotBlank()) {
                    sb.append("   • Location: ${entry.locationOrTask}\n")
                }
            }
            sb.append("\n")
        }

        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("✅ *SITE GRAND TOTAL:* $grandTotal Workers")
        val summaryParts = mutableListOf<String>()
        if (totalKarigar > 0) summaryParts.add("કારીગર: $totalKarigar")
        if (totalMajur > 0) summaryParts.add("મજૂર: $totalMajur")
        if (summaryParts.isNotEmpty()) {
            sb.append(" (${summaryParts.joinToString(", ")})")
        }
        sb.append("\n")
        return sb.toString()
    }

    fun generateCycleReportWhatsAppText(data: CycleReportData): String {
        val activeSummaries = data.summaries.filter { it.totalWorkers > 0 }
        val totalKarigar = activeSummaries.sumOf { it.totalKarigar }
        val totalMajur = activeSummaries.sumOf { it.totalMajur }
        val grandTotal = totalKarigar + totalMajur
        val totalSaliya = activeSummaries.sumOf { it.totalSaliya }
        val totalSenting = activeSummaries.sumOf { it.totalSenting }
        val totalGeneral = activeSummaries.sumOf { it.totalGeneral }

        val sb = StringBuilder()
        sb.append("🌙 *SITE LABOR CYCLE REPORT*\n")
        sb.append("📍 *Project:* ${data.siteName.ifBlank { "Amanvilla" }}\n")
        sb.append("🗓️ *Period:* ${data.dateRange} (${data.cycleTitle})\n")
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("📊 *PERIOD SUMMARY:*\n")
        sb.append("• *Total Man-Days (કુલ):* $grandTotal\n")
        if (totalKarigar > 0) sb.append("• *કારીગર Days:* $totalKarigar\n")
        if (totalMajur > 0) sb.append("• *મજૂર Days:* $totalMajur\n")
        sb.append("• *Active Agencies:* ${activeSummaries.size}\n")
        if (totalSaliya > 0 || totalSenting > 0) {
            sb.append("━━━━━━━━━━━━━━━━━━━━\n")
            sb.append("🏗️ *CONTRACTOR GANGS (કોન્ટ્રાક્ટર વિગત):*\n")
            if (totalGeneral > 0) sb.append("• *સામાન્ય (General):* $totalGeneral Man-Days\n")
            if (totalSaliya > 0) sb.append("• *સળિયા (Saliya):* $totalSaliya Man-Days\n")
            if (totalSenting > 0) sb.append("• *સેન્ટીંગ (Senting):* $totalSenting Man-Days\n")
        }
        sb.append("━━━━━━━━━━━━━━━━━━━━\n")

        if (activeSummaries.isEmpty()) {
            sb.append("ℹ️ *આ સમયગાળા માટે કોઈ હાજરી નોંધાયેલી નથી*\n")
            sb.append("━━━━━━━━━━━━━━━━━━━━\n")
            return sb.toString()
        }

        sb.append("📋 *AGENCY-WISE SUMMARY:*\n\n")

        val rawGrouped = activeSummaries.groupBy { it.agencyType.ifEmpty { "Others" } }
        val grouped = linkedMapOf<String, List<AgencyPeriodSummary>>()
        CANONICAL_AGENCY_ORDER.forEach { cat -> rawGrouped[cat]?.let { grouped[cat] = it } }
        rawGrouped.forEach { (cat, list) -> if (cat !in grouped) grouped[cat] = list }

        grouped.forEach { (type, summariesInGroup) ->
            sb.append("🔹 *${type.uppercase()}*\n")
            summariesInGroup.forEachIndexed { i, item ->
                sb.append("${i + 1}. *${item.agencyName}* — *Total: ${item.totalWorkers}* (${item.daysPresent} days)\n")
                if (item.hasSubgangs) {
                    if (item.generalKarigar > 0 || item.generalMajur > 0) {
                        val parts = mutableListOf<String>()
                        if (item.generalKarigar > 0) parts.add("કારીગર-${item.generalKarigar}")
                        if (item.generalMajur > 0) parts.add("મજૂર-${item.generalMajur}")
                        sb.append("   • સામાન્ય: ${parts.joinToString(", ")}\n")
                    }
                    if (item.saliyaKarigar > 0 || item.saliyaMajur > 0) {
                        val parts = mutableListOf<String>()
                        if (item.saliyaKarigar > 0) parts.add("કારીગર-${item.saliyaKarigar}")
                        if (item.saliyaMajur > 0) parts.add("મજૂર-${item.saliyaMajur}")
                        sb.append("   • સળિયા: ${parts.joinToString(", ")} (કુલ: ${item.totalSaliya})\n")
                    }
                    if (item.sentingKarigar > 0 || item.sentingMajur > 0) {
                        val parts = mutableListOf<String>()
                        if (item.sentingKarigar > 0) parts.add("કારીગર-${item.sentingKarigar}")
                        if (item.sentingMajur > 0) parts.add("મજૂર-${item.sentingMajur}")
                        sb.append("   • સેન્ટીંગ: ${parts.joinToString(", ")} (કુલ: ${item.totalSenting})\n")
                    }
                } else if (item.isSpecialEpoxy) {
                    val parts = mutableListOf<String>()
                    if (item.epoxyCount > 0) parts.add("Epoxy-${item.epoxyCount}")
                    if (item.waterproofingCount > 0) parts.add("Waterproofing-${item.waterproofingCount}")
                    sb.append("   • ${parts.joinToString(", ")}\n")
                } else {
                    val parts = mutableListOf<String>()
                    if (item.totalKarigar > 0) parts.add("કારીગર-${item.totalKarigar}")
                    if (item.totalMajur > 0) parts.add("મજૂર-${item.totalMajur}")
                    if (parts.isNotEmpty()) {
                        sb.append("   • ${parts.joinToString(", ")}\n")
                    }
                }
            }
            sb.append("\n")
        }

        sb.append("━━━━━━━━━━━━━━━━━━━━\n")
        sb.append("✅ *PERIOD GRAND TOTAL:* $grandTotal Man-Days")
        val sumParts = mutableListOf<String>()
        if (totalKarigar > 0) sumParts.add("કારીગર: $totalKarigar")
        if (totalMajur > 0) sumParts.add("મજૂર: $totalMajur")
        if (sumParts.isNotEmpty()) {
            sb.append(" (${sumParts.joinToString(", ")})")
        }
        sb.append("\n")
        return sb.toString()
    }

    fun shareTextToWhatsApp(context: Context, text: String, subject: String = "Site Labor Report") {
        WhatsAppShareHelper.shareToWhatsApp(context, text, subject)
    }

    fun copyToClipboard(context: Context, text: String, label: String = "Site Report") {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
    }

    fun saveBitmapToCache(context: Context, bitmap: Bitmap, fileName: String): Uri? {
        return try {
            val cachePath = File(context.cacheDir, "reports")
            if (!cachePath.exists()) cachePath.mkdirs()
            val file = File(cachePath, "$fileName.jpg")
            FileOutputStream(file).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, stream)
                stream.flush()
            }
            FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun saveBitmapToGallery(context: Context, bitmap: Bitmap, title: String): Boolean {
        return try {
            val fileName = "${title}_${System.currentTimeMillis()}.jpg"
            var outputStream: OutputStream? = null

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/SiteReports")
                }
                val imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                if (imageUri != null) {
                    outputStream = resolver.openOutputStream(imageUri)
                }
            } else {
                @Suppress("DEPRECATION")
                val imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES).toString() + "/SiteReports"
                val file = File(imagesDir)
                if (!file.exists()) file.mkdirs()
                val imageFile = File(file, fileName)
                outputStream = FileOutputStream(imageFile)
            }

            outputStream?.use {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, it)
            }
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun shareReport(context: Context, uri: Uri, subject: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, "$subject - Generated from Materials Stoke")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Site Labor Report via")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
