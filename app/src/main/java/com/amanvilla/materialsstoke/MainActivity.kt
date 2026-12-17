package com.amanvilla.materialsstoke

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.amanvilla.materialsstoke.data.NotificationSyncState
import com.amanvilla.materialsstoke.model.DailyLaborEntry
import com.amanvilla.materialsstoke.model.MainTab
import com.amanvilla.materialsstoke.ui.MaterialsViewModel
import com.amanvilla.materialsstoke.ui.components.RoleBadge
import com.amanvilla.materialsstoke.ui.screens.AuthScreen
import com.amanvilla.materialsstoke.ui.screens.StockBoardScreen
import com.amanvilla.materialsstoke.ui.screens.WorkScreen
import com.amanvilla.materialsstoke.ui.screens.WorkspaceScreen
import com.amanvilla.materialsstoke.ui.screens.attendance.AgencyEntryScreen
import com.amanvilla.materialsstoke.ui.screens.attendance.AttendanceScreen
import com.amanvilla.materialsstoke.ui.screens.attendance.BulkDailyEntryScreen
import com.amanvilla.materialsstoke.ui.theme.MaterialsStokeTheme
import com.amanvilla.materialsstoke.util.SiteUpdateNotificationHelper
import com.amanvilla.materialsstoke.util.WhatsAppShareHelper
import com.amanvilla.materialsstoke.widget.PendingWorkWidgetProvider

