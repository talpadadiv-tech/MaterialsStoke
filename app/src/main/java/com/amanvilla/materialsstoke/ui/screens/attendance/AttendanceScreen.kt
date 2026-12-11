package com.amanvilla.materialsstoke.ui.screens.attendance

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amanvilla.materialsstoke.model.AgencyPeriodSummary
import com.amanvilla.materialsstoke.model.AttendanceSubTab
import com.amanvilla.materialsstoke.model.DailyDateSummary
import com.amanvilla.materialsstoke.model.DailyLaborEntry
import com.amanvilla.materialsstoke.model.LaborAgency
import com.amanvilla.materialsstoke.util.BillingPeriod

@Composable
fun AttendanceScreen(
    siteName: String,
    subTab: AttendanceSubTab,
    onSelectSubTab: (AttendanceSubTab) -> Unit,
    selectedDate: String,
    dailyEntries: List<DailyLaborEntry>,
    allAgencies: List<LaborAgency>,
    activeAgencies: List<LaborAgency>,
    selectedPeriod: BillingPeriod,
    cycleSummaries: List<AgencyPeriodSummary>,
    cycleDailySummaries: List<DailyDateSummary>,
    completeDailyEntries: List<DailyLaborEntry>,
    completeCycleSummaries: List<AgencyPeriodSummary>,
    onDateSelected: (String) -> Unit,
    onSaveEntry: (
        agencyId: String,
        agencyName: String,
        agencyType: String,
        karigar: Int,
        majur: Int,
        saliyaKarigar: Int,
        saliyaMajur: Int,
        sentingKarigar: Int,
        sentingMajur: Int,
        epoxy: Int,
        waterproofing: Int,
        location: String,
        remarks: String
    ) -> Unit,
    onSaveBulkEntries: (List<DailyLaborEntry>) -> Unit,
    onDeleteEntry: (DailyLaborEntry) -> Unit,
    onQuickIncrement: (DailyLaborEntry, String) -> Unit,
    onSelectPeriod: (BillingPeriod) -> Unit,
    onCustomRangeSelected: (String, String) -> Unit,
    onAddAgency: (
        name: String,
        agencyType: String,
        trade: String,
        contactPerson: String,
        phone: String,
        hasSubTypes: Boolean,
        isEpoxy: Boolean,
        isOnlyKarigar: Boolean
    ) -> Unit,
    onUpdateAgency: (LaborAgency) -> Unit,
    onToggleAgencyActive: (LaborAgency) -> Unit,
    onDeleteAgency: (LaborAgency) -> Unit,
    onResetAgencies: () -> Unit,
    onShareDailyJpg: () -> Unit,
    onShareDailyWhatsAppText: () -> Unit,
    onCopyDailyWhatsAppText: () -> Unit,
    onSaveDailyJpg: () -> Unit,
    onShareCycleJpg: () -> Unit,
    onShareCycleWhatsAppText: () -> Unit,
    onCopyCycleWhatsAppText: () -> Unit,
    onSaveCycleJpg: () -> Unit,
    onGenerateDailyBitmap: suspend () -> Bitmap,
    onGenerateCycleBitmap: suspend () -> Bitmap,
    onOpenBulkSheet: (() -> Unit)? = null,
    onOpenAgencyEntry: ((DailyLaborEntry?) -> Unit)? = null
) {
    var isFastSheetOpen by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScrollableTabRow(
            selectedTabIndex = subTab.ordinal,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = MaterialTheme.colorScheme.primary,
            edgePadding = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            AttendanceSubTab.entries.forEach { tab ->
                Tab(
                    selected = subTab == tab,
                    onClick = { onSelectSubTab(tab) },
                    text = {
                        Text(
                            text = tab.label,
                            fontWeight = if (subTab == tab) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.PhoneAndroid,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Local phone storage only • Not shared in Firebase",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        Box(modifier = Modifier.fillMaxSize()) {
            when (subTab) {
                AttendanceSubTab.DAILY_LOG -> {
                    DailyAttendanceScreen(
                        selectedDate = selectedDate,
                        dailyEntries = dailyEntries,
                        activeAgencies = activeAgencies,
                        onDateSelected = onDateSelected,
                        onSaveEntry = onSaveEntry,
                        onSaveBulkEntries = onSaveBulkEntries,
                        onDeleteEntry = onDeleteEntry,
                        onShareJpg = onShareDailyJpg,
                        onShareWhatsAppText = onShareDailyWhatsAppText,
                        onOpenBulkSheet = {
                            if (onOpenBulkSheet != null) {
                                onOpenBulkSheet()
                            } else {
                                isFastSheetOpen = true
                            }
                        },
                        onOpenAgencyEntry = onOpenAgencyEntry,
                        onQuickIncrement = onQuickIncrement
                    )
                }

                AttendanceSubTab.CYCLE_REPORT -> {
                    CycleReportScreen(
                        currentPeriod = selectedPeriod,
                        summaries = cycleSummaries,
                        dailySummaries = cycleDailySummaries,
                        onSelectPeriod = onSelectPeriod,
                        onCustomRangeSelected = onCustomRangeSelected,
                        onShareCycleJpg = onShareCycleJpg
                    )
                }

                AttendanceSubTab.AGENCIES -> {
                    AgenciesScreen(
                        agencies = allAgencies,
                        onAddAgency = onAddAgency,
                        onUpdateAgency = onUpdateAgency,
                        onToggleActive = onToggleAgencyActive,
                        onDeleteAgency = onDeleteAgency,
                        onResetDefaults = onResetAgencies
                    )
                }

                AttendanceSubTab.EXPORT -> {
                    ExportDashboardScreen(
                        siteName = siteName,
                        selectedDate = selectedDate,
                        completeDailyEntries = completeDailyEntries,
                        selectedCycle = selectedPeriod,
                        completeCycleSummaries = completeCycleSummaries,
                        onEditSiteDetails = null,
                        onShareDailyJpg = onShareDailyJpg,
                        onShareDailyWhatsAppText = onShareDailyWhatsAppText,
                        onCopyDailyWhatsAppText = onCopyDailyWhatsAppText,
                        onSaveDailyJpg = onSaveDailyJpg,
                        onShareCycleJpg = onShareCycleJpg,
                        onShareCycleWhatsAppText = onShareCycleWhatsAppText,
                        onCopyCycleWhatsAppText = onCopyCycleWhatsAppText,
                        onSaveCycleJpg = onSaveCycleJpg,
                        onGenerateDailyBitmap = onGenerateDailyBitmap,
                        onGenerateCycleBitmap = onGenerateCycleBitmap
                    )
                }
            }
        }
    }

    if (isFastSheetOpen) {
        Dialog(
            onDismissRequest = { isFastSheetOpen = false },
            properties = DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false
            )
        ) {
            BulkDailyEntryScreen(
                date = selectedDate,
                agencies = activeAgencies,
                existingEntries = dailyEntries,
                onDismiss = { isFastSheetOpen = false },
                onSaveAll = { entries ->
                    onSaveBulkEntries(entries)
                    isFastSheetOpen = false
                }
            )
        }
    }
}
