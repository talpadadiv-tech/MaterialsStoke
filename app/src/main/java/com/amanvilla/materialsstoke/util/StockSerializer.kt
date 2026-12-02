package com.amanvilla.materialsstoke.util

import com.amanvilla.materialsstoke.model.MaterialCatalog
import com.amanvilla.materialsstoke.model.MaterialItem
import com.amanvilla.materialsstoke.model.Site
import org.json.JSONArray
import org.json.JSONObject

data class ImportedSite(
    val name: String,
    val location: String = "",
    val notes: String = ""
)

data class ImportedMaterial(
    val name: String,
    val category: String,
    val siteName: String,
    val siteLocation: String = "",
    val quantity: Double,
    val unit: String,
    val minThreshold: Double,
    val notes: String = ""
)

data class ImportParseResult(
    val sites: List<ImportedSite> = emptyList(),
    val materials: List<ImportedMaterial> = emptyList(),
    val errors: List<String> = emptyList()
)

object StockSerializer {

    fun exportToCsv(sites: List<Site>, materials: List<MaterialItem>): String {
        val siteMap = sites.associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine(
            listOf(
                "Material Name",
                "Category",
                "Site Name",
                "Site Location",
                "Quantity",
                "Unit",
                "Min Threshold",
                "Status",
                "Notes",
                "Updated By",
                "Updated At"
            ).joinToString(",") { escapeCsv(it) }
        )

        materials.forEach { item ->
            val site = siteMap[item.siteId]
            val siteName = site?.name ?: item.siteName
            val siteLocation = site?.location ?: ""
            sb.appendLine(
                listOf(
                    item.name,
                    item.category,
                    siteName,
                    siteLocation,
                    formatQuantity(item.safeQuantity),
                    item.unit,
                    formatQuantity(item.minThreshold),
                    item.status.label,
                    item.notes,
                    item.updatedByName,
                    item.updatedAt.toString()
                ).joinToString(",") { escapeCsv(it) }
            )
        }
        return sb.toString()
    }

