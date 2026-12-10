package com.amanvilla.materialsstoke.ui

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.amanvilla.materialsstoke.MaterialsStokeApp
import com.amanvilla.materialsstoke.data.InventoryRepository
import com.amanvilla.materialsstoke.model.AgencyPeriodSummary
import com.amanvilla.materialsstoke.model.AssigneeOption
import com.amanvilla.materialsstoke.model.AttendanceSubTab
import com.amanvilla.materialsstoke.model.DailyDateSummary
import com.amanvilla.materialsstoke.model.DailyLaborEntry
import com.amanvilla.materialsstoke.model.DuplicateStrategy
import com.amanvilla.materialsstoke.model.LaborAgency
import com.amanvilla.materialsstoke.model.MainTab
import com.amanvilla.materialsstoke.model.MaterialItem
import com.amanvilla.materialsstoke.model.Site
import com.amanvilla.materialsstoke.model.SortOption
import com.amanvilla.materialsstoke.model.StatusFilter
import com.amanvilla.materialsstoke.model.StockKpi
import com.amanvilla.materialsstoke.model.StockStatus
import com.amanvilla.materialsstoke.model.TeamMember
import com.amanvilla.materialsstoke.model.ThemeMode
import com.amanvilla.materialsstoke.model.UserRole
import com.amanvilla.materialsstoke.model.UserSession
import com.amanvilla.materialsstoke.model.WORK_ASSIGNEE_ALL
import com.amanvilla.materialsstoke.model.WORK_ASSIGNEE_ME
import com.amanvilla.materialsstoke.model.WorkAssignment
import com.amanvilla.materialsstoke.model.WorkKpi
import com.amanvilla.materialsstoke.model.WorkSortOption
import com.amanvilla.materialsstoke.model.WorkStatus
import com.amanvilla.materialsstoke.model.WorkStatusFilter
import com.amanvilla.materialsstoke.model.normalizeAgencyType
import com.amanvilla.materialsstoke.model.normalizeName
import com.amanvilla.materialsstoke.util.BillingPeriod
import com.amanvilla.materialsstoke.util.CycleReportData
import com.amanvilla.materialsstoke.util.DailyReportData
import com.amanvilla.materialsstoke.util.ImportParseResult
import com.amanvilla.materialsstoke.util.JpgReportExporter
import com.amanvilla.materialsstoke.util.LunarCycleHelper
import com.amanvilla.materialsstoke.util.StockSerializer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class MaterialsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MaterialsStokeApp
    private val themePreferences = app.themePreferences
    private val firebaseRepo = app.firebaseRepository
    private val demoRepo = app.demoRepository
    private val localLaborRepo = app.localLaborRepository

    private val _useDemoMode = MutableStateFlow(false)

    private val activeRepo: StateFlow<InventoryRepository> = _useDemoMode
        .map { demo -> if (demo) demoRepo else firebaseRepo }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            firebaseRepo
        )

    val isFirebaseConfigured: Boolean
        get() = firebaseRepo.isFirebaseConfigured

    val session: StateFlow<UserSession?> = activeRepo
        .flatMapLatest { it.session }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val sites: StateFlow<List<Site>> = activeRepo
        .flatMapLatest { it.sites }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allMaterials: StateFlow<List<MaterialItem>> = activeRepo
        .flatMapLatest { it.materials }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val teamMembers: StateFlow<List<TeamMember>> = activeRepo
        .flatMapLatest { it.teamMembers }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allWorkAssignments: StateFlow<List<WorkAssignment>> = activeRepo
        .flatMapLatest { it.workAssignments }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allLaborAgencies: StateFlow<List<LaborAgency>> = localLaborRepo.laborAgencies

    val activeLaborAgencies: StateFlow<List<LaborAgency>> = allLaborAgencies
        .map { list -> list.filter { it.isActive } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val allLaborEntries: StateFlow<List<DailyLaborEntry>> = localLaborRepo.laborEntries

    val isSyncing: StateFlow<Boolean> = activeRepo
        .flatMapLatest { it.isSyncing }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode

    private val _activeTab = MutableStateFlow(MainTab.STOCK)
    val activeTab: StateFlow<MainTab> = _activeTab.asStateFlow()

    private val _selectedSiteId = MutableStateFlow<String?>(null)
    val selectedSiteId: StateFlow<String?> = _selectedSiteId.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusFilter = MutableStateFlow(StatusFilter.ALL)
    val statusFilter: StateFlow<StatusFilter> = _statusFilter.asStateFlow()

    private val _sortOption = MutableStateFlow(SortOption.RECENTLY_UPDATED)
    val sortOption: StateFlow<SortOption> = _sortOption.asStateFlow()

    private val _authLoading = MutableStateFlow(true)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _actionBusy = MutableStateFlow(false)
    val actionBusy: StateFlow<Boolean> = _actionBusy.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val filteredMaterials: StateFlow<List<MaterialItem>> = combine(
        allMaterials,
        selectedSiteId,
        searchQuery,
        statusFilter,
        sortOption
    ) { items, siteId, query, status, sort ->
        val q = query.trim().lowercase()
        val filtered = items.filter { item ->
            val matchesSite = siteId == null || item.siteId == siteId
            val matchesStatus = when (status) {
                StatusFilter.ALL -> true
                StatusFilter.IN_STOCK -> item.status == StockStatus.IN_STOCK
                StatusFilter.LOW_STOCK -> item.status == StockStatus.LOW_STOCK
                StatusFilter.OUT_OF_STOCK -> item.status == StockStatus.OUT_OF_STOCK
            }
            val matchesQuery = q.isEmpty() ||
                item.name.lowercase().contains(q) ||
                item.category.lowercase().contains(q) ||
                item.siteName.lowercase().contains(q) ||
                item.notes.lowercase().contains(q)
            matchesSite && matchesStatus && matchesQuery
        }

        when (sort) {
            SortOption.RECENTLY_UPDATED -> filtered.sortedByDescending { it.updatedAt }
            SortOption.NAME_ASC -> filtered.sortedBy { it.name.lowercase() }
            SortOption.NAME_DESC -> filtered.sortedByDescending { it.name.lowercase() }
            SortOption.QUANTITY_LOW_HIGH -> filtered.sortedBy { it.safeQuantity }
            SortOption.QUANTITY_HIGH_LOW -> filtered.sortedByDescending { it.safeQuantity }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val stockKpi: StateFlow<StockKpi> = filteredMaterials
        .map { items ->
            StockKpi(
                totalItems = items.size,
                lowStockCount = items.count { it.status == StockStatus.LOW_STOCK },
                outOfStockCount = items.count { it.status == StockStatus.OUT_OF_STOCK },
                totalUnits = items.sumOf { it.safeQuantity }
            )
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, StockKpi())

    private val _workSearchQuery = MutableStateFlow("")
    val workSearchQuery: StateFlow<String> = _workSearchQuery.asStateFlow()

    private val _workStatusFilter = MutableStateFlow(WorkStatusFilter.ALL)
    val workStatusFilter: StateFlow<WorkStatusFilter> = _workStatusFilter.asStateFlow()

    private val _workAssigneeFilter = MutableStateFlow(WORK_ASSIGNEE_ALL)
    val workAssigneeFilter: StateFlow<String> = _workAssigneeFilter.asStateFlow()

    private val _workAgencyFilter = MutableStateFlow<String?>(null)
    val workAgencyFilter: StateFlow<String?> = _workAgencyFilter.asStateFlow()

    private val _workSortOption = MutableStateFlow(WorkSortOption.RECENTLY_UPDATED)
    val workSortOption: StateFlow<WorkSortOption> = _workSortOption.asStateFlow()

    val availableAssignees: StateFlow<List<AssigneeOption>> = combine(
        session,
        teamMembers,
        allWorkAssignments
    ) { currentSession, members, works ->
        val byKey = linkedMapOf<String, AssigneeOption>()
        fun addOption(uid: String, name: String, roleLabel: String) {
            val cleanName = name.trim()
            if (cleanName.isEmpty()) return
            val key = normalizeName(cleanName)
            val existing = byKey[key]
            if (existing == null || (existing.uid.isBlank() && uid.isNotBlank())) {
                byKey[key] = AssigneeOption(
                    uid = uid.ifBlank { existing?.uid.orEmpty() },
                    name = cleanName,
                    roleLabel = roleLabel.ifBlank { existing?.roleLabel.orEmpty() }
                )
            }
        }
        if (currentSession != null) {
            addOption(currentSession.uid, currentSession.displayName, currentSession.role.label)
        }
        members.forEach { m ->
            addOption(m.uid, m.displayName.ifBlank { m.email.substringBefore("@") }, m.role.label)
        }
        works.forEach { w ->
            addOption(w.assignedToUid, w.assignedToName, "")
        }
        byKey.values.sortedBy { it.name.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val availableAgencies: StateFlow<List<String>> = allWorkAssignments
        .map { works ->
            works.map { it.agencyName.trim() }
                .filter { it.isNotEmpty() }
                .distinctBy { normalizeName(it) }
                .sortedBy { it.lowercase() }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private data class WorkFilterParams(
        val query: String,
        val status: WorkStatusFilter,
        val assigneeKey: String,
        val agency: String?,
        val sort: WorkSortOption
    )

    private val workFilterParams = combine(
        workSearchQuery,
        workStatusFilter,
        workAssigneeFilter,
        workAgencyFilter,
        workSortOption
    ) { query, status, assigneeKey, agency, sort ->
        WorkFilterParams(query, status, assigneeKey, agency, sort)
    }

    val filteredWorkAssignments: StateFlow<List<WorkAssignment>> = combine(
        allWorkAssignments,
        session,
        workFilterParams
    ) { works, currentSession, params ->
        val q = params.query.trim().lowercase()
        val normAgencyFilter = params.agency?.let { normalizeName(it) }
        val filtered = works.filter { work ->
            val matchesStatus = when (params.status) {
                WorkStatusFilter.ALL -> true
                WorkStatusFilter.PENDING -> work.status == WorkStatus.PENDING
                WorkStatusFilter.IN_PROGRESS -> work.status == WorkStatus.IN_PROGRESS
                WorkStatusFilter.DONE -> work.status == WorkStatus.DONE
            }
            val matchesAssignee = when (params.assigneeKey) {
                WORK_ASSIGNEE_ALL -> true
                WORK_ASSIGNEE_ME -> currentSession != null && (
                    (work.assignedToUid.isNotBlank() && work.assignedToUid == currentSession.uid) ||
                        normalizeName(work.assignedToName) == normalizeName(currentSession.displayName)
                    )
                else -> normalizeName(work.assignedToName) == params.assigneeKey ||
                    (work.assignedToUid.isNotBlank() && work.assignedToUid == params.assigneeKey)
            }
            val matchesAgency = normAgencyFilter == null ||
                normalizeName(work.agencyName) == normAgencyFilter
            val matchesQuery = q.isEmpty() ||
                work.houseNumber.lowercase().contains(q) ||
                work.agencyName.lowercase().contains(q) ||
                work.title.lowercase().contains(q) ||
                work.assignedToName.lowercase().contains(q) ||
                work.siteName.lowercase().contains(q) ||
                work.notes.lowercase().contains(q)
            matchesStatus && matchesAssignee && matchesAgency && matchesQuery
        }

        when (params.sort) {
            WorkSortOption.RECENTLY_UPDATED -> filtered.sortedByDescending { it.updatedAt }
            WorkSortOption.TARGET_DATE_SOONEST -> filtered.sortedWith(
                compareBy<WorkAssignment> { it.targetDateMillis == null || it.targetDateMillis <= 0L }
                    .thenBy { it.targetDateMillis ?: Long.MAX_VALUE }
                    .thenByDescending { it.updatedAt }
            )
            WorkSortOption.HOUSE_ASC -> filtered.sortedBy { it.houseNumber.lowercase() }
            WorkSortOption.AGENCY_ASC -> filtered.sortedBy { it.agencyName.lowercase() }
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val workKpi: StateFlow<WorkKpi> = filteredWorkAssignments
        .map { works ->
            WorkKpi(
                totalCount = works.size,
                pendingCount = works.count { it.status == WorkStatus.PENDING },
                inProgressCount = works.count { it.status == WorkStatus.IN_PROGRESS },
                doneCount = works.count { it.status == WorkStatus.DONE }
            )
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, WorkKpi())

    private val _attendanceSubTab = MutableStateFlow(AttendanceSubTab.DAILY_LOG)
    val attendanceSubTab: StateFlow<AttendanceSubTab> = _attendanceSubTab.asStateFlow()

    private val _selectedAttendanceDate = MutableStateFlow(LunarCycleHelper.getTodayIsoString())
    val selectedAttendanceDate: StateFlow<String> = _selectedAttendanceDate.asStateFlow()

    private val _selectedBillingPeriod = MutableStateFlow(LunarCycleHelper.getCycleForDate())
    val selectedBillingPeriod: StateFlow<BillingPeriod> = _selectedBillingPeriod.asStateFlow()

    val dailyLaborEntries: StateFlow<List<DailyLaborEntry>> = combine(
        allLaborEntries,
        selectedAttendanceDate
    ) { entries, date ->
        entries.filter { it.date == date }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val cycleSummaries: StateFlow<List<AgencyPeriodSummary>> = combine(
        allLaborEntries,
        selectedBillingPeriod
    ) { entries, period ->
        entries
            .filter { it.date in period.startDate..period.endDate && it.totalWorkers > 0 }
            .groupBy { it.agencyId }
            .map { (agencyId, group) ->
                val latest = group.maxByOrNull { it.updatedAt } ?: group.first()
                AgencyPeriodSummary(
                    agencyId = agencyId,
                    agencyName = latest.agencyName,
                    agencyType = latest.agencyType,
                    totalKarigar = group.sumOf { it.totalKarigar },
                    totalMajur = group.sumOf { it.totalMajur },
                    totalWorkers = group.sumOf { it.totalWorkers },
                    daysPresent = group.map { it.date }.distinct().size,
                    saliyaKarigar = group.sumOf { it.saliyaKarigarCount },
                    saliyaMajur = group.sumOf { it.saliyaMajurCount },
                    sentingKarigar = group.sumOf { it.sentingKarigarCount },
                    sentingMajur = group.sumOf { it.sentingMajurCount },
                    generalKarigar = group.sumOf { it.karigarCount },
                    generalMajur = group.sumOf { it.majurCount },
                    epoxyCount = group.sumOf { it.epoxyCount },
                    waterproofingCount = group.sumOf { it.waterproofingCount }
                )
            }
            .sortedByDescending { it.totalWorkers }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val cycleDailySummaries: StateFlow<List<DailyDateSummary>> = combine(
        allLaborEntries,
        selectedBillingPeriod
    ) { entries, period ->
        entries
            .filter { it.date in period.startDate..period.endDate && it.totalWorkers > 0 }
            .groupBy { it.date }
            .map { (date, group) ->
                DailyDateSummary(
                    date = date,
                    totalKarigar = group.sumOf { it.totalKarigar },
                    totalMajur = group.sumOf { it.totalMajur },
                    totalWorkers = group.sumOf { it.totalWorkers },
                    agencyCount = group.map { it.agencyId }.distinct().size
                )
            }
            .sortedBy { it.date }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    init {
        viewModelScope.launch {
            _authLoading.value = true
            firebaseRepo.restoreSessionIfSignedIn()
            _authLoading.value = false
        }
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun signInWithEmail(email: String, password: String) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            _useDemoMode.value = false
            val res = firebaseRepo.signIn(email, password)
            res.onFailure { e ->
                _authError.value = e.localizedMessage ?: "Unable to sign in."
            }
            _authLoading.value = false
        }
    }

    fun registerWithEmail(displayName: String, email: String, password: String) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            _useDemoMode.value = false
            val res = firebaseRepo.register(displayName, email, password)
            res.onFailure { e ->
                _authError.value = e.localizedMessage ?: "Registration failed."
            }
            _authLoading.value = false
        }
    }

    fun continueInDemoMode(role: UserRole = UserRole.SUPERVISOR) {
        _authError.value = null
        _useDemoMode.value = true
        demoRepo.startDemoSession(role)
        _selectedSiteId.value = null
        _activeTab.value = MainTab.STOCK
        emitMessage("Demo Mode active (${role.label} access)")
    }

    fun signOut() {
        activeRepo.value.signOut()
        _useDemoMode.value = false
        _selectedSiteId.value = null
        _searchQuery.value = ""
        _statusFilter.value = StatusFilter.ALL
        _workSearchQuery.value = ""
        _workStatusFilter.value = WorkStatusFilter.ALL
        _workAssigneeFilter.value = WORK_ASSIGNEE_ALL
        _workAgencyFilter.value = null
        _attendanceSubTab.value = AttendanceSubTab.DAILY_LOG
        _activeTab.value = MainTab.STOCK
    }

    fun setActiveTab(tab: MainTab) {
        _activeTab.value = tab
    }

    fun setSelectedSiteId(siteId: String?) {
        _selectedSiteId.value = siteId
    }

    fun openSiteOnStockBoard(siteId: String) {
        _selectedSiteId.value = siteId
        _activeTab.value = MainTab.STOCK
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setStatusFilter(filter: StatusFilter) {
        _statusFilter.value = filter
    }

    fun setSortOption(option: SortOption) {
        _sortOption.value = option
    }

    fun setWorkSearchQuery(query: String) {
        _workSearchQuery.value = query
    }

    fun setWorkStatusFilter(filter: WorkStatusFilter) {
        _workStatusFilter.value = filter
    }

    fun setWorkAssigneeFilter(assigneeKey: String) {
        _workAssigneeFilter.value = assigneeKey
    }

    fun setWorkAgencyFilter(agency: String?) {
        _workAgencyFilter.value = agency
    }

    fun setWorkSortOption(option: WorkSortOption) {
        _workSortOption.value = option
    }

    fun setThemeMode(mode: ThemeMode) {
        themePreferences.setThemeMode(mode)
    }

    fun adjustQuantity(material: MaterialItem, delta: Double) {
        viewModelScope.launch {
            val res = activeRepo.value.adjustQuantity(material, delta)
            res.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Failed to adjust quantity.")
            }
        }
    }

    fun setExactQuantity(material: MaterialItem, newQuantity: Double) {
        viewModelScope.launch {
            val res = activeRepo.value.setExactQuantity(material, newQuantity)
            res.onSuccess {
                emitMessage("${material.name} updated.")
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Failed to update quantity.")
            }
        }
    }

    fun saveMaterial(
        editingId: String?,
        name: String,
        category: String,
        siteId: String,
        quantity: Double,
        unit: String,
        minThreshold: Double,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = activeRepo.value.saveMaterial(
                editingId = editingId,
                name = name,
                category = category,
                siteId = siteId,
                quantity = quantity,
                unit = unit,
                minThreshold = minThreshold,
                notes = notes
            )
            _actionBusy.value = false
            res.onSuccess {
                emitMessage(if (editingId == null) "Material added." else "Material updated.")
                onSuccess()
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Could not save material.")
            }
        }
    }

    fun deleteMaterial(material: MaterialItem) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = activeRepo.value.deleteMaterial(material.id)
            _actionBusy.value = false
            res.onSuccess {
                emitMessage("Deleted ${material.name}.")
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Could not delete material.")
            }
        }
    }

    fun saveSite(
        editingId: String?,
        name: String,
        location: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = activeRepo.value.saveSite(
                editingId = editingId,
                name = name,
                location = location,
                notes = notes
            )
            _actionBusy.value = false
            res.onSuccess {
                emitMessage(if (editingId == null) "Site created." else "Site updated.")
                onSuccess()
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Could not save site.")
            }
        }
    }

    fun deleteSite(site: Site) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = activeRepo.value.deleteSite(site.id)
            _actionBusy.value = false
            res.onSuccess {
                if (_selectedSiteId.value == site.id) {
                    _selectedSiteId.value = null
                }
                emitMessage("Deleted site ${site.name}.")
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Cannot delete site.")
            }
        }
    }

    fun saveWorkAssignment(
        editingId: String?,
        houseNumber: String,
        agencyName: String,
        title: String,
        siteId: String,
        status: WorkStatus,
        targetDateMillis: Long?,
        assignedToUid: String,
        assignedToName: String,
        notes: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = activeRepo.value.saveWorkAssignment(
                editingId = editingId,
                houseNumber = houseNumber,
                agencyName = agencyName,
                title = title,
                siteId = siteId,
                status = status,
                targetDateMillis = targetDateMillis,
                assignedToUid = assignedToUid,
                assignedToName = assignedToName,
                notes = notes
            )
            _actionBusy.value = false
            res.onSuccess {
                emitMessage(if (editingId == null) "Work assigned." else "Work assignment updated.")
                onSuccess()
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Could not save work assignment.")
            }
        }
    }

    fun updateWorkStatus(assignment: WorkAssignment, newStatus: WorkStatus) {
        if (assignment.status == newStatus) return
        viewModelScope.launch {
            val res = activeRepo.value.updateWorkStatus(assignment, newStatus)
            res.onSuccess {
                emitMessage("${assignment.houseNumber}: ${newStatus.label}")
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Failed to update status.")
            }
        }
    }

    fun deleteWorkAssignment(assignment: WorkAssignment) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = activeRepo.value.deleteWorkAssignment(assignment.id)
            _actionBusy.value = false
            res.onSuccess {
                emitMessage("Deleted work for ${assignment.houseNumber}.")
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Could not delete work assignment.")
            }
        }
    }

    // --- Attendance & Agency Labor Tracking ---

    private fun currentProjectDisplayName(): String {
        return sites.value.firstOrNull()?.name?.ifBlank { "Amanvilla" } ?: "Amanvilla"
    }

    fun setAttendanceSubTab(subTab: AttendanceSubTab) {
        _attendanceSubTab.value = subTab
    }

    fun setSelectedAttendanceDate(date: String) {
        _selectedAttendanceDate.value = date
    }

    fun setBillingPeriod(period: BillingPeriod) {
        _selectedBillingPeriod.value = period
    }

    fun setCustomBillingPeriod(startDate: String, endDate: String) {
        val startDisplay = LunarCycleHelper.formatDateForDisplay(startDate)
        val endDisplay = LunarCycleHelper.formatDateForDisplay(endDate)
        _selectedBillingPeriod.value = BillingPeriod(
            id = "custom_${startDate}_$endDate",
            title = "Custom Billing Range",
            subtitle = "$startDisplay – $endDisplay",
            startDate = startDate,
            endDate = endDate,
            isLunar = false
        )
    }

    fun saveLaborEntry(
        agencyId: String,
        agencyName: String,
        agencyType: String = "",
        karigarCount: Int = 0,
        majurCount: Int = 0,
        saliyaKarigarCount: Int = 0,
        saliyaMajurCount: Int = 0,
        sentingKarigarCount: Int = 0,
        sentingMajurCount: Int = 0,
        epoxyCount: Int = 0,
        waterproofingCount: Int = 0,
        locationOrTask: String = "",
        remarks: String = ""
    ) {
        viewModelScope.launch {
            val date = _selectedAttendanceDate.value
            val existing = dailyLaborEntries.value.firstOrNull { it.agencyId == agencyId }
            val entry = DailyLaborEntry(
                id = existing?.id ?: "${date}__${agencyId}",
                date = date,
                agencyId = agencyId,
                agencyName = agencyName,
                agencyType = normalizeAgencyType(agencyType.ifEmpty { existing?.agencyType ?: "" }),
                karigarCount = karigarCount,
                majurCount = majurCount,
                saliyaKarigarCount = saliyaKarigarCount,
                saliyaMajurCount = saliyaMajurCount,
                sentingKarigarCount = sentingKarigarCount,
                sentingMajurCount = sentingMajurCount,
                epoxyCount = epoxyCount,
                waterproofingCount = waterproofingCount,
                locationOrTask = if (locationOrTask.isNotBlank()) locationOrTask else existing?.locationOrTask.orEmpty(),
                remarks = if (remarks.isNotBlank()) remarks else existing?.remarks.orEmpty()
            )
            localLaborRepo.saveLaborEntry(entry).onFailure { e ->
                emitMessage(e.localizedMessage ?: "Failed to save attendance.")
            }
        }
    }

    fun quickIncrementWorker(entry: DailyLaborEntry, craftType: String) {
        viewModelScope.launch {
            val updated = when (craftType) {
                "karigar" -> entry.copy(karigarCount = entry.karigarCount + 1)
                "majur" -> entry.copy(majurCount = entry.majurCount + 1)
                "saliyaKarigar" -> entry.copy(saliyaKarigarCount = entry.saliyaKarigarCount + 1)
                "saliyaMajur" -> entry.copy(saliyaMajurCount = entry.saliyaMajurCount + 1)
                "sentingKarigar" -> entry.copy(sentingKarigarCount = entry.sentingKarigarCount + 1)
                "sentingMajur" -> entry.copy(sentingMajurCount = entry.sentingMajurCount + 1)
                "epoxy" -> entry.copy(epoxyCount = entry.epoxyCount + 1)
                "waterproofing" -> entry.copy(waterproofingCount = entry.waterproofingCount + 1)
                else -> entry
            }
            localLaborRepo.saveLaborEntry(updated).onFailure { e ->
                emitMessage(e.localizedMessage ?: "Failed to update count.")
            }
        }
    }

    fun saveBulkLaborEntries(entries: List<DailyLaborEntry>) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = localLaborRepo.saveBulkLaborEntries(entries)
            _actionBusy.value = false
            res.onSuccess {
                emitMessage("Saved daily attendance sheet.")
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Failed to save bulk attendance.")
            }
        }
    }

    fun deleteLaborEntry(entry: DailyLaborEntry) {
        viewModelScope.launch {
            val idToDelete = entry.id.ifBlank { "${entry.date}__${entry.agencyId}" }
            localLaborRepo.deleteLaborEntry(idToDelete).onFailure { e ->
                emitMessage(e.localizedMessage ?: "Failed to delete entry.")
            }
        }
    }

    fun addLaborAgency(
        name: String,
        agencyType: String,
        trade: String = "",
        contactPerson: String = "",
        phone: String = "",
        hasSubTypes: Boolean = false,
        isEpoxyWaterproofing: Boolean = false,
        isOnlyKarigar: Boolean = false
    ) {
        viewModelScope.launch {
            localLaborRepo.addLaborAgency(
                name = name,
                agencyType = agencyType,
                trade = trade,
                contactPerson = contactPerson,
                phone = phone,
                hasSubTypes = hasSubTypes,
                isEpoxyWaterproofing = isEpoxyWaterproofing,
                isOnlyKarigar = isOnlyKarigar
            ).onSuccess {
                emitMessage("Agency '$name' added.")
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Failed to add agency.")
            }
        }
    }

    fun updateLaborAgency(agency: LaborAgency) {
        viewModelScope.launch {
            localLaborRepo.updateLaborAgency(agency).onSuccess {
                emitMessage("Updated ${agency.name}.")
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Failed to update agency.")
            }
        }
    }

    fun toggleLaborAgencyActive(agency: LaborAgency) {
        viewModelScope.launch {
            localLaborRepo.updateLaborAgency(agency.copy(isActive = !agency.isActive)).onFailure { e ->
                emitMessage(e.localizedMessage ?: "Failed to update agency status.")
            }
        }
    }

    fun deleteLaborAgency(agency: LaborAgency) {
        viewModelScope.launch {
            localLaborRepo.deleteLaborAgency(agency.id).onSuccess {
                emitMessage("Deleted ${agency.name}.")
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Failed to delete agency.")
            }
        }
    }

    fun resetLaborAgenciesToDefault() {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = localLaborRepo.resetLaborAgenciesToDefault()
            _actionBusy.value = false
            res.onSuccess {
                emitMessage("Agencies reset to standard Amanvilla agency list.")
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Failed to reset agencies.")
            }
        }
    }

    fun getCompleteDailyEntries(): List<DailyLaborEntry> {
        return JpgReportExporter.buildCompleteDailyEntries(
            agencies = activeLaborAgencies.value,
            existingEntries = dailyLaborEntries.value,
            date = _selectedAttendanceDate.value
        )
    }

    fun getCompleteCycleSummaries(): List<AgencyPeriodSummary> {
        return JpgReportExporter.buildCompleteCycleSummaries(
            agencies = activeLaborAgencies.value,
            existingSummaries = cycleSummaries.value
        )
    }

    suspend fun exportDailyReportBitmap(): Bitmap = withContext(Dispatchers.Default) {
        val completeEntries = getCompleteDailyEntries().filter { it.totalWorkers > 0 }
        val data = DailyReportData(
            siteName = currentProjectDisplayName(),
            date = _selectedAttendanceDate.value,
            entries = completeEntries
        )
        JpgReportExporter.generateDailyReportBitmap(data)
    }

    suspend fun exportCycleReportBitmap(): Bitmap = withContext(Dispatchers.Default) {
        val completeSummaries = getCompleteCycleSummaries().filter { it.totalWorkers > 0 }
        val period = _selectedBillingPeriod.value
        val data = CycleReportData(
            siteName = currentProjectDisplayName(),
            cycleTitle = period.title,
            dateRange = "${LunarCycleHelper.formatDateForDisplay(period.startDate)} to ${LunarCycleHelper.formatDateForDisplay(period.endDate)}",
            summaries = completeSummaries,
            totalDays = cycleDailySummaries.value.size
        )
        JpgReportExporter.generateCycleReportBitmap(data)
    }

    fun shareDailyReport(context: Context) {
        viewModelScope.launch {
            val bitmap = exportDailyReportBitmap()
            val dateStr = _selectedAttendanceDate.value
            val fileName = "Daily_Labor_Report_$dateStr"
            val uri = JpgReportExporter.saveBitmapToCache(context, bitmap, fileName)
            if (uri != null) {
                JpgReportExporter.shareReport(
                    context,
                    uri,
                    "Daily Site Labor Report ($dateStr) - ${currentProjectDisplayName()}"
                )
            } else {
                emitMessage("Failed to generate report image for sharing.")
            }
        }
    }

    fun shareDailyReportWhatsAppText(context: Context) {
        val activeEntries = getCompleteDailyEntries().filter { it.totalWorkers > 0 }
        val data = DailyReportData(
            siteName = currentProjectDisplayName(),
            date = _selectedAttendanceDate.value,
            entries = activeEntries
        )
        val text = JpgReportExporter.generateDailyReportWhatsAppText(data)
        JpgReportExporter.shareTextToWhatsApp(
            context,
            text,
            "Daily Site Labor Report - ${currentProjectDisplayName()}"
        )
    }

    fun copyDailyReportWhatsAppText(context: Context) {
        val activeEntries = getCompleteDailyEntries().filter { it.totalWorkers > 0 }
        val data = DailyReportData(
            siteName = currentProjectDisplayName(),
            date = _selectedAttendanceDate.value,
            entries = activeEntries
        )
        val text = JpgReportExporter.generateDailyReportWhatsAppText(data)
        JpgReportExporter.copyToClipboard(context, text, "Daily Site Report")
        emitMessage("Daily report text copied to clipboard for WhatsApp!")
    }

    fun shareCycleReport(context: Context) {
        viewModelScope.launch {
            val bitmap = exportCycleReportBitmap()
            val period = _selectedBillingPeriod.value
            val fileName = "Cycle_Labor_Report_${period.startDate}_to_${period.endDate}"
            val uri = JpgReportExporter.saveBitmapToCache(context, bitmap, fileName)
            if (uri != null) {
                JpgReportExporter.shareReport(
                    context,
                    uri,
                    "Site Labor Cycle Report (${period.title}) - ${currentProjectDisplayName()}"
                )
            } else {
                emitMessage("Failed to generate report image for sharing.")
            }
        }
    }

    fun shareCycleReportWhatsAppText(context: Context) {
        val period = _selectedBillingPeriod.value
        val activeSummaries = getCompleteCycleSummaries().filter { it.totalWorkers > 0 }
        val data = CycleReportData(
            siteName = currentProjectDisplayName(),
            cycleTitle = period.title,
            dateRange = "${LunarCycleHelper.formatDateForDisplay(period.startDate)} to ${LunarCycleHelper.formatDateForDisplay(period.endDate)}",
            summaries = activeSummaries,
            totalDays = cycleDailySummaries.value.size
        )
        val text = JpgReportExporter.generateCycleReportWhatsAppText(data)
        JpgReportExporter.shareTextToWhatsApp(
            context,
            text,
            "Cycle Labor Report - ${currentProjectDisplayName()}"
        )
    }

    fun copyCycleReportWhatsAppText(context: Context) {
        val period = _selectedBillingPeriod.value
        val activeSummaries = getCompleteCycleSummaries().filter { it.totalWorkers > 0 }
        val data = CycleReportData(
            siteName = currentProjectDisplayName(),
            cycleTitle = period.title,
            dateRange = "${LunarCycleHelper.formatDateForDisplay(period.startDate)} to ${LunarCycleHelper.formatDateForDisplay(period.endDate)}",
            summaries = activeSummaries,
            totalDays = cycleDailySummaries.value.size
        )
        val text = JpgReportExporter.generateCycleReportWhatsAppText(data)
        JpgReportExporter.copyToClipboard(context, text, "Cycle Site Report")
        emitMessage("Cycle report text copied to clipboard for WhatsApp!")
    }

    fun saveDailyReportToGallery(context: Context) {
        viewModelScope.launch {
            val bitmap = exportDailyReportBitmap()
            val dateStr = _selectedAttendanceDate.value
            val title = "SiteLabor_Daily_$dateStr"
            val success = JpgReportExporter.saveBitmapToGallery(context, bitmap, title)
            emitMessage(
                if (success) "Daily report JPG saved to Pictures/SiteReports!"
                else "Failed to save JPG to gallery."
            )
        }
    }

    fun saveCycleReportToGallery(context: Context) {
        viewModelScope.launch {
            val bitmap = exportCycleReportBitmap()
            val period = _selectedBillingPeriod.value
            val title = "SiteLabor_Cycle_${period.startDate}"
            val success = JpgReportExporter.saveBitmapToGallery(context, bitmap, title)
            emitMessage(
                if (success) "Cycle report JPG saved to Pictures/SiteReports!"
                else "Failed to save JPG to gallery."
            )
        }
    }

    fun updateMemberRole(member: TeamMember, newRole: UserRole) {
        viewModelScope.launch {
            val res = activeRepo.value.updateMemberRole(member.uid, newRole)
            res.onSuccess {
                emitMessage("${member.displayName.ifBlank { member.email }} is now ${newRole.label}.")
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Failed to update role.")
            }
        }
    }

    fun buildCsvExport(): String {
        return StockSerializer.exportToCsv(sites.value, allMaterials.value)
    }

    fun buildJsonExport(): String {
        return StockSerializer.exportToJson(sites.value, allMaterials.value)
    }

    fun importInventory(
        parsed: ImportParseResult,
        strategy: DuplicateStrategy,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _actionBusy.value = true
            val res = activeRepo.value.importInventory(parsed, strategy)
            _actionBusy.value = false
            res.onSuccess { summary ->
                val msg = buildString {
                    append("Import done: +${summary.materialsAdded} added")
                    if (summary.materialsUpdated > 0) append(", ${summary.materialsUpdated} updated")
                    if (summary.duplicatesSkipped > 0) append(", ${summary.duplicatesSkipped} skipped")
                    if (summary.sitesCreated > 0) append(", +${summary.sitesCreated} sites")
                }
                emitMessage(msg)
                onComplete()
            }.onFailure { e ->
                emitMessage(e.localizedMessage ?: "Import failed.")
            }
        }
    }

    fun showMessage(message: String) {
        emitMessage(message)
    }

    private fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }
}
