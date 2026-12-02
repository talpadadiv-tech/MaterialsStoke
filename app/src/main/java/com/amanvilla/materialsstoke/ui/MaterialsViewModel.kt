package com.amanvilla.materialsstoke.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.amanvilla.materialsstoke.MaterialsStokeApp
import com.amanvilla.materialsstoke.data.InventoryRepository
import com.amanvilla.materialsstoke.model.DuplicateStrategy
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
import com.amanvilla.materialsstoke.util.ImportParseResult
import com.amanvilla.materialsstoke.util.StockSerializer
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

@OptIn(ExperimentalCoroutinesApi::class)
class MaterialsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as MaterialsStokeApp
    private val themePreferences = app.themePreferences
    private val firebaseRepo = app.firebaseRepository
    private val demoRepo = app.demoRepository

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