    fun exportToJson(sites: List<Site>, materials: List<MaterialItem>): String {
        val root = JSONObject()
        root.put("app", "Materials Stoke")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val sitesArray = JSONArray()
        sites.forEach { site ->
            sitesArray.put(
                JSONObject().apply {
                    put("id", site.id)
                    put("name", site.name)
                    put("location", site.location)
                    put("notes", site.notes)
                }
            )
        }
        root.put("sites", sitesArray)

        val materialsArray = JSONArray()
        materials.forEach { item ->
            materialsArray.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("category", item.category)
                    put("siteId", item.siteId)
                    put("siteName", item.siteName)
                    put("quantity", item.safeQuantity)
                    put("unit", item.unit)
                    put("minThreshold", item.minThreshold)
                    put("notes", item.notes)
                    put("updatedByName", item.updatedByName)
                    put("updatedAt", item.updatedAt)
                }
            )
        }
        root.put("materials", materialsArray)
        return root.toString(2)
    }

    fun parseImportAuto(content: String, fileName: String? = null): ImportParseResult {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            return ImportParseResult(errors = listOf("Selected file is empty."))
        }
        val looksLikeJson = fileName?.endsWith(".json", ignoreCase = true) == true ||
            trimmed.startsWith("{") || trimmed.startsWith("[")
        return if (looksLikeJson) {
            parseJson(trimmed)
        } else {
            parseCsv(trimmed)
        }
    }

    fun parseJson(content: String): ImportParseResult {
        val errors = mutableListOf<String>()
        val sites = mutableListOf<ImportedSite>()
        val materials = mutableListOf<ImportedMaterial>()

        return try {
            val trimmed = content.trim()
            if (trimmed.startsWith("[")) {
                val arr = JSONArray(trimmed)
                parseMaterialsJsonArray(arr, materials, errors)
            } else {
                val root = JSONObject(trimmed)
                val sitesArr = root.optJSONArray("sites")
                if (sitesArr != null) {
                    for (i in 0 until sitesArr.length()) {
                        val obj = sitesArr.optJSONObject(i) ?: continue
                        val name = obj.optString("name").trim()
                        if (name.isNotEmpty()) {
                            sites.add(
                                ImportedSite(
                                    name = name,
                                    location = obj.optString("location").trim(),
                                    notes = obj.optString("notes").trim()
                                )
                            )
                        }
                    }
                }
                val matsArr = root.optJSONArray("materials") ?: root.optJSONArray("items")
                if (matsArr != null) {
                    parseMaterialsJsonArray(matsArr, materials, errors)
                } else if (sitesArr == null) {
                    errors.add("JSON must contain a 'materials' array or be a JSON array.")
                }
            }
            ImportParseResult(sites = sites, materials = materials, errors = errors)
        } catch (e: Exception) {
            ImportParseResult(errors = listOf("Invalid JSON format: ${e.message}"))
        }
    }

    private fun parseMaterialsJsonArray(
        array: JSONArray,
        materials: MutableList<ImportedMaterial>,
        errors: MutableList<String>
    ) {
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i)
            if (obj == null) {
                errors.add("Row ${i + 1}: Invalid material object.")
                continue
            }
            val name = obj.optString("name", obj.optString("materialName")).trim()
            val siteName = obj.optString("siteName", obj.optString("site")).trim()
            if (name.isEmpty() || siteName.isEmpty()) {
                errors.add("Row ${i + 1}: Missing material name or site name.")
                continue
            }
            val quantity = obj.optDouble("quantity", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
            val minThreshold = obj.optDouble("minThreshold", 0.0).let { if (it.isNaN() || it < 0.0) 0.0 else it }
            val category = obj.optString("category").trim().ifEmpty { MaterialCatalog.categories.last() }
            val unit = obj.optString("unit").trim().ifEmpty { MaterialCatalog.units.first() }
            val notes = obj.optString("notes").trim()
            val siteLocation = obj.optString("siteLocation").trim()
            materials.add(
                ImportedMaterial(
                    name = name,
                    category = category,
                    siteName = siteName,
                    siteLocation = siteLocation,
                    quantity = quantity,
                    unit = unit,
                    minThreshold = minThreshold,
                    notes = notes
                )
            )
        }
    }

    fun parseCsv(content: String): ImportParseResult {
        val rows = parseCsvRows(content)
        if (rows.isEmpty()) {
            return ImportParseResult(errors = listOf("CSV file contains no rows."))
        }
        val headers = rows.first().map { it.trim().lowercase() }
        val nameIdx = findColumn(headers, "material name", "name", "material")
        val categoryIdx = findColumn(headers, "category")
        val siteIdx = findColumn(headers, "site name", "site")
        val locationIdx = findColumn(headers, "site location", "location")
        val qtyIdx = findColumn(headers, "quantity", "qty")
        val unitIdx = findColumn(headers, "unit")
        val minIdx = findColumn(headers, "min threshold", "minthreshold", "threshold", "min")
        val notesIdx = findColumn(headers, "notes", "note")

        if (nameIdx == -1 || siteIdx == -1) {
            return ImportParseResult(
                errors = listOf("CSV header must include 'Material Name' (or 'Name') and 'Site Name' (or 'Site').")
            )
        }

        val materials = mutableListOf<ImportedMaterial>()
        val siteMap = linkedMapOf<String, ImportedSite>()
        val errors = mutableListOf<String>()

        for (r in 1 until rows.size) {
            val row = rows[r]
            if (row.all { it.isBlank() }) continue
            val name = row.getOrNull(nameIdx)?.trim().orEmpty()
            val siteName = row.getOrNull(siteIdx)?.trim().orEmpty()
            if (name.isEmpty() || siteName.isEmpty()) {
                errors.add("Row ${r + 1}: Missing Material Name or Site Name.")
                continue
            }
            val siteLocation = row.getOrNull(locationIdx)?.trim().orEmpty()
            val qty = row.getOrNull(qtyIdx)?.trim()?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            val min = row.getOrNull(minIdx)?.trim()?.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
            val category = row.getOrNull(categoryIdx)?.trim().orEmpty()
                .ifEmpty { MaterialCatalog.categories.last() }
            val unit = row.getOrNull(unitIdx)?.trim().orEmpty()
                .ifEmpty { MaterialCatalog.units.first() }
            val notes = row.getOrNull(notesIdx)?.trim().orEmpty()

            siteMap.putIfAbsent(
                siteName.lowercase(),
                ImportedSite(name = siteName, location = siteLocation)
            )
            materials.add(
                ImportedMaterial(
                    name = name,
                    category = category,
                    siteName = siteName,
                    siteLocation = siteLocation,
                    quantity = qty,
                    unit = unit,
                    minThreshold = min,
                    notes = notes
                )
            )
        }

        return ImportParseResult(
            sites = siteMap.values.toList(),
            materials = materials,
            errors = errors
        )
    }

    private fun findColumn(headers: List<String>, vararg candidates: String): Int {
        for (candidate in candidates) {
            val idx = headers.indexOfFirst { it == candidate }
            if (idx >= 0) return idx
        }
        return -1
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n') || value.contains('\r')
        if (!needsQuotes) return value
        return "\"" + value.replace("\"", "\"\"") + "\""
    }

    private fun parseCsvRows(input: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val currentField = StringBuilder()
        var inQuotes = false
        var i = 0
        val clean = input.removePrefix("\uFEFF")

        while (i < clean.length) {
            val c = clean[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < clean.length && clean[i + 1] == '"') {
                        currentField.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    currentField.append(c)
                }
            } else {
                when (c) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                    }
                    '\r' -> {
                        if (i + 1 < clean.length && clean[i + 1] == '\n') i++
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    '\n' -> {
                        currentRow.add(currentField.toString())
                        currentField.clear()
                        rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> currentField.append(c)
                }
            }
            i++
        }
        if (currentField.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(currentField.toString())
            rows.add(currentRow.toList())
        }
        return rows
    }
}
