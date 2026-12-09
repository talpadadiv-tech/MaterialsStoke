package com.amanvilla.materialsstoke.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import com.amanvilla.materialsstoke.model.MaterialItem
import com.amanvilla.materialsstoke.model.StockStatus
import com.amanvilla.materialsstoke.model.WorkAssignment
import com.amanvilla.materialsstoke.model.WorkStatus

object WhatsAppShareHelper {

    fun formatMaterialReport(item: MaterialItem): String {
        val notesText = item.notes.trim().ifEmpty { "None" }
        val updatedBy = item.updatedByName.trim().ifEmpty { "Team" }
        val updatedWhen = formatTimestamp(item.updatedAt)
        return buildString {
            appendLine("*MATERIALS STOKE - STOCK UPDATE*")
            appendLine("Material: ${item.name} (${item.category})")
            appendLine("Site: ${item.siteName}")
            appendLine("Quantity: ${formatQuantity(item.safeQuantity)} ${item.unit}")
            appendLine("Status: ${item.status.label}")
            appendLine("Min Threshold: ${formatQuantity(item.minThreshold)} ${item.unit}")
            appendLine("Notes: $notesText")
            append("Last Updated: $updatedBy • $updatedWhen")
        }
    }

    fun formatSiteSummaryReport(
        siteLabel: String,
        materials: List<MaterialItem>
    ): String {
        val totalItems = materials.size
        val lowCount = materials.count { it.status == StockStatus.LOW_STOCK }
        val outCount = materials.count { it.status == StockStatus.OUT_OF_STOCK }
        val totalUnits = materials.sumOf { it.safeQuantity }

        return buildString {
            appendLine("*MATERIALS STOKE - SITE SUMMARY*")
            appendLine("Scope: $siteLabel")
            appendLine("Total Items: $totalItems | Total Units: ${formatQuantity(totalUnits)}")
            appendLine("Low Stock: $lowCount | Out of Stock: $outCount")
            appendLine("--------------------------------")
            if (materials.isEmpty()) {
                append("No materials recorded for this scope.")
            } else {
                val grouped = materials.groupBy { it.siteName.ifBlank { "Unassigned Site" } }
                grouped.entries.forEachIndexed { groupIdx, (siteName, siteItems) ->
                    appendLine("*$siteName*")
                    siteItems.sortedBy { it.name.lowercase() }.forEach { item ->
                        val tag = when (item.status) {
                            StockStatus.IN_STOCK -> "[OK]"
                            StockStatus.LOW_STOCK -> "[LOW]"
                            StockStatus.OUT_OF_STOCK -> "[OUT]"
                        }
                        appendLine(
                            "• ${item.name}: ${formatQuantity(item.safeQuantity)} ${item.unit} $tag (Min: ${formatQuantity(item.minThreshold)})"
                        )
                    }
                    if (groupIdx < grouped.size - 1) {
                        appendLine()
                    }
                }
            }
        }.trimEnd()
    }

    fun formatWorkAssignmentReport(assignment: WorkAssignment): String {
        val siteText = assignment.siteName.trim().ifEmpty { "General" }
        val assigneeText = assignment.assignedToName.trim().ifEmpty { "Unassigned" }
        val targetText = formatTargetDate(assignment.targetDateMillis)
        val notesText = assignment.notes.trim().ifEmpty { "None" }
        val updatedBy = assignment.updatedByName.trim().ifEmpty { "Team" }
        val updatedWhen = formatTimestamp(assignment.updatedAt)

        return buildString {
            appendLine("*MATERIALS STOKE - WORK ASSIGNMENT*")
            appendLine("House: ${assignment.houseNumber}")
            appendLine("Agency: ${assignment.agencyName}")
            appendLine("Work: ${assignment.title}")
            appendLine("Site: $siteText")
            appendLine("Assigned To: $assigneeText")
            appendLine("Target Date: $targetText")
            appendLine("Status: ${assignment.status.label}")
            appendLine("Notes: $notesText")
            append("Last Updated: $updatedBy • $updatedWhen")
        }
    }

    fun formatWorkSummaryReport(
        scopeLabel: String,
        assignments: List<WorkAssignment>
    ): String {
        val total = assignments.size
        val pendingCount = assignments.count { it.status == WorkStatus.PENDING }
        val inProgressCount = assignments.count { it.status == WorkStatus.IN_PROGRESS }
        val doneCount = assignments.count { it.status == WorkStatus.DONE }

        return buildString {
            appendLine("*MATERIALS STOKE - WORK SUMMARY*")
            appendLine("Scope: $scopeLabel")
            appendLine("Total: $total | Pending: $pendingCount | In Progress: $inProgressCount | Done: $doneCount")
            appendLine("--------------------------------")
            if (assignments.isEmpty()) {
                append("No work assignments match this scope.")
            } else {
                val grouped = assignments.groupBy { it.houseNumber.ifBlank { "General" } }
                grouped.entries.forEachIndexed { idx, (house, houseWork) ->
                    appendLine("*$house*")
                    houseWork.forEach { work ->
                        val tag = when (work.status) {
                            WorkStatus.PENDING -> "[PENDING]"
                            WorkStatus.IN_PROGRESS -> "[IN PROGRESS]"
                            WorkStatus.DONE -> "[DONE]"
                        }
                        val assigneePart = work.assignedToName.takeIf { it.isNotBlank() }?.let { " | $it" }.orEmpty()
                        val datePart = work.targetDateMillis?.let { " | Due ${formatTargetDate(it)}" }.orEmpty()
                        appendLine("• ${work.title} (${work.agencyName}) $tag$assigneePart$datePart")
                    }
                    if (idx < grouped.size - 1) {
                        appendLine()
                    }
                }
            }
        }.trimEnd()
    }

    fun shareToWhatsApp(
        context: Context,
        message: String,
        chooserTitle: String = "Share Stock Report"
    ) {
        val whatsAppIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
            setPackage("com.whatsapp")
        }
        try {
            context.startActivity(whatsAppIntent)
        } catch (_: ActivityNotFoundException) {
            val genericIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, message)
            }
            val chooser = Intent.createChooser(genericIntent, chooserTitle)
            context.startActivity(chooser)
        }
    }
}
