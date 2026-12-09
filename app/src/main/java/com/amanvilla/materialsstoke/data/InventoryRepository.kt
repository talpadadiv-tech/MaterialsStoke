package com.amanvilla.materialsstoke.data

import com.amanvilla.materialsstoke.model.DuplicateStrategy
import com.amanvilla.materialsstoke.model.ImportSummary
import com.amanvilla.materialsstoke.model.MaterialItem
import com.amanvilla.materialsstoke.model.Site
import com.amanvilla.materialsstoke.model.TeamMember
import com.amanvilla.materialsstoke.model.UserRole
import com.amanvilla.materialsstoke.model.UserSession
import com.amanvilla.materialsstoke.model.WorkAssignment
import com.amanvilla.materialsstoke.model.WorkStatus
import com.amanvilla.materialsstoke.util.ImportParseResult
import kotlinx.coroutines.flow.StateFlow

interface InventoryRepository {
    val session: StateFlow<UserSession?>
    val sites: StateFlow<List<Site>>
    val materials: StateFlow<List<MaterialItem>>
    val teamMembers: StateFlow<List<TeamMember>>
    val workAssignments: StateFlow<List<WorkAssignment>>
    val isSyncing: StateFlow<Boolean>

    suspend fun adjustQuantity(material: MaterialItem, delta: Double): Result<Unit>
    suspend fun setExactQuantity(material: MaterialItem, newQuantity: Double): Result<Unit>

    suspend fun saveMaterial(
        editingId: String?,
        name: String,
        category: String,
        siteId: String,
        quantity: Double,
        unit: String,
        minThreshold: Double,
        notes: String
    ): Result<Unit>

    suspend fun deleteMaterial(materialId: String): Result<Unit>

    suspend fun saveSite(
        editingId: String?,
        name: String,
        location: String,
        notes: String
    ): Result<Unit>

    suspend fun deleteSite(siteId: String): Result<Unit>

    suspend fun saveWorkAssignment(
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
    ): Result<Unit>

    suspend fun updateWorkStatus(assignment: WorkAssignment, newStatus: WorkStatus): Result<Unit>

    suspend fun deleteWorkAssignment(assignmentId: String): Result<Unit>

    suspend fun updateMemberRole(uid: String, newRole: UserRole): Result<Unit>

    suspend fun importInventory(
        parsed: ImportParseResult,
        strategy: DuplicateStrategy
    ): Result<ImportSummary>

    fun signOut()
}
