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
import com.amanvilla.materialsstoke.util.SiteUpdateNotificationHelper
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

class FirebaseInventoryRepository(private val context: Context) : InventoryRepository {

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

    private var auth: FirebaseAuth? = null
    private var db: FirebaseFirestore? = null
    private val notificationSyncState by lazy { NotificationSyncState(context) }

    private var sitesListener: ListenerRegistration? = null
    private var materialsListener: ListenerRegistration? = null
    private var workAssignmentsListener: ListenerRegistration? = null
    private var roleListener: ListenerRegistration? = null
    private var teamListener: ListenerRegistration? = null

    val isFirebaseConfigured: Boolean
        get() = ensureFirebaseInitialized()

    private fun ensureFirebaseInitialized(): Boolean {
        return try {
            val app = if (FirebaseApp.getApps(context).isNotEmpty()) {
                FirebaseApp.getInstance()
            } else {
                FirebaseApp.initializeApp(context)
            }
            if (app != null) {
                if (auth == null) auth = FirebaseAuth.getInstance(app)
                if (db == null) db = FirebaseFirestore.getInstance(app)
                true
            } else {
                false
            }
        } catch (_: Exception) {
            false
        }
    }

    suspend fun restoreSessionIfSignedIn(): UserSession? {
        if (!ensureFirebaseInitialized()) return null
        val user = auth?.currentUser ?: return null
        return try {
            val session = bootstrapAndLoadSession(user)
            _session.value = session
            startRealtimeListeners(session)
            session
        } catch (_: Exception) {
            null
        }
    }

