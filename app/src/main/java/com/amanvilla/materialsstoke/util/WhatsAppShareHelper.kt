package com.amanvilla.materialsstoke.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import com.amanvilla.materialsstoke.model.MaterialItem
import com.amanvilla.materialsstoke.model.StockStatus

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
