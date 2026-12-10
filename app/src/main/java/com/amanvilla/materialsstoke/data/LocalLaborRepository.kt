package com.amanvilla.materialsstoke.data

import android.content.Context
import com.amanvilla.materialsstoke.model.DailyLaborEntry
import com.amanvilla.materialsstoke.model.LaborAgency
import com.amanvilla.materialsstoke.model.agencyTypeSortOrder
import com.amanvilla.materialsstoke.model.defaultLaborAgencies
import com.amanvilla.materialsstoke.model.normalizeAgencyType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Stores all agency attendance records and agency definitions strictly locally on the device.
 * Never syncs or shares attendance data with Firebase.
 */
class LocalLaborRepository(context: Context) {

    private val storageFile = File(context.applicationContext.filesDir, "local_attendance_v1.json")
    private val lock = Any()

    private val _laborAgencies = MutableStateFlow<List<LaborAgency>>(emptyList())
    val laborAgencies: StateFlow<List<LaborAgency>> = _laborAgencies.asStateFlow()

    private val _laborEntries = MutableStateFlow<List<DailyLaborEntry>>(emptyList())
    val laborEntries: StateFlow<List<DailyLaborEntry>> = _laborEntries.asStateFlow()

    init {
        loadOrSeed()
    }

    suspend fun saveLaborEntry(entry: DailyLaborEntry): Result<Unit> = withContext(Dispatchers.IO) {
        if (entry.date.isBlank() || entry.agencyId.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Date and agency are required."))
        }
        try {
            synchronized(lock) {
                val now = System.currentTimeMillis()
                val docId = "${entry.date}__${entry.agencyId}"
                val saved = entry.copy(
                    id = docId,
                    agencyType = normalizeAgencyType(entry.agencyType),
                    updatedAt = now
                )
                val updated = (_laborEntries.value.filterNot { it.id == docId } + saved)
                    .sortedWith(entryComparator)
                _laborEntries.value = updated
                persistLocked()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveBulkLaborEntries(entries: List<DailyLaborEntry>): Result<Unit> = withContext(Dispatchers.IO) {
        if (entries.isEmpty()) return@withContext Result.success(Unit)
        try {
            synchronized(lock) {
                val now = System.currentTimeMillis()
                val map = _laborEntries.value.associateBy { it.id }.toMutableMap()
                entries.forEach { entry ->
                    if (entry.date.isNotBlank() && entry.agencyId.isNotBlank()) {
                        val docId = "${entry.date}__${entry.agencyId}"
                        map[docId] = entry.copy(
                            id = docId,
                            agencyType = normalizeAgencyType(entry.agencyType),
                            updatedAt = now
                        )
                    }
                }
                _laborEntries.value = map.values.sortedWith(entryComparator)
                persistLocked()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteLaborEntry(entryId: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (entryId.isBlank()) return@withContext Result.success(Unit)
        try {
            synchronized(lock) {
                _laborEntries.value = _laborEntries.value.filterNot { it.id == entryId }
                persistLocked()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun addLaborAgency(
        name: String,
        agencyType: String,
        trade: String,
        contactPerson: String,
        phone: String,
        hasSubTypes: Boolean,
        isEpoxyWaterproofing: Boolean,
        isOnlyKarigar: Boolean
    ): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Agency name is required."))
        }
        try {
            synchronized(lock) {
                val now = System.currentTimeMillis()
                val cleanType = normalizeAgencyType(agencyType)
                val effectiveHasSubTypes = hasSubTypes || (cleanType == "Contractors")
                val baseOrder = when (cleanType) {
                    "Contractors" -> 100
                    "Tiles work agencies" -> 200
                    "Plumbers" -> 300
                    "Electrician" -> 400
                    "Color/laafi" -> 500
                    else -> 600
                }
                val agency = LaborAgency(
                    id = UUID.randomUUID().toString(),
                    name = cleanName,
                    agencyType = cleanType,
                    trade = trade.trim(),
                    contactPerson = contactPerson.trim(),
                    phone = phone.trim(),
                    hasSubTypes = effectiveHasSubTypes,
                    isEpoxyWaterproofing = isEpoxyWaterproofing,
                    isOnlyKarigar = isOnlyKarigar,
                    orderIndex = baseOrder + 50,
                    isActive = true,
                    createdAt = now,
                    updatedAt = now
                )
                _laborAgencies.value = (_laborAgencies.value + agency).sortedWith(agencyComparator)
                persistLocked()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateLaborAgency(agency: LaborAgency): Result<Unit> = withContext(Dispatchers.IO) {
        val cleanName = agency.name.trim()
        if (cleanName.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Agency name is required."))
        }
        try {
            synchronized(lock) {
                val now = System.currentTimeMillis()
                val cleanType = normalizeAgencyType(agency.agencyType)
                val updatedAgency = agency.copy(
                    name = cleanName,
                    agencyType = cleanType,
                    hasSubTypes = agency.hasSubTypes || (cleanType == "Contractors"),
                    updatedAt = now
                )
                _laborAgencies.value = _laborAgencies.value
                    .map { if (it.id == updatedAgency.id) updatedAgency else it }
                    .sortedWith(agencyComparator)

                // Keep agency name/type consistent on existing local entries
                _laborEntries.value = _laborEntries.value
                    .map { entry ->
                        if (entry.agencyId == updatedAgency.id) {
                            entry.copy(agencyName = cleanName, agencyType = cleanType)
                        } else {
                            entry
                        }
                    }
                    .sortedWith(entryComparator)

                persistLocked()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteLaborAgency(agencyId: String): Result<Unit> = withContext(Dispatchers.IO) {
        if (agencyId.isBlank()) return@withContext Result.success(Unit)
        try {
            synchronized(lock) {
                _laborAgencies.value = _laborAgencies.value.filterNot { it.id == agencyId }
                persistLocked()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun resetLaborAgenciesToDefault(): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            synchronized(lock) {
                _laborAgencies.value = defaultLaborAgencies().sortedWith(agencyComparator)
                persistLocked()
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun loadOrSeed() {
        synchronized(lock) {
            if (storageFile.exists()) {
                try {
                    val root = JSONObject(storageFile.readText())
                    val agenciesArr = root.optJSONArray("agencies") ?: JSONArray()
                    val loadedAgencies = mutableListOf<LaborAgency>()
                    for (i in 0 until agenciesArr.length()) {
                        val o = agenciesArr.getJSONObject(i)
                        loadedAgencies.add(
                            LaborAgency(
                                id = o.getString("id"),
                                name = o.optString("name"),
                                agencyType = normalizeAgencyType(o.optString("agencyType")),
                                trade = o.optString("trade"),
                                contactPerson = o.optString("contactPerson"),
                                phone = o.optString("phone"),
                                defaultDailyRate = o.optDouble("defaultDailyRate", 0.0),
                                hasSubTypes = o.optBoolean("hasSubTypes", false),
                                isEpoxyWaterproofing = o.optBoolean("isEpoxyWaterproofing", false),
                                isOnlyKarigar = o.optBoolean("isOnlyKarigar", false),
                                orderIndex = o.optInt("orderIndex", 0),
                                isActive = o.optBoolean("isActive", true),
                                createdAt = o.optLong("createdAt"),
                                updatedAt = o.optLong("updatedAt")
                            )
                        )
                    }

                    val entriesArr = root.optJSONArray("entries") ?: JSONArray()
                    val loadedEntries = mutableListOf<DailyLaborEntry>()
                    for (i in 0 until entriesArr.length()) {
                        val o = entriesArr.getJSONObject(i)
                        loadedEntries.add(
                            DailyLaborEntry(
                                id = o.getString("id"),
                                date = o.optString("date"),
                                agencyId = o.optString("agencyId"),
                                agencyName = o.optString("agencyName"),
                                agencyType = normalizeAgencyType(o.optString("agencyType")),
                                karigarCount = o.optInt("karigarCount", 0).coerceAtLeast(0),
                                majurCount = o.optInt("majurCount", 0).coerceAtLeast(0),
                                saliyaKarigarCount = o.optInt("saliyaKarigarCount", 0).coerceAtLeast(0),
                                saliyaMajurCount = o.optInt("saliyaMajurCount", 0).coerceAtLeast(0),
                                sentingKarigarCount = o.optInt("sentingKarigarCount", 0).coerceAtLeast(0),
                                sentingMajurCount = o.optInt("sentingMajurCount", 0).coerceAtLeast(0),
                                epoxyCount = o.optInt("epoxyCount", 0).coerceAtLeast(0),
                                waterproofingCount = o.optInt("waterproofingCount", 0).coerceAtLeast(0),
                                overtimeHours = o.optDouble("overtimeHours", 0.0),
                                locationOrTask = o.optString("locationOrTask"),
                                remarks = o.optString("remarks"),
                                updatedAt = o.optLong("updatedAt")
                            )
                        )
                    }

                    if (loadedAgencies.isNotEmpty()) {
                        _laborAgencies.value = loadedAgencies.sortedWith(agencyComparator)
                        _laborEntries.value = loadedEntries.sortedWith(entryComparator)
                        return
                    }
                } catch (_: Exception) {
                    // Fall through to default seed if local JSON was unreadable
                }
            }

            _laborAgencies.value = defaultLaborAgencies().sortedWith(agencyComparator)
            _laborEntries.value = emptyList()
            persistLocked()
        }
    }

    private fun persistLocked() {
        val root = JSONObject()

        val agenciesArr = JSONArray()
        _laborAgencies.value.forEach { a ->
            agenciesArr.put(
                JSONObject().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("agencyType", a.agencyType)
                    put("trade", a.trade)
                    put("contactPerson", a.contactPerson)
                    put("phone", a.phone)
                    put("defaultDailyRate", a.defaultDailyRate)
                    put("hasSubTypes", a.hasSubTypes)
                    put("isEpoxyWaterproofing", a.isEpoxyWaterproofing)
                    put("isOnlyKarigar", a.isOnlyKarigar)
                    put("orderIndex", a.orderIndex)
                    put("isActive", a.isActive)
                    put("createdAt", a.createdAt)
                    put("updatedAt", a.updatedAt)
                }
            )
        }
        root.put("agencies", agenciesArr)

        val entriesArr = JSONArray()
        _laborEntries.value.forEach { e ->
            entriesArr.put(
                JSONObject().apply {
                    put("id", e.id)
                    put("date", e.date)
                    put("agencyId", e.agencyId)
                    put("agencyName", e.agencyName)
                    put("agencyType", e.agencyType)
                    put("karigarCount", e.karigarCount.coerceAtLeast(0))
                    put("majurCount", e.majurCount.coerceAtLeast(0))
                    put("saliyaKarigarCount", e.saliyaKarigarCount.coerceAtLeast(0))
                    put("saliyaMajurCount", e.saliyaMajurCount.coerceAtLeast(0))
                    put("sentingKarigarCount", e.sentingKarigarCount.coerceAtLeast(0))
                    put("sentingMajurCount", e.sentingMajurCount.coerceAtLeast(0))
                    put("epoxyCount", e.epoxyCount.coerceAtLeast(0))
                    put("waterproofingCount", e.waterproofingCount.coerceAtLeast(0))
                    put("overtimeHours", e.overtimeHours)
                    put("locationOrTask", e.locationOrTask)
                    put("remarks", e.remarks)
                    put("updatedAt", e.updatedAt)
                }
            )
        }
        root.put("entries", entriesArr)

        val tmp = File(storageFile.parentFile, "${storageFile.name}.tmp")
        tmp.writeText(root.toString())
        if (!tmp.renameTo(storageFile)) {
            storageFile.writeText(root.toString())
            tmp.delete()
        }
    }

    companion object {
        private val agencyComparator = compareByDescending<LaborAgency> { it.isActive }
            .thenBy { agencyTypeSortOrder(it.agencyType) }
            .thenBy { it.orderIndex }
            .thenBy { it.name.lowercase() }

        private val entryComparator = compareBy<DailyLaborEntry> { it.date }
            .thenBy { agencyTypeSortOrder(it.agencyType) }
            .thenBy { it.agencyName.lowercase() }
    }
}