    suspend fun signIn(email: String, password: String): Result<UserSession> {
        if (!ensureFirebaseInitialized()) {
            return Result.failure(
                IllegalStateException("Firebase is not configured. Use Offline / Demo Mode.")
            )
        }
        val cleanEmail = email.trim()
        if (cleanEmail.isEmpty() || password.isEmpty()) {
            return Result.failure(IllegalArgumentException("Email and password are required."))
        }
        return try {
            val result = auth!!.signInWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user ?: return Result.failure(IllegalStateException("Sign-in failed."))
            val session = bootstrapAndLoadSession(user)
            _session.value = session
            startRealtimeListeners(session)
            Result.success(session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun register(displayName: String, email: String, password: String): Result<UserSession> {
        if (!ensureFirebaseInitialized()) {
            return Result.failure(
                IllegalStateException("Firebase is not configured. Use Offline / Demo Mode.")
            )
        }
        val cleanEmail = email.trim()
        val cleanName = displayName.trim().ifEmpty { cleanEmail.substringBefore("@") }
        if (cleanEmail.isEmpty() || password.length < 6) {
            return Result.failure(
                IllegalArgumentException("Enter a valid email and password (at least 6 characters).")
            )
        }
        return try {
            val result = auth!!.createUserWithEmailAndPassword(cleanEmail, password).await()
            val user = result.user ?: return Result.failure(IllegalStateException("Registration failed."))
            if (cleanName.isNotEmpty()) {
                try {
                    val profileReq = UserProfileChangeRequest.Builder()
                        .setDisplayName(cleanName)
                        .build()
                    user.updateProfile(profileReq).await()
                } catch (_: Exception) {
                    // Non-fatal
                }
            }
            val session = bootstrapAndLoadSession(user, preferredName = cleanName)
            _session.value = session
            startRealtimeListeners(session)
            Result.success(session)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun bootstrapAndLoadSession(
        user: FirebaseUser,
        preferredName: String? = null
    ): UserSession {
        val firestore = db!!
        val email = user.email.orEmpty().trim()
        val displayName = preferredName?.takeIf { it.isNotBlank() }
            ?: user.displayName?.takeIf { it.isNotBlank() }
            ?: email.substringBefore("@").ifBlank { "Team Member" }
        val now = System.currentTimeMillis()

        val userDocRef = firestore.collection(COL_USERS).document(user.uid)
        val userPayload = mapOf(
            "uid" to user.uid,
            "email" to email,
            "displayName" to displayName,
            "updatedAt" to now
        )
        userDocRef.set(userPayload, SetOptions.merge()).await()

        val teamDocRef = firestore.collection(COL_TEAM_DIRECTORY).document(user.uid)
        val existingTeamSnap = teamDocRef.get().await()
        val isBootstrapSupervisor = email.equals(BOOTSTRAP_SUPERVISOR_EMAIL, ignoreCase = true)

        val resolvedRole = when {
            isBootstrapSupervisor -> UserRole.SUPERVISOR
            existingTeamSnap.exists() -> UserRole.fromString(existingTeamSnap.getString("role"))
            else -> UserRole.BUILDER
        }

        if (!existingTeamSnap.exists() ||
            (isBootstrapSupervisor && existingTeamSnap.getString("role") != UserRole.SUPERVISOR.firestoreValue)
        ) {
            val teamPayload = mapOf(
                "uid" to user.uid,
                "email" to email,
                "displayName" to displayName,
                "role" to resolvedRole.firestoreValue,
                "updatedAt" to now
            )
            teamDocRef.set(teamPayload, SetOptions.merge()).await()
        }

        return UserSession(
            uid = user.uid,
            email = email,
            displayName = displayName,
            role = resolvedRole,
            isDemo = false
        )
    }

    private fun startRealtimeListeners(session: UserSession) {
        stopRealtimeListeners()
        val firestore = db ?: return
        _isSyncing.value = true
        SiteUpdateNotificationHelper.ensureChannel(context)
        SiteUpdatesWorker.schedule(context)

        roleListener = firestore.collection(COL_TEAM_DIRECTORY)
            .document(session.uid)
            .addSnapshotListener { snap, _ ->
                if (snap != null && snap.exists()) {
                    val isBootstrap = session.email.equals(BOOTSTRAP_SUPERVISOR_EMAIL, ignoreCase = true)
                    val liveRole = if (isBootstrap) {
                        UserRole.SUPERVISOR
                    } else {
                        UserRole.fromString(snap.getString("role"))
                    }
                    val liveName = snap.getString("displayName")?.takeIf { it.isNotBlank() }
                        ?: session.displayName
                    val updated = session.copy(role = liveRole, displayName = liveName)
                    if (_session.value != updated) {
                        _session.value = updated
                        if (liveRole.canManageTeam && teamListener == null) {
                            attachTeamListener(firestore)
                        } else if (!liveRole.canManageTeam) {
                            teamListener?.remove()
                            teamListener = null
                            _teamMembers.value = emptyList()
                        }
                    }
                }
            }

        sitesListener = firestore.collection(COL_SITES)
            .orderBy("name", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val mappedSites = snap.documents.map { it.toSite() }
                    _sites.value = mappedSites
                    val activeSession = _session.value ?: session
                    val newSites = notificationSyncState.consumeNewSiteUpdates(
                        uid = activeSession.uid,
                        currentDisplayName = activeSession.displayName,
                        sites = mappedSites
                    )
                    SiteUpdateNotificationHelper.notifySiteUpdates(context, newSites)
                }
                _isSyncing.value = false
            }

        materialsListener = firestore.collection(COL_MATERIALS)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    _materials.value = snap.documents.map { doc ->
                        val rawQty = (doc.get("quantity") as? Number)?.toDouble() ?: 0.0
                        val rawMin = (doc.get("minThreshold") as? Number)?.toDouble() ?: 0.0
                        MaterialItem(
                            id = doc.id,
                            name = doc.getString("name").orEmpty(),
                            category = doc.getString("category").orEmpty(),
                            siteId = doc.getString("siteId").orEmpty(),
                            siteName = doc.getString("siteName").orEmpty(),
                            quantity = rawQty.coerceAtLeast(0.0),
                            unit = doc.getString("unit").orEmpty().ifEmpty { "Bags" },
                            minThreshold = rawMin.coerceAtLeast(0.0),
                            notes = doc.getString("notes").orEmpty(),
                            updatedByUid = doc.getString("updatedByUid").orEmpty(),
                            updatedByName = doc.getString("updatedByName").orEmpty(),
                            updatedAt = doc.getLong("updatedAt") ?: 0L
                        )
                    }
                }
                _isSyncing.value = false
            }

        if (session.role.canManageTeam) {
            attachTeamListener(firestore)
        }

        workAssignmentsListener = firestore.collection(COL_WORK_ASSIGNMENTS)
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    val mappedWork = snap.documents.map { it.toWorkAssignment() }
                    _workAssignments.value = mappedWork
                    PendingWorkWidgetStore.saveAndNotify(context, mappedWork)
                    val activeSession = _session.value ?: session
                    val newWork = notificationSyncState.consumeNewWorkUpdates(
                        uid = activeSession.uid,
                        currentDisplayName = activeSession.displayName,
                        items = mappedWork
                    )
                    SiteUpdateNotificationHelper.notifyWorkUpdates(context, newWork)
                }
                _isSyncing.value = false
            }
    }

