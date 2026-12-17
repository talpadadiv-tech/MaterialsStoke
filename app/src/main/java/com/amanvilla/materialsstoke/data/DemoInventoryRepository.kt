package com.amanvilla.materialsstoke.data

import android.content.Context
import com.amanvilla.materialsstoke.model.BOOTSTRAP_SUPERVISOR_EMAIL
import com.amanvilla.materialsstoke.model.DuplicateStrategy
import com.amanvilla.materialsstoke.model.ImportSummary
import com.amanvilla.materialsstoke.model.MaterialItem
import com.amanvilla.materialsstoke.model.Site
import com.amanvilla.materialsstoke.model.TeamMember
import com.amanvilla.materialsstoke.model.UserRole
import com.amanvilla.materialsstoke.model.UserSession
import com.amanvilla.materialsstoke.model.WorkAssignment
import com.amanvilla.materialsstoke.model.WorkStatus
import com.amanvilla.materialsstoke.model.normalizeMaterialKey
import com.amanvilla.materialsstoke.model.normalizeName
import com.amanvilla.materialsstoke.util.ImportParseResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

class DemoInventoryRepository(private val context: Context) : InventoryRepository {

    private val storageFile = File(context.filesDir, "demo_inventory_v1.json")

    private val _session = MutableStateFlow<UserSession?>(null)
    override val session: StateFlow<UserSession?> = _session.asStateFlow()

    private val _sites = MutableStateFlow<List<Site>>(emptyList())
    override val sites: StateFlow<List<Site>> = _sites.asStateFlow()

    private val _materials = MutableStateFlow<List<MaterialItem>>(emptyList())
    override val materials: StateFlow<List<MaterialItem>> = _materials.asStateFlow()

    private val _teamMembers = MutableStateFlow<List<TeamMember>>(emptyList())
    override val teamMembers: StateFlow<List<TeamMember>> = _teamMembers.asStateFlow()

    private val _workAssignments = MutableStateFlow<List<WorkAssignment>>(emptyList())
    override val workAssignments: StateFlow<List<WorkAssignment>> = _workAssignments.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    override val isSyncing: StateFlow<Boolean> = _isSyncing.asStateFlow()

    init {
        loadOrSeed()
    }

    fun startDemoSession(role: UserRole = UserRole.SUPERVISOR) {
        if (_sites.value.isEmpty() && _materials.value.isEmpty()) {
            loadOrSeed()
        }
        val demoMember = _teamMembers.value.firstOrNull { it.role == role }
        _session.value = UserSession(
            uid = demoMember?.uid ?: "demo-user-${role.firestoreValue}",
            email = demoMember?.email ?: "demo.${role.firestoreValue}@amanvilla.local",
            displayName = demoMember?.displayName ?: "Demo ${role.label}",
            role = role,
            isDemo = true
        )
        PendingWorkWidgetStore.saveAndNotify(context, _workAssignments.value)
    }