class MainActivity : ComponentActivity() {
    private var pendingOpenTab by mutableStateOf<MainTab?>(null)
    private var pendingOpenAddWork by mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingOpenTab = extractTab(intent)
        pendingOpenAddWork = extractOpenAddWork(intent)
        enableEdgeToEdge()
        setContent {
            MaterialsStokeRoot(
                pendingOpenTab = pendingOpenTab,
                pendingOpenAddWork = pendingOpenAddWork,
                onConsumedOpenTab = { pendingOpenTab = null },
                onConsumedOpenAddWork = { pendingOpenAddWork = false }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingOpenTab = extractTab(intent)
        pendingOpenAddWork = extractOpenAddWork(intent)
    }

    private fun extractTab(intent: Intent?): MainTab? {
        val raw = intent?.getStringExtra(SiteUpdateNotificationHelper.EXTRA_OPEN_TAB) ?: return null
        return MainTab.entries.firstOrNull { it.name == raw }
    }

    private fun extractOpenAddWork(intent: Intent?): Boolean {
        return intent?.getBooleanExtra(PendingWorkWidgetProvider.EXTRA_OPEN_ADD_WORK, false) == true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialsStokeRoot(
    pendingOpenTab: MainTab? = null,
    pendingOpenAddWork: Boolean = false,
    onConsumedOpenTab: () -> Unit = {},
    onConsumedOpenAddWork: () -> Unit = {},
    viewModel: MaterialsViewModel = viewModel()
) {
    val context = LocalContext.current
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val session by viewModel.session.collectAsStateWithLifecycle()
    val authLoading by viewModel.authLoading.collectAsStateWithLifecycle()
    val authError by viewModel.authError.collectAsStateWithLifecycle()
    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()

    val sites by viewModel.sites.collectAsStateWithLifecycle()
    val allMaterials by viewModel.allMaterials.collectAsStateWithLifecycle()
    val filteredMaterials by viewModel.filteredMaterials.collectAsStateWithLifecycle()
    val kpi by viewModel.stockKpi.collectAsStateWithLifecycle()
    val teamMembers by viewModel.teamMembers.collectAsStateWithLifecycle()

    val selectedSiteId by viewModel.selectedSiteId.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val statusFilter by viewModel.statusFilter.collectAsStateWithLifecycle()
    val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()

    val filteredWorkAssignments by viewModel.filteredWorkAssignments.collectAsStateWithLifecycle()
    val workKpi by viewModel.workKpi.collectAsStateWithLifecycle()
    val availableAssignees by viewModel.availableAssignees.collectAsStateWithLifecycle()
    val availableAgencies by viewModel.availableAgencies.collectAsStateWithLifecycle()
    val workSearchQuery by viewModel.workSearchQuery.collectAsStateWithLifecycle()
    val workStatusFilter by viewModel.workStatusFilter.collectAsStateWithLifecycle()
    val workAssigneeFilter by viewModel.workAssigneeFilter.collectAsStateWithLifecycle()
    val workAgencyFilter by viewModel.workAgencyFilter.collectAsStateWithLifecycle()
    val workSortOption by viewModel.workSortOption.collectAsStateWithLifecycle()

    val attendanceSubTab by viewModel.attendanceSubTab.collectAsStateWithLifecycle()
    val selectedAttendanceDate by viewModel.selectedAttendanceDate.collectAsStateWithLifecycle()
    val dailyLaborEntries by viewModel.dailyLaborEntries.collectAsStateWithLifecycle()
    val allLaborAgencies by viewModel.allLaborAgencies.collectAsStateWithLifecycle()
    val activeLaborAgencies by viewModel.activeLaborAgencies.collectAsStateWithLifecycle()
    val selectedBillingPeriod by viewModel.selectedBillingPeriod.collectAsStateWithLifecycle()
    val cycleSummaries by viewModel.cycleSummaries.collectAsStateWithLifecycle()
    val cycleDailySummaries by viewModel.cycleDailySummaries.collectAsStateWithLifecycle()

    val isSyncing by viewModel.isSyncing.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val notificationSyncState = remember(context) { NotificationSyncState(context) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            SiteUpdateNotificationHelper.ensureChannel(context)
        }
    }
    var showAddMaterialDialog by remember { mutableStateOf(false) }
    var showAddWorkDialog by remember { mutableStateOf(false) }
    var isFastSheetOpen by rememberSaveable { mutableStateOf(false) }
    var showAgencyEntrySheet by remember { mutableStateOf(false) }
    var agencyEntryToEdit by remember { mutableStateOf<DailyLaborEntry?>(null) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(session, pendingOpenTab, pendingOpenAddWork) {
        if (session != null) {
            if (pendingOpenTab != null) {
                viewModel.setActiveTab(pendingOpenTab)
                onConsumedOpenTab()
            }
            if (pendingOpenAddWork) {
                viewModel.setActiveTab(MainTab.WORK)
                showAddWorkDialog = true
                onConsumedOpenAddWork()
            }
        }
    }

    LaunchedEffect(session?.uid, session?.isDemo) {
        val active = session
        if (active != null && !active.isDemo && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted && !notificationSyncState.hasAskedNotificationPermission()) {
                notificationSyncState.markNotificationPermissionAsked()
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    MaterialsStokeTheme(themeMode = themeMode) {
        val currentSession = session

        if (currentSession == null) {
            if (authLoading && viewModel.isFirebaseConfigured) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator()
                        Text(
                            text = "Loading Materials Stoke...",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                AuthScreen(
                    isFirebaseConfigured = viewModel.isFirebaseConfigured,
                    isLoading = authLoading,
                    authError = authError,
                    onClearError = viewModel::clearAuthError,
                    onSignIn = viewModel::signInWithEmail,
                    onRegister = viewModel::registerWithEmail,
                    onContinueDemo = { role -> viewModel.continueInDemoMode(role) }
                )
            }
        } else {
            val canEdit = currentSession.role.canEdit

            Box(modifier = Modifier.fillMaxSize()) {
                Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            titleContentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        title = {
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "Materials Stoke",
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(14.dp),
                                            strokeWidth = 2.dp
                                        )
                                    }
                                }
                                val projectLabel = sites.firstOrNull()?.name?.ifBlank { "Amanvilla" } ?: "Amanvilla"
                                Text(
                                    text = if (currentSession.isDemo) {
                                        "Offline Demo • $projectLabel"
                                    } else {
                                        "Live Cloud • $projectLabel"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        actions = {
                            RoleBadge(
                                role = currentSession.role,
                                modifier = Modifier.padding(end = 12.dp)
                            )
                        }
                    )
                },
                bottomBar = {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        NavigationBarItem(
                            selected = activeTab == MainTab.STOCK,
                            onClick = { viewModel.setActiveTab(MainTab.STOCK) },
                            icon = { Icon(Icons.Outlined.Inventory2, contentDescription = null) },
                            label = { Text(MainTab.STOCK.label) }
                        )
                        NavigationBarItem(
                            selected = activeTab == MainTab.ATTENDANCE,
                            onClick = { viewModel.setActiveTab(MainTab.ATTENDANCE) },
                            icon = { Icon(Icons.Outlined.Engineering, contentDescription = null) },
                            label = { Text(MainTab.ATTENDANCE.label) }
                        )
                        NavigationBarItem(
                            selected = activeTab == MainTab.WORK,
                            onClick = { viewModel.setActiveTab(MainTab.WORK) },
                            icon = { Icon(Icons.Outlined.Assignment, contentDescription = null) },
                            label = { Text(MainTab.WORK.label) }
                        )
                        NavigationBarItem(
                            selected = activeTab == MainTab.WORKSPACE,
                            onClick = { viewModel.setActiveTab(MainTab.WORKSPACE) },
                            icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                            label = { Text(MainTab.WORKSPACE.label) }
                        )
                    }
                },
                floatingActionButton = {
                    if (canEdit && activeTab == MainTab.STOCK) {
                        FloatingActionButton(
                            onClick = { showAddMaterialDialog = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Add Material")
                        }
                    } else if (activeTab == MainTab.WORK) {
                        FloatingActionButton(
                            onClick = { showAddWorkDialog = true },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ) {
                            Icon(Icons.Outlined.Add, contentDescription = "Assign Work")
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (activeTab) {
                        MainTab.STOCK -> {
                            StockBoardScreen(
                                materials = filteredMaterials,
                                sites = sites,
                                kpi = kpi,
                                selectedSiteId = selectedSiteId,
                                searchQuery = searchQuery,
                                statusFilter = statusFilter,
                                sortOption = sortOption,
                                canEdit = canEdit,
                                showAddMaterialDialog = showAddMaterialDialog,
                                onDismissAddMaterialDialog = { showAddMaterialDialog = false },
                                onSelectSite = viewModel::setSelectedSiteId,
                                onSearchQueryChange = viewModel::setSearchQuery,
                                onStatusFilterChange = viewModel::setStatusFilter,
                                onSortOptionChange = viewModel::setSortOption,
                                onAdjustQuantity = viewModel::adjustQuantity,
                                onSetExactQuantity = viewModel::setExactQuantity,
                                onSaveMaterial = viewModel::saveMaterial,
                                onDeleteMaterial = viewModel::deleteMaterial,
                                onShareMaterialWhatsApp = { item ->
                                    val report = WhatsAppShareHelper.formatMaterialReport(item)
                                    WhatsAppShareHelper.shareToWhatsApp(context, report)
                                }
                            )
                        }

                        MainTab.ATTENDANCE -> {
                            val projectLabel = sites.firstOrNull()?.name?.ifBlank { "Amanvilla" } ?: "Amanvilla"
                            val completeDaily = remember(dailyLaborEntries, activeLaborAgencies, selectedAttendanceDate) {
                                viewModel.getCompleteDailyEntries()
                            }
                            val completeCycle = remember(cycleSummaries, activeLaborAgencies) {
                                viewModel.getCompleteCycleSummaries()
                            }
                            AttendanceScreen(
                                siteName = projectLabel,
                                subTab = attendanceSubTab,
                                onSelectSubTab = viewModel::setAttendanceSubTab,
                                selectedDate = selectedAttendanceDate,
                                dailyEntries = dailyLaborEntries,
                                allAgencies = allLaborAgencies,
                                activeAgencies = activeLaborAgencies,
                                selectedPeriod = selectedBillingPeriod,
                                cycleSummaries = cycleSummaries,
                                cycleDailySummaries = cycleDailySummaries,
                                completeDailyEntries = completeDaily,
                                completeCycleSummaries = completeCycle,
                                onDateSelected = viewModel::setSelectedAttendanceDate,
                                onSaveEntry = viewModel::saveLaborEntry,
                                onSaveBulkEntries = viewModel::saveBulkLaborEntries,
                                onDeleteEntry = viewModel::deleteLaborEntry,
                                onQuickIncrement = viewModel::quickIncrementWorker,
                                onSelectPeriod = viewModel::setBillingPeriod,
                                onCustomRangeSelected = viewModel::setCustomBillingPeriod,
                                onAddAgency = viewModel::addLaborAgency,
                                onUpdateAgency = viewModel::updateLaborAgency,
                                onToggleAgencyActive = viewModel::toggleLaborAgencyActive,
                                onDeleteAgency = viewModel::deleteLaborAgency,
                                onResetAgencies = viewModel::resetLaborAgenciesToDefault,
                                onShareDailyJpg = { viewModel.shareDailyReport(context) },
                                onShareDailyWhatsAppText = { viewModel.shareDailyReportWhatsAppText(context) },
                                onCopyDailyWhatsAppText = { viewModel.copyDailyReportWhatsAppText(context) },
                                onSaveDailyJpg = { viewModel.saveDailyReportToGallery(context) },
                                onShareCycleJpg = { viewModel.shareCycleReport(context) },
                                onShareCycleWhatsAppText = { viewModel.shareCycleReportWhatsAppText(context) },
                                onCopyCycleWhatsAppText = { viewModel.copyCycleReportWhatsAppText(context) },
                                onSaveCycleJpg = { viewModel.saveCycleReportToGallery(context) },
                                onGenerateDailyBitmap = viewModel::exportDailyReportBitmap,
                                onGenerateCycleBitmap = viewModel::exportCycleReportBitmap,
                                onOpenBulkSheet = { isFastSheetOpen = true },
                                onOpenAgencyEntry = { entry ->
                                    agencyEntryToEdit = entry
                                    showAgencyEntrySheet = true
                                }
                            )
                        }

                        MainTab.WORK -> {
                            WorkScreen(
                                assignments = filteredWorkAssignments,
                                sites = sites,
                                kpi = workKpi,
                                currentSession = currentSession,
                                availableAssignees = availableAssignees,
                                availableAgencies = availableAgencies,
                                searchQuery = workSearchQuery,
                                statusFilter = workStatusFilter,
                                assigneeFilter = workAssigneeFilter,
                                agencyFilter = workAgencyFilter,
                                sortOption = workSortOption,
                                showAddWorkDialog = showAddWorkDialog,
                                onDismissAddWorkDialog = { showAddWorkDialog = false },
                                onSearchQueryChange = viewModel::setWorkSearchQuery,
                                onStatusFilterChange = viewModel::setWorkStatusFilter,
                                onAssigneeFilterChange = viewModel::setWorkAssigneeFilter,
                                onAgencyFilterChange = viewModel::setWorkAgencyFilter,
                                onSortOptionChange = viewModel::setWorkSortOption,
                                onSaveWorkAssignment = viewModel::saveWorkAssignment,
                                onUpdateWorkStatus = viewModel::updateWorkStatus,
                                onDeleteWorkAssignment = viewModel::deleteWorkAssignment,
                                onShareWorkWhatsApp = { assignment ->
                                    val report = WhatsAppShareHelper.formatWorkAssignmentReport(assignment)
                                    WhatsAppShareHelper.shareToWhatsApp(
                                        context = context,
                                        message = report,
                                        chooserTitle = "Share Work Assignment"
                                    )
                                },
                                onShareWorkSummaryWhatsApp = { scopeLabel, list ->
                                    val report = WhatsAppShareHelper.formatWorkSummaryReport(scopeLabel, list)
                                    WhatsAppShareHelper.shareToWhatsApp(
                                        context = context,
                                        message = report,
                                        chooserTitle = "Share Work Summary"
                                    )
                                }
                            )
                        }

                        MainTab.WORKSPACE -> {
                            WorkspaceScreen(
                                session = currentSession,
                                sites = sites,
                                materials = allMaterials,
                                teamMembers = teamMembers,
                                themeMode = themeMode,
                                onThemeModeChange = viewModel::setThemeMode,
                                onShareFullSummaryWhatsApp = { scopeLabel, scopedMaterials ->
                                    val report = WhatsAppShareHelper.formatSiteSummaryReport(
                                        siteLabel = scopeLabel,
                                        materials = scopedMaterials
                                    )
                                    WhatsAppShareHelper.shareToWhatsApp(context, report)
                                },
                                onBuildCsvExport = viewModel::buildCsvExport,
                                onBuildJsonExport = viewModel::buildJsonExport,
                                onImportParsed = viewModel::importInventory,
                                onUpdateMemberRole = viewModel::updateMemberRole,
                                onSwitchDemoRole = { role -> viewModel.continueInDemoMode(role) },
                                onSignOut = viewModel::signOut,
                                onShowMessage = viewModel::showMessage
                            )
                        }
                    }
                }
            }

            if (isFastSheetOpen) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    BulkDailyEntryScreen(
                        date = selectedAttendanceDate,
                        agencies = activeLaborAgencies,
                        existingEntries = dailyLaborEntries,
                        onDismiss = { isFastSheetOpen = false },
                        onSaveAll = { entries ->
                            viewModel.saveBulkLaborEntries(entries)
                            isFastSheetOpen = false
                        }
                    )
                }
            }

            if (showAgencyEntrySheet) {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                ) {
                    AgencyEntryScreen(
                        date = selectedAttendanceDate,
                        initialEntry = agencyEntryToEdit,
                        availableAgencies = activeLaborAgencies,
                        existingEntries = dailyLaborEntries,
                        onDismiss = {
                            showAgencyEntrySheet = false
                            agencyEntryToEdit = null
                        },
                        onSave = viewModel::saveLaborEntry
                    )
                }
            }
            }
        }
    }
}