    private fun attachTeamListener(firestore: FirebaseFirestore) {
        teamListener?.remove()
        teamListener = firestore.collection(COL_TEAM_DIRECTORY)
            .orderBy("email", Query.Direction.ASCENDING)
            .addSnapshotListener { snap, _ ->
                if (snap != null) {
                    _teamMembers.value = snap.documents.map { doc ->
                        TeamMember(
                            uid = doc.getString("uid") ?: doc.id,
                            email = doc.getString("email").orEmpty(),
                            displayName = doc.getString("displayName").orEmpty(),
                            role = UserRole.fromString(doc.getString("role")),
                            updatedAt = doc.getLong("updatedAt") ?: 0L
                        )
                    }
                }
            }
    }

    private fun stopRealtimeListeners() {
        sitesListener?.remove()
        sitesListener = null
        materialsListener?.remove()
        materialsListener = null
        workAssignmentsListener?.remove()
        workAssignmentsListener = null
        roleListener?.remove()
        roleListener = null
        teamListener?.remove()
        teamListener = null
    }

    override suspend fun adjustQuantity(material: MaterialItem, delta: Double): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canEdit) {
            return Result.failure(SecurityException("Read-only role cannot modify stock."))
        }
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))

        val current = material.safeQuantity
        val actualDelta = if (current + delta < 0.0) -current else delta
        if (actualDelta == 0.0 && delta <= 0.0) {
            return Result.success(Unit)
        }

        return try {
            val now = System.currentTimeMillis()
            firestore.collection(COL_MATERIALS)
                .document(material.id)
                .update(
                    mapOf(
                        "quantity" to FieldValue.increment(actualDelta),
                        "updatedByUid" to actor.uid,
                        "updatedByName" to actor.displayName,
                        "updatedAt" to now
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun setExactQuantity(material: MaterialItem, newQuantity: Double): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canEdit) {
            return Result.failure(SecurityException("Read-only role cannot modify stock."))
        }
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        return try {
            val now = System.currentTimeMillis()
            firestore.collection(COL_MATERIALS)
                .document(material.id)
                .update(
                    mapOf(
                        "quantity" to newQuantity.coerceAtLeast(0.0),
                        "updatedByUid" to actor.uid,
                        "updatedByName" to actor.displayName,
                        "updatedAt" to now
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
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
            return Result.failure(SecurityException("Read-only role cannot save materials."))
        }
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Material name is required."))
        }
        val site = _sites.value.firstOrNull { it.id == siteId }
            ?: return Result.failure(IllegalArgumentException("Please select a valid site."))

        val key = normalizeMaterialKey(siteId, cleanName)
        val duplicateInMemory = _materials.value.any {
            it.id != editingId && normalizeMaterialKey(it.siteId, it.name) == key
        }
        if (duplicateInMemory) {
            return Result.failure(
                IllegalStateException("'$cleanName' already exists at ${site.name}.")
            )
        }

        return try {
            val remoteSameSite = firestore.collection(COL_MATERIALS)
                .whereEqualTo("siteId", siteId)
                .get()
                .await()
            val duplicateRemote = remoteSameSite.documents.any { doc ->
                doc.id != editingId &&
                    normalizeName(doc.getString("name").orEmpty()) == normalizeName(cleanName)
            }
            if (duplicateRemote) {
                return Result.failure(
                    IllegalStateException("'$cleanName' already exists at ${site.name}.")
                )
            }

            val now = System.currentTimeMillis()
            val docRef = if (editingId != null) {
                firestore.collection(COL_MATERIALS).document(editingId)
            } else {
                firestore.collection(COL_MATERIALS).document()
            }
            val payload = mapOf(
                "id" to docRef.id,
                "name" to cleanName,
                "normalizedName" to normalizeName(cleanName),
                "category" to category,
                "siteId" to site.id,
                "siteName" to site.name,
                "quantity" to quantity.coerceAtLeast(0.0),
                "unit" to unit,
                "minThreshold" to minThreshold.coerceAtLeast(0.0),
                "notes" to notes.trim(),
                "updatedByUid" to actor.uid,
                "updatedByName" to actor.displayName,
                "updatedAt" to now
            )
            docRef.set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteMaterial(materialId: String): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canEdit) {
            return Result.failure(SecurityException("Read-only role cannot delete materials."))
        }
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        return try {
            firestore.collection(COL_MATERIALS).document(materialId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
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
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        val cleanName = name.trim()
        if (cleanName.isEmpty()) {
            return Result.failure(IllegalArgumentException("Site name is required."))
        }
        val norm = normalizeName(cleanName)
        if (_sites.value.any { it.id != editingId && it.normalizedName == norm }) {
            return Result.failure(IllegalStateException("A site named '$cleanName' already exists."))
        }

        return try {
            val now = System.currentTimeMillis()
            val docRef = if (editingId != null) {
                firestore.collection(COL_SITES).document(editingId)
            } else {
                firestore.collection(COL_SITES).document()
            }
            val payload = mutableMapOf<String, Any>(
                "id" to docRef.id,
                "name" to cleanName,
                "normalizedName" to norm,
                "location" to location.trim(),
                "notes" to notes.trim(),
                "updatedAt" to now,
                "updatedBy" to actor.displayName,
                "updatedByUid" to actor.uid
            )
            if (editingId == null) {
                payload["createdAt"] = now
            }
            docRef.set(payload, SetOptions.merge()).await()

            if (editingId != null) {
                val linked = firestore.collection(COL_MATERIALS)
                    .whereEqualTo("siteId", editingId)
                    .get()
                    .await()
                if (!linked.isEmpty) {
                    val batch = firestore.batch()
                    linked.documents.forEach { matDoc ->
                        batch.update(matDoc.reference, "siteName", cleanName)
                    }
                    batch.commit().await()
                }
                val linkedWork = firestore.collection(COL_WORK_ASSIGNMENTS)
                    .whereEqualTo("siteId", editingId)
                    .get()
                    .await()
                if (!linkedWork.isEmpty) {
                    val batch = firestore.batch()
                    linkedWork.documents.forEach { workDoc ->
                        batch.update(workDoc.reference, "siteName", cleanName)
                    }
                    batch.commit().await()
                }
            }
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteSite(siteId: String): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canEdit) {
            return Result.failure(SecurityException("Read-only role cannot delete sites."))
        }
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        return try {
            val linked = firestore.collection(COL_MATERIALS)
                .whereEqualTo("siteId", siteId)
                .get()
                .await()
            if (!linked.isEmpty) {
                return Result.failure(
                    IllegalStateException(
                        "Cannot delete site: ${linked.size()} material(s) are still linked to it."
                    )
                )
            }
            firestore.collection(COL_SITES).document(siteId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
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
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))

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

        return try {
            val now = System.currentTimeMillis()
            val docRef = if (editingId != null) {
                firestore.collection(COL_WORK_ASSIGNMENTS).document(editingId)
            } else {
                firestore.collection(COL_WORK_ASSIGNMENTS).document()
            }
            val payload = mutableMapOf<String, Any?>(
                "id" to docRef.id,
                "houseNumber" to cleanHouse,
                "agencyName" to cleanAgency,
                "title" to cleanTitle,
                "siteId" to (site?.id ?: ""),
                "siteName" to (site?.name ?: ""),
                "status" to status.firestoreValue,
                "targetDateMillis" to targetDateMillis,
                "assignedToUid" to assignedToUid.trim(),
                "assignedToName" to assignedToName.trim(),
                "notes" to notes.trim(),
                "updatedByUid" to actor.uid,
                "updatedByName" to actor.displayName,
                "updatedAt" to now
            )
            if (editingId == null) {
                payload["createdAt"] = now
            }
            docRef.set(payload, SetOptions.merge()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateWorkStatus(assignment: WorkAssignment, newStatus: WorkStatus): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        return try {
            val now = System.currentTimeMillis()
            firestore.collection(COL_WORK_ASSIGNMENTS)
                .document(assignment.id)
                .update(
                    mapOf(
                        "status" to newStatus.firestoreValue,
                        "updatedByUid" to actor.uid,
                        "updatedByName" to actor.displayName,
                        "updatedAt" to now
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteWorkAssignment(assignmentId: String): Result<Unit> {
        _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        return try {
            firestore.collection(COL_WORK_ASSIGNMENTS).document(assignmentId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateMemberRole(uid: String, newRole: UserRole): Result<Unit> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canManageTeam) {
            return Result.failure(SecurityException("Only Supervisors can manage team roles."))
        }
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        return try {
            firestore.collection(COL_TEAM_DIRECTORY)
                .document(uid)
                .update(
                    mapOf(
                        "role" to newRole.firestoreValue,
                        "updatedAt" to System.currentTimeMillis()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun importInventory(
        parsed: ImportParseResult,
        strategy: DuplicateStrategy
    ): Result<ImportSummary> {
        val actor = _session.value ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!actor.role.canEdit) {
            return Result.failure(SecurityException("Read-only role cannot import inventory."))
        }
        val firestore = db ?: return Result.failure(IllegalStateException("Firestore unavailable"))
        return try {
            val now = System.currentTimeMillis()
            val siteByNorm = _sites.value.associateBy { it.normalizedName }.toMutableMap()
            val matByKey = _materials.value.associateBy {
                normalizeMaterialKey(it.siteId, it.name)
            }.toMutableMap()

            var sitesCreated = 0
            var materialsAdded = 0
            var materialsUpdated = 0
            var duplicatesSkipped = 0

            suspend fun getOrCreateSite(name: String, location: String, notes: String): Site {
                val norm = normalizeName(name)
                siteByNorm[norm]?.let { return it }
                val docRef = firestore.collection(COL_SITES).document()
                val created = Site(
                    id = docRef.id,
                    name = name.trim(),
                    location = location.trim(),
                    notes = notes.trim(),
                    createdAt = now,
                    updatedAt = now,
                    updatedBy = actor.displayName,
                    updatedByUid = actor.uid
                )
                docRef.set(
                    mapOf(
                        "id" to created.id,
                        "name" to created.name,
                        "normalizedName" to created.normalizedName,
                        "location" to created.location,
                        "notes" to created.notes,
                        "createdAt" to created.createdAt,
                        "updatedAt" to created.updatedAt,
                        "updatedBy" to created.updatedBy,
                        "updatedByUid" to created.updatedByUid
                    )
                ).await()
                siteByNorm[norm] = created
                sitesCreated++
                return created
            }

            for (s in parsed.sites) {
                getOrCreateSite(s.name, s.location, s.notes)
            }

            for (m in parsed.materials) {
                val site = getOrCreateSite(m.siteName, m.siteLocation, "")
                val key = normalizeMaterialKey(site.id, m.name)
                val existing = matByKey[key]
                if (existing != null) {
                    if (strategy == DuplicateStrategy.SKIP) {
                        duplicatesSkipped++
                    } else {
                        val updatedPayload = mapOf(
                            "category" to m.category,
                            "quantity" to m.quantity.coerceAtLeast(0.0),
                            "unit" to m.unit,
                            "minThreshold" to m.minThreshold.coerceAtLeast(0.0),
                            "notes" to m.notes.trim(),
                            "updatedByUid" to actor.uid,
                            "updatedByName" to actor.displayName,
                            "updatedAt" to now
                        )
                        firestore.collection(COL_MATERIALS).document(existing.id)
                            .set(updatedPayload, SetOptions.merge()).await()
                        materialsUpdated++
                    }
                } else {
                    val docRef = firestore.collection(COL_MATERIALS).document()
                    val newMat = MaterialItem(
                        id = docRef.id,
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
                    docRef.set(
                        mapOf(
                            "id" to newMat.id,
                            "name" to newMat.name,
                            "normalizedName" to newMat.normalizedName,
                            "category" to newMat.category,
                            "siteId" to newMat.siteId,
                            "siteName" to newMat.siteName,
                            "quantity" to newMat.quantity,
                            "unit" to newMat.unit,
                            "minThreshold" to newMat.minThreshold,
                            "notes" to newMat.notes,
                            "updatedByUid" to newMat.updatedByUid,
                            "updatedByName" to newMat.updatedByName,
                            "updatedAt" to newMat.updatedAt
                        )
                    ).await()
                    matByKey[key] = newMat
                    materialsAdded++
                }
            }

            Result.success(
                ImportSummary(
                    sitesCreated = sitesCreated,
                    materialsAdded = materialsAdded,
                    materialsUpdated = materialsUpdated,
                    duplicatesSkipped = duplicatesSkipped,
                    errors = parsed.errors
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun signOut() {
        stopRealtimeListeners()
        SiteUpdatesWorker.cancel(context)
        PendingWorkWidgetStore.clearAndNotify(context)
        try {
            auth?.signOut()
        } catch (_: Exception) {
            // Ignore
        }
        _session.value = null
        _sites.value = emptyList()
        _materials.value = emptyList()
        _workAssignments.value = emptyList()
        _teamMembers.value = emptyList()
    }

    companion object {
        private const val COL_USERS = "users"
        private const val COL_TEAM_DIRECTORY = "teamDirectory"
        private const val COL_SITES = "sites"
        private const val COL_MATERIALS = "materials"
        private const val COL_WORK_ASSIGNMENTS = "workAssignments"
    }
}

internal fun DocumentSnapshot.toSite(): Site {
    return Site(
        id = id,
        name = getString("name").orEmpty(),
        location = getString("location").orEmpty(),
        notes = getString("notes").orEmpty(),
        createdAt = getLong("createdAt") ?: 0L,
        updatedAt = getLong("updatedAt") ?: 0L,
        updatedBy = getString("updatedBy").orEmpty(),
        updatedByUid = getString("updatedByUid").orEmpty()
    )
}

internal fun DocumentSnapshot.toWorkAssignment(): WorkAssignment {
    return WorkAssignment(
        id = id,
        houseNumber = getString("houseNumber").orEmpty(),
        agencyName = getString("agencyName").orEmpty(),
        title = getString("title").orEmpty(),
        siteId = getString("siteId").orEmpty(),
        siteName = getString("siteName").orEmpty(),
        status = WorkStatus.fromString(getString("status")),
        targetDateMillis = getLong("targetDateMillis"),
        assignedToUid = getString("assignedToUid").orEmpty(),
        assignedToName = getString("assignedToName").orEmpty(),
        notes = getString("notes").orEmpty(),
        createdAt = getLong("createdAt") ?: 0L,
        updatedByUid = getString("updatedByUid").orEmpty(),
        updatedByName = getString("updatedByName").orEmpty(),
        updatedAt = getLong("updatedAt") ?: 0L
    )
}