    override suspend fun adjustQuantity(material: MaterialItem, delta: Double): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canEdit) {
            return Result.failure(SecurityException("Read-only role cannot modify stock."))
        }
        val now = System.currentTimeMillis()
        _materials.value = _materials.value.map { item ->
            if (item.id == material.id) {
                val updatedQty = (item.safeQuantity + delta).coerceAtLeast(0.0)
                item.copy(
                    quantity = updatedQty,
                    updatedByUid = actor.uid,
                    updatedByName = actor.displayName,
                    updatedAt = now
                )
            } else {
                item
            }
        }
        persist()
        return Result.success(Unit)
    }

    override suspend fun setExactQuantity(material: MaterialItem, newQuantity: Double): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canEdit) {
            return Result.failure(SecurityException("Read-only role cannot modify stock."))
        }
        val now = System.currentTimeMillis()
        val safeQty = newQuantity.coerceAtLeast(0.0)
        _materials.value = _materials.value.map { item ->
            if (item.id == material.id) {
                item.copy(
                    quantity = safeQty,
                    updatedByUid = actor.uid,
                    updatedByName = actor.displayName,
                    updatedAt = now
                )
            } else {
                item
            }
        }
        persist()
        return Result.success(Unit)
    }

    override suspend fun saveMaterial(
        editingId: String?,
        name: String,
        category: String,
        siteId: String,
        quantity: Double,
        unit: String,
        minThreshold: Double,
        notes: String
    ): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canEdit) {
            return Result.failure(SecurityException("Read-only role cannot edit materials."))
        }
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Material name is required."))
        }
        val site = _sites.value.firstOrNull { it.id == siteId }
            ?: return Result.failure(IllegalArgumentException("Please select a valid construction site."))

        val key = normalizeMaterialKey(siteId, cleanName)
        val duplicate = _materials.value.any {
            it.id != editingId && normalizeMaterialKey(it.siteId, it.name) == key
        }
        if (duplicate) {
            return Result.failure(
                IllegalStateException("'$cleanName' already exists at ${site.name}.")
            )
        }

        val now = System.currentTimeMillis()
        val safeQty = quantity.coerceAtLeast(0.0)
        val safeMin = minThreshold.coerceAtLeast(0.0)

        if (editingId == null) {
            val newItem = MaterialItem(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                category = category,
                siteId = site.id,
                siteName = site.name,
                quantity = safeQty,
                unit = unit,
                minThreshold = safeMin,
                notes = notes.trim(),
                updatedByUid = actor.uid,
                updatedByName = actor.displayName,
                updatedAt = now
            )
            _materials.value = listOf(newItem) + _materials.value
        } else {
            _materials.value = _materials.value.map { item ->
                if (item.id == editingId) {
                    item.copy(
                        name = cleanName,
                        category = category,
                        siteId = site.id,
                        siteName = site.name,
                        quantity = safeQty,
                        unit = unit,
                        minThreshold = safeMin,
                        notes = notes.trim(),
                        updatedByUid = actor.uid,
                        updatedByName = actor.displayName,
                        updatedAt = now
                    )
                } else {
                    item
                }
            }
        }
        persist()
        return Result.success(Unit)
    }

    override suspend fun deleteMaterial(materialId: String): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canEdit) {
            return Result.failure(SecurityException("Read-only role cannot delete materials."))
        }
        _materials.value = _materials.value.filterNot { it.id == materialId }
        persist()
        return Result.success(Unit)
    }

    override suspend fun saveSite(
        editingId: String?,
        name: String,
        location: String,
        notes: String
    ): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canEdit) {
            return Result.failure(SecurityException("Read-only role cannot manage sites."))
        }
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Site name is required."))
        }
        val norm = normalizeName(cleanName)
        val duplicate = _sites.value.any { it.id != editingId && it.normalizedName == norm }
        if (duplicate) {
            return Result.failure(IllegalStateException("A site named '$cleanName' already exists."))
        }

        val now = System.currentTimeMillis()
        if (editingId == null) {
            val newSite = Site(
                id = UUID.randomUUID().toString(),
                name = cleanName,
                location = location.trim(),
                notes = notes.trim(),
                createdAt = now,
                updatedAt = now,
                updatedBy = actor.displayName,
                updatedByUid = actor.uid
            )
            _sites.value = _sites.value + newSite
        } else {
            _sites.value = _sites.value.map { site ->
                if (site.id == editingId) {
                    site.copy(
                        name = cleanName,
                        location = location.trim(),
                        notes = notes.trim(),
                        updatedAt = now,
                        updatedBy = actor.displayName,
                        updatedByUid = actor.uid
                    )
                } else {
                    site
                }
            }
            _materials.value = _materials.value.map { mat ->
                if (mat.siteId == editingId) mat.copy(siteName = cleanName) else mat
            }
            _workAssignments.value = _workAssignments.value.map { work ->
                if (work.siteId == editingId) work.copy(siteName = cleanName) else work
            }
        }
        persist()
        return Result.success(Unit)
    }

    override suspend fun deleteSite(siteId: String): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canEdit) {
            return Result.failure(SecurityException("Read-only role cannot delete sites."))
        }
        val linkedCount = _materials.value.count { it.siteId == siteId }
        if (linkedCount > 0) {
            return Result.failure(
                IllegalStateException(
                    "Cannot delete site: $linkedCount material(s) are still assigned to it."
                )
            )
        }
        _sites.value = _sites.value.filterNot { it.id == siteId }
        persist()
        return Result.success(Unit)
    }

    override suspend fun saveWorkAssignment(
        editingId: String?,
        houseNumber: String,
        agencyName: String,
        title: String,
        siteId: String,
        status: WorkStatus,
        targetDateMillis: Long?,
        assignedToUid: String,
        assignedToName: String,
        notes: String
    ): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        val cleanHouse = houseNumber.trim()
        val cleanAgency = agencyName.trim()
        val cleanTitle = title.trim()
        if (cleanHouse.isEmpty()) {
            return Result.failure(IllegalArgumentException("House / Unit number is required."))
        }
        if (cleanAgency.isEmpty()) {
            return Result.failure(IllegalArgumentException("Agency / Contractor name is required."))
        }
        if (cleanTitle.isEmpty()) {
            return Result.failure(IllegalArgumentException("Work description is required."))
        }
        val site = if (siteId.isNotBlank()) _sites.value.firstOrNull { it.id == siteId } else null
        val now = System.currentTimeMillis()

        if (editingId == null) {
            val created = WorkAssignment(
                id = UUID.randomUUID().toString(),
                houseNumber = cleanHouse,
                agencyName = cleanAgency,
                title = cleanTitle,
                siteId = site?.id ?: "",
                siteName = site?.name ?: "",
                status = status,
                targetDateMillis = targetDateMillis,
                assignedToUid = assignedToUid.trim(),
                assignedToName = assignedToName.trim(),
                notes = notes.trim(),
                createdAt = now,
                updatedByUid = actor.uid,
                updatedByName = actor.displayName,
                updatedAt = now
            )
            _workAssignments.value = listOf(created) + _workAssignments.value
        } else {
            _workAssignments.value = _workAssignments.value.map { work ->
                if (work.id == editingId) {
                    work.copy(
                        houseNumber = cleanHouse,
                        agencyName = cleanAgency,
                        title = cleanTitle,
                        siteId = site?.id ?: "",
                        siteName = site?.name ?: "",
                        status = status,
                        targetDateMillis = targetDateMillis,
                        assignedToUid = assignedToUid.trim(),
                        assignedToName = assignedToName.trim(),
                        notes = notes.trim(),
                        updatedByUid = actor.uid,
                        updatedByName = actor.displayName,
                        updatedAt = now
                    )
                } else {
                    work
                }
            }
        }
        persist()
        PendingWorkWidgetStore.saveAndNotify(context, _workAssignments.value)
        return Result.success(Unit)
    }

    override suspend fun updateWorkStatus(assignment: WorkAssignment, newStatus: WorkStatus): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        val now = System.currentTimeMillis()
        _workAssignments.value = _workAssignments.value.map { work ->
            if (work.id == assignment.id) {
                work.copy(
                    status = newStatus,
                    updatedByUid = actor.uid,
                    updatedByName = actor.displayName,
                    updatedAt = now
                )
            } else {
                work
            }
        }
        persist()
        PendingWorkWidgetStore.saveAndNotify(context, _workAssignments.value)
        return Result.success(Unit)
    }

    override suspend fun deleteWorkAssignment(assignmentId: String): Result<Unit> {
        _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        _workAssignments.value = _workAssignments.value.filterNot { it.id == assignmentId }
        persist()
        PendingWorkWidgetStore.saveAndNotify(context, _workAssignments.value)
        return Result.success(Unit)
    }

    override suspend fun updateMemberRole(uid: String, newRole: UserRole): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canManageTeam) {
            return Result.failure(SecurityException("Only Supervisors can change team roles."))
        }
        val now = System.currentTimeMillis()
        _teamMembers.value = _teamMembers.value.map { member ->
            if (member.uid == uid) {
                member.copy(role = newRole, updatedAt = now)
            } else {
                member
            }
        }
        if (actor.uid == uid) {
            _session.value = actor.copy(role = newRole)
        }
        persist()
        return Result.success(Unit)
    }

    override suspend fun importInventory(
        parsed: ImportParseResult,
        strategy: DuplicateStrategy
    ): Result<ImportSummary> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canEdit) {
            return Result.failure(SecurityException("Read-only role cannot import inventory."))
        }
        val now = System.currentTimeMillis()
        val currentSites = _sites.value.toMutableList()
        val currentMaterials = _materials.value.toMutableList()
        var sitesCreated = 0
        var materialsAdded = 0
        var materialsUpdated = 0
        var duplicatesSkipped = 0

        fun findOrCreateSite(siteName: String, location: String, notes: String): Site {
            val norm = normalizeName(siteName)
            val existing = currentSites.firstOrNull { it.normalizedName == norm }
            if (existing != null) return existing
            val created = Site(
                id = UUID.randomUUID().toString(),
                name = siteName.trim(),
                location = location.trim(),
                notes = notes.trim(),
                createdAt = now,
                updatedAt = now,
                updatedBy = actor.displayName
            )
            currentSites.add(created)
            sitesCreated++
            return created
        }

        parsed.sites.forEach { s ->
            findOrCreateSite(s.name, s.location, s.notes)
        }

        parsed.materials.forEach { m ->
            val site = findOrCreateSite(m.siteName, m.siteLocation, "")
            val key = normalizeMaterialKey(site.id, m.name)
            val existingIdx = currentMaterials.indexOfFirst {
                normalizeMaterialKey(it.siteId, it.name) == key
            }
            if (existingIdx >= 0) {
                if (strategy == DuplicateStrategy.SKIP) {
                    duplicatesSkipped++
                } else {
                    val existing = currentMaterials[existingIdx]
                    currentMaterials[existingIdx] = existing.copy(
                        category = m.category,
                        quantity = m.quantity.coerceAtLeast(0.0),
                        unit = m.unit,
                        minThreshold = m.minThreshold.coerceAtLeast(0.0),
                        notes = m.notes,
                        updatedByUid = actor.uid,
                        updatedByName = actor.displayName,
                        updatedAt = now
                    )
                    materialsUpdated++
                }
            } else {
                currentMaterials.add(
                    MaterialItem(
                        id = UUID.randomUUID().toString(),
                        name = m.name.trim(),
                        category = m.category,
                        siteId = site.id,
                        siteName = site.name,
                        quantity = m.quantity.coerceAtLeast(0.0),
                        unit = m.unit,
                        minThreshold = m.minThreshold.coerceAtLeast(0.0),
                        notes = m.notes.trim(),
                        updatedByUid = actor.uid,
                        updatedByName = actor.displayName,
                        updatedAt = now
                    )
                )
                materialsAdded++
            }
        }

        _sites.value = currentSites
        _materials.value = currentMaterials
        persist()
        return Result.success(
            ImportSummary(
                sitesCreated = sitesCreated,
                materialsAdded = materialsAdded,
                materialsUpdated = materialsUpdated,
                duplicatesSkipped = duplicatesSkipped,
                errors = parsed.errors
            )
        )
    }

    override fun signOut() {
        _session.value = null
        PendingWorkWidgetStore.clearAndNotify(context)
    }

    private fun loadOrSeed() {
        if (storageFile.exists()) {
            try {
                val root = JSONObject(storageFile.readText())
                val sitesArr = root.optJSONArray("sites") ?: JSONArray()
                val loadedSites = mutableListOf<Site>()
                for (i in 0 until sitesArr.length()) {
                    val o = sitesArr.getJSONObject(i)
                    loadedSites.add(
                        Site(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            location = o.optString("location"),
                            notes = o.optString("notes"),
                            createdAt = o.optLong("createdAt"),
                            updatedAt = o.optLong("updatedAt"),
                            updatedBy = o.optString("updatedBy")
                        )
                    )
                }

                val matsArr = root.optJSONArray("materials") ?: JSONArray()
                val loadedMats = mutableListOf<MaterialItem>()
                for (i in 0 until matsArr.length()) {
                    val o = matsArr.getJSONObject(i)
                    loadedMats.add(
                        MaterialItem(
                            id = o.getString("id"),
                            name = o.getString("name"),
                            category = o.optString("category"),
                            siteId = o.optString("siteId"),
                            siteName = o.optString("siteName"),
                            quantity = o.optDouble("quantity", 0.0).coerceAtLeast(0.0),
                            unit = o.optString("unit", "Bags"),
                            minThreshold = o.optDouble("minThreshold", 0.0).coerceAtLeast(0.0),
                            notes = o.optString("notes"),
                            updatedByUid = o.optString("updatedByUid"),
                            updatedByName = o.optString("updatedByName"),
                            updatedAt = o.optLong("updatedAt")
                        )
                    )
                }

                val teamArr = root.optJSONArray("team") ?: JSONArray()
                val loadedTeam = mutableListOf<TeamMember>()
                for (i in 0 until teamArr.length()) {
                    val o = teamArr.getJSONObject(i)
                    loadedTeam.add(
                        TeamMember(
                            uid = o.getString("uid"),
                            email = o.getString("email"),
                            displayName = o.optString("displayName"),
                            role = UserRole.fromString(o.optString("role")),
                            updatedAt = o.optLong("updatedAt")
                        )
                    )
                }

                val workArr = root.optJSONArray("workAssignments")
                val loadedWork = if (workArr != null) {
                    buildList {
                        for (i in 0 until workArr.length()) {
                            val o = workArr.getJSONObject(i)
                            val targetMillis = if (o.has("targetDateMillis") && !o.isNull("targetDateMillis")) {
                                o.optLong("targetDateMillis").takeIf { it > 0L }
                            } else {
                                null
                            }
                            add(
                                WorkAssignment(
                                    id = o.getString("id"),
                                    houseNumber = o.optString("houseNumber"),
                                    agencyName = o.optString("agencyName"),
                                    title = o.optString("title"),
                                    siteId = o.optString("siteId"),
                                    siteName = o.optString("siteName"),
                                    status = WorkStatus.fromString(o.optString("status")),
                                    targetDateMillis = targetMillis,
                                    assignedToUid = o.optString("assignedToUid"),
                                    assignedToName = o.optString("assignedToName"),
                                    notes = o.optString("notes"),
                                    createdAt = o.optLong("createdAt"),
                                    updatedByUid = o.optString("updatedByUid"),
                                    updatedByName = o.optString("updatedByName"),
                                    updatedAt = o.optLong("updatedAt")
                                )
                            )
                        }
                    }
                } else {
                    defaultWorkAssignments(loadedSites)
                }

                if (loadedSites.isNotEmpty()) {
                    _sites.value = loadedSites
                    _materials.value = loadedMats
                    _teamMembers.value = loadedTeam.ifEmpty { defaultTeam() }
                    _workAssignments.value = loadedWork
                    return
                }
            } catch (_: Exception) {
                // Re-seed if local cache was malformed
            }
        }
        seedDefaultData()
    }

    private fun seedDefaultData() {
        val now = System.currentTimeMillis()
        val s1 = Site(
            id = "site-aman-villa",
            name = "Aman Villa - Tower A",
            location = "Plot 14, Sector 9",
            notes = "Main residential superstructure",
            createdAt = now - 86_400_000L * 7,
            updatedAt = now - 3_600_000L,
            updatedBy = "Site Supervisor"
        )
        val s2 = Site(
            id = "site-highway-4",
            name = "Highway Overpass S4",
            location = "NH-48 Interchange",
            notes = "Pier & deck slab phase",
            createdAt = now - 86_400_000L * 5,
            updatedAt = now - 7_200_000L,
            updatedBy = "Rohan Engineer"
        )
        val s3 = Site(
            id = "site-central-yard",
            name = "Central Depot Yard",
            location = "Industrial Ring Road",
            notes = "Bulk buffer stock",
            createdAt = now - 86_400_000L * 10,
            updatedAt = now - 14_400_000L,
            updatedBy = "Site Supervisor"
        )
        _sites.value = listOf(s1, s2, s3)

        _materials.value = listOf(
            MaterialItem(
                id = "mat-1",
                name = "OPC 53 Grade Cement",
                category = "Cement & Concrete",
                siteId = s1.id,
                siteName = s1.name,
                quantity = 145.0,
                unit = "Bags",
                minThreshold = 50.0,
                notes = "Keep dry under tarpaulin bay 2",
                updatedByUid = "demo-sup",
                updatedByName = "Site Supervisor",
                updatedAt = now - 1_200_000L
            ),
            MaterialItem(
                id = "mat-2",
                name = "TMT Fe-550D Rebar 16mm",
                category = "Steel & Rebar",
                siteId = s1.id,
                siteName = s1.name,
                quantity = 18.0,
                unit = "Tons",
                minThreshold = 20.0,
                notes = "Reorder batch approved for Friday",
                updatedByUid = "demo-eng",
                updatedByName = "Rohan Engineer",
                updatedAt = now - 2_400_000L
            ),
            MaterialItem(
                id = "mat-3",
                name = "AAC Concrete Blocks 200mm",
                category = "Bricks & Blocks",
                siteId = s1.id,
                siteName = s1.name,
                quantity = 0.0,
                unit = "Pcs",
                minThreshold = 250.0,
                notes = "Urgent: Level 4 masonry stalled",
                updatedByUid = "demo-sup",
                updatedByName = "Site Supervisor",
                updatedAt = now - 900_000L
            ),
            MaterialItem(
                id = "mat-4",
                name = "Washed River Sand",
                category = "Aggregates & Sand",
                siteId = s2.id,
                siteName = s2.name,
                quantity = 42.5,
                unit = "m³",
                minThreshold = 15.0,
                notes = "Pier P-12 concrete pour stock",
                updatedByUid = "demo-eng",
                updatedByName = "Rohan Engineer",
                updatedAt = now - 5_400_000L
            ),
            MaterialItem(
                id = "mat-5",
                name = "20mm Crushed Aggregate",
                category = "Aggregates & Sand",
                siteId = s2.id,
                siteName = s2.name,
                quantity = 12.0,
                unit = "m³",
                minThreshold = 15.0,
                notes = "Low reserve after morning batching",
                updatedByUid = "demo-eng",
                updatedByName = "Rohan Engineer",
                updatedAt = now - 3_900_000L
            ),
            MaterialItem(
                id = "mat-6",
                name = "Shuttering Plywood 18mm",
                category = "Timber",
                siteId = s2.id,
                siteName = s2.name,
                quantity = 64.0,
                unit = "Sheets",
                minThreshold = 20.0,
                notes = "Marine grade phenolic film",
                updatedByUid = "demo-sup",
                updatedByName = "Site Supervisor",
                updatedAt = now - 18_000_000L
            ),
            MaterialItem(
                id = "mat-7",
                name = "UPVC SWR Pipe 110mm",
                category = "Plumbing",
                siteId = s1.id,
                siteName = s1.name,
                quantity = 35.0,
                unit = "Rods",
                minThreshold = 12.0,
                notes = "3m standard lengths",
                updatedByUid = "demo-eng",
                updatedByName = "Rohan Engineer",
                updatedAt = now - 25_000_000L
            ),
            MaterialItem(
                id = "mat-8",
                name = "FR PVC Copper Wire 2.5 sqmm",
                category = "Electrical",
                siteId = s3.id,
                siteName = s3.name,
                quantity = 9.0,
                unit = "Bundles",
                minThreshold = 10.0,
                notes = "Red/Black/Green 90m coils",
                updatedByUid = "demo-sup",
                updatedByName = "Site Supervisor",
                updatedAt = now - 30_000_000L
            ),
            MaterialItem(
                id = "mat-9",
                name = "Exterior Weatherproof Primer",
                category = "Paint & Finishing",
                siteId = s3.id,
                siteName = s3.name,
                quantity = 220.0,
                unit = "Liters",
                minThreshold = 60.0,
                notes = "20L drums sealed",
                updatedByUid = "demo-sup",
                updatedByName = "Site Supervisor",
                updatedAt = now - 40_000_000L
            )
        )
        _teamMembers.value = defaultTeam()
        _workAssignments.value = defaultWorkAssignments(_sites.value)
        persist()
    }

    private fun defaultWorkAssignments(sites: List<Site>): List<WorkAssignment> {
        val now = System.currentTimeMillis()
        val s1 = sites.firstOrNull()
        val dayMillis = 86_400_000L
        val utcToday = (now / dayMillis) * dayMillis
        return listOf(
            WorkAssignment(
                id = "work-1",
                houseNumber = "House A-12",
                agencyName = "Shree Plumbing Agency",
                title = "Bathroom concealed piping & pressure test",
                siteId = s1?.id.orEmpty(),
                siteName = s1?.name.orEmpty(),
                status = WorkStatus.IN_PROGRESS,
                targetDateMillis = utcToday + dayMillis * 2,
                assignedToUid = "demo-eng",
                assignedToName = "Rohan Engineer (Demo)",
                notes = "Check UPVC SWR 110mm joints before closing wall",
                createdAt = now - dayMillis,
                updatedByUid = "demo-sup",
                updatedByName = "Site Supervisor (Demo)",
                updatedAt = now - 3_600_000L
            ),
            WorkAssignment(
                id = "work-2",
                houseNumber = "House B-04",
                agencyName = "Apex Electricals",
                title = "Main DB box installation & room wiring",
                siteId = s1?.id.orEmpty(),
                siteName = s1?.name.orEmpty(),
                status = WorkStatus.PENDING,
                targetDateMillis = utcToday + dayMillis * 5,
                assignedToUid = "demo-sup",
                assignedToName = "Site Supervisor (Demo)",
                notes = "Use 2.5 sqmm FR copper coils",
                createdAt = now - dayMillis * 2,
                updatedByUid = "demo-sup",
                updatedByName = "Site Supervisor (Demo)",
                updatedAt = now - 7_200_000L
            ),
            WorkAssignment(
                id = "work-3",
                houseNumber = "House A-08",
                agencyName = "Patel Plaster Works",
                title = "External wall sand-face plastering",
                siteId = s1?.id.orEmpty(),
                siteName = s1?.name.orEmpty(),
                status = WorkStatus.DONE,
                targetDateMillis = utcToday - dayMillis,
                assignedToUid = "demo-eng",
                assignedToName = "Rohan Engineer (Demo)",
                notes = "Curing completed for 7 days",
                createdAt = now - dayMillis * 6,
                updatedByUid = "demo-eng",
                updatedByName = "Rohan Engineer (Demo)",
                updatedAt = now - 18_000_000L
            )
        )
    }

    private fun defaultTeam(): List<TeamMember> {
        val now = System.currentTimeMillis()
        return listOf(
            TeamMember(
                uid = "demo-sup",
                email = BOOTSTRAP_SUPERVISOR_EMAIL,
                displayName = "Site Supervisor (Demo)",
                role = UserRole.SUPERVISOR,
                updatedAt = now
            ),
            TeamMember(
                uid = "demo-eng",
                email = "rohan.engineer@amanvilla.com",
                displayName = "Rohan Engineer (Demo)",
                role = UserRole.ENGINEER,
                updatedAt = now
            ),
            TeamMember(
                uid = "demo-bld",
                email = "crew.builder@amanvilla.com",
                displayName = "Field Builder (Demo)",
                role = UserRole.BUILDER,
                updatedAt = now
            )
        )
    }

    private fun persist() {
        try {
            val root = JSONObject()
            val sitesArr = JSONArray()
            _sites.value.forEach { s ->
                sitesArr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("name", s.name)
                        put("location", s.location)
                        put("notes", s.notes)
                        put("createdAt", s.createdAt)
                        put("updatedAt", s.updatedAt)
                        put("updatedBy", s.updatedBy)
                    }
                )
            }
            root.put("sites", sitesArr)

            val matsArr = JSONArray()
            _materials.value.forEach { m ->
                matsArr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("name", m.name)
                        put("category", m.category)
                        put("siteId", m.siteId)
                        put("siteName", m.siteName)
                        put("quantity", m.safeQuantity)
                        put("unit", m.unit)
                        put("minThreshold", m.minThreshold)
                        put("notes", m.notes)
                        put("updatedByUid", m.updatedByUid)
                        put("updatedByName", m.updatedByName)
                        put("updatedAt", m.updatedAt)
                    }
                )
            }
            root.put("materials", matsArr)

            val teamArr = JSONArray()
            _teamMembers.value.forEach { t ->
                teamArr.put(
                    JSONObject().apply {
                        put("uid", t.uid)
                        put("email", t.email)
                        put("displayName", t.displayName)
                        put("role", t.role.firestoreValue)
                        put("updatedAt", t.updatedAt)
                    }
                )
            }
            root.put("team", teamArr)

            val workArr = JSONArray()
            _workAssignments.value.forEach { w ->
                workArr.put(
                    JSONObject().apply {
                        put("id", w.id)
                        put("houseNumber", w.houseNumber)
                        put("agencyName", w.agencyName)
                        put("title", w.title)
                        put("siteId", w.siteId)
                        put("siteName", w.siteName)
                        put("status", w.status.firestoreValue)
                        put("targetDateMillis", w.targetDateMillis ?: JSONObject.NULL)
                        put("assignedToUid", w.assignedToUid)
                        put("assignedToName", w.assignedToName)
                        put("notes", w.notes)
                        put("createdAt", w.createdAt)
                        put("updatedByUid", w.updatedByUid)
                        put("updatedByName", w.updatedByName)
                        put("updatedAt", w.updatedAt)
                    }
                )
            }
            root.put("workAssignments", workArr)

            storageFile.writeText(root.toString())
        } catch (_: Exception) {
            // Best-effort local persistence
        }
    }
}
