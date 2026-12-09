package com.amanvilla.materialsstoke.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Assignment
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amanvilla.materialsstoke.model.AssigneeOption
import com.amanvilla.materialsstoke.model.Site
import com.amanvilla.materialsstoke.model.UserSession
import com.amanvilla.materialsstoke.model.WORK_ASSIGNEE_ALL
import com.amanvilla.materialsstoke.model.WORK_ASSIGNEE_ME
import com.amanvilla.materialsstoke.model.WorkAssignment
import com.amanvilla.materialsstoke.model.WorkKpi
import com.amanvilla.materialsstoke.model.WorkSortOption
import com.amanvilla.materialsstoke.model.WorkStatus
import com.amanvilla.materialsstoke.model.WorkStatusFilter
import com.amanvilla.materialsstoke.model.normalizeName
import com.amanvilla.materialsstoke.ui.components.BlueprintCard
import com.amanvilla.materialsstoke.ui.components.ConfirmDeleteDialog
import com.amanvilla.materialsstoke.ui.components.WorkStatusBadge
import com.amanvilla.materialsstoke.ui.theme.LocalBlueprintStatusColors
import com.amanvilla.materialsstoke.ui.theme.TabularNumberStyle
import com.amanvilla.materialsstoke.util.formatTargetDate
import com.amanvilla.materialsstoke.util.formatTimestamp
import com.amanvilla.materialsstoke.util.isTargetDateOverdue

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkScreen(
    assignments: List<WorkAssignment>,
    sites: List<Site>,
    kpi: WorkKpi,
    currentSession: UserSession,
    availableAssignees: List<AssigneeOption>,
    availableAgencies: List<String>,
    searchQuery: String,
    statusFilter: WorkStatusFilter,
    assigneeFilter: String,
    agencyFilter: String?,
    sortOption: WorkSortOption,
    showAddWorkDialog: Boolean,
    onDismissAddWorkDialog: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onStatusFilterChange: (WorkStatusFilter) -> Unit,
    onAssigneeFilterChange: (String) -> Unit,
    onAgencyFilterChange: (String?) -> Unit,
    onSortOptionChange: (WorkSortOption) -> Unit,
    onSaveWorkAssignment: (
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
        onDone: () -> Unit
    ) -> Unit,
    onUpdateWorkStatus: (WorkAssignment, WorkStatus) -> Unit,
    onDeleteWorkAssignment: (WorkAssignment) -> Unit,
    onShareWorkWhatsApp: (WorkAssignment) -> Unit,
    onShareWorkSummaryWhatsApp: (scopeLabel: String, list: List<WorkAssignment>) -> Unit
) {
    val statusColors = LocalBlueprintStatusColors.current
    var editingAssignment by remember { mutableStateOf<WorkAssignment?>(null) }
    var deletingAssignment by remember { mutableStateOf<WorkAssignment?>(null) }
    var agencyMenuExpanded by remember { mutableStateOf(false) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // KPI Summary 2x2 Grid
        item {
            WorkKpiGrid(kpi = kpi)
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search house, agency, work, engineer...") },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Status Filter Chips + Assigned Engineer/Supervisor Filter Chips + Agency/Sort Bar
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(WorkStatusFilter.entries) { filter ->
                        FilterChip(
                            selected = statusFilter == filter,
                            onClick = { onStatusFilterChange(filter) },
                            label = { Text(filter.label) }
                        )
                    }
                }

                // Assigned Engineer / Supervisor Filter Chips
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        FilterChip(
                            selected = assigneeFilter == WORK_ASSIGNEE_ALL,
                            onClick = { onAssigneeFilterChange(WORK_ASSIGNEE_ALL) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("All Team") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = assigneeFilter == WORK_ASSIGNEE_ME,
                            onClick = { onAssigneeFilterChange(WORK_ASSIGNEE_ME) },
                            label = { Text("Assigned to Me") }
                        )
                    }
                    items(
                        availableAssignees.filter {
                            normalizeName(it.name) != normalizeName(currentSession.displayName)
                        },
                        key = { normalizeName(it.name) }
                    ) { option ->
                        val normKey = normalizeName(option.name)
                        FilterChip(
                            selected = assigneeFilter == normKey,
                            onClick = {
                                onAssigneeFilterChange(
                                    if (assigneeFilter == normKey) WORK_ASSIGNEE_ALL else normKey
                                )
                            },
                            label = {
                                Text(
                                    text = option.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${assignments.size} task${if (assignments.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (assignments.isNotEmpty()) {
                            TextButton(
                                onClick = {
                                    val scopeParts = buildList {
                                        if (agencyFilter != null) add(agencyFilter)
                                        if (statusFilter != WorkStatusFilter.ALL) add(statusFilter.label)
                                        when (assigneeFilter) {
                                            WORK_ASSIGNEE_ME -> add(currentSession.displayName)
                                            WORK_ASSIGNEE_ALL -> {}
                                            else -> availableAssignees
                                                .firstOrNull { normalizeName(it.name) == assigneeFilter }
                                                ?.let { add(it.name) }
                                        }
                                    }
                                    val label = if (scopeParts.isEmpty()) {
                                        "All Work Assignments"
                                    } else {
                                        scopeParts.joinToString(" • ")
                                    }
                                    onShareWorkSummaryWhatsApp(label, assignments)
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = statusColors.whatsAppGreen
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "Share filtered work list",
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Share", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (availableAgencies.isNotEmpty()) {
                            Box {
                                OutlinedButton(
                                    onClick = { agencyMenuExpanded = true },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.FilterList,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = agencyFilter ?: "Agency",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                DropdownMenu(
                                    expanded = agencyMenuExpanded,
                                    onDismissRequest = { agencyMenuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = "All Agencies",
                                                fontWeight = if (agencyFilter == null) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            onAgencyFilterChange(null)
                                            agencyMenuExpanded = false
                                        }
                                    )
                                    availableAgencies.forEach { agency ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = agency,
                                                    fontWeight = if (agencyFilter == agency) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                onAgencyFilterChange(agency)
                                                agencyMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Box {
                            OutlinedButton(
                                onClick = { sortMenuExpanded = true },
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Sort,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(sortOption.label, style = MaterialTheme.typography.labelMedium)
                            }

                            DropdownMenu(
                                expanded = sortMenuExpanded,
                                onDismissRequest = { sortMenuExpanded = false }
                            ) {
                                WorkSortOption.entries.forEach { option ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = option.label,
                                                fontWeight = if (option == sortOption) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            onSortOptionChange(option)
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (assignments.isEmpty()) {
            item {
                BlueprintCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Assignment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No work assignments found",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Tap + to assign work to a house and agency, or clear active filters.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(assignments, key = { it.id }) { work ->
                WorkAssignmentCard(
                    work = work,
                    onChangeStatus = { newStatus -> onUpdateWorkStatus(work, newStatus) },
                    onEdit = { editingAssignment = work },
                    onDelete = { deletingAssignment = work },
                    onShareWhatsApp = { onShareWorkWhatsApp(work) }
                )
            }
        }
    }

    if (showAddWorkDialog || editingAssignment != null) {
        WorkAssignmentFormDialog(
            editingWork = editingAssignment,
            sites = sites,
            currentSession = currentSession,
            availableAssignees = availableAssignees,
            onDismiss = {
                editingAssignment = null
                onDismissAddWorkDialog()
            },
            onSave = { house, agency, title, siteId, status, targetDateMillis, assignedUid, assignedName, notes ->
                onSaveWorkAssignment(
                    editingAssignment?.id,
                    house,
                    agency,
                    title,
                    siteId,
                    status,
                    targetDateMillis,
                    assignedUid,
                    assignedName,
                    notes
                ) {
                    editingAssignment = null
                    onDismissAddWorkDialog()
                }
            }
        )
    }

    if (deletingAssignment != null) {
        val target = deletingAssignment!!
        ConfirmDeleteDialog(
            title = "Delete Work Assignment?",
            message = "Remove '${target.title}' for ${target.houseNumber} (${target.agencyName})? This cannot be undone.",
            onConfirm = {
                onDeleteWorkAssignment(target)
                deletingAssignment = null
            },
            onDismiss = { deletingAssignment = null }
        )
    }
}

@Composable
private fun WorkKpiGrid(kpi: WorkKpi) {
    val statusColors = LocalBlueprintStatusColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkKpiCard(
                label = "TOTAL WORK",
                value = kpi.totalCount.toString(),
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            WorkKpiCard(
                label = "PENDING",
                value = kpi.pendingCount.toString(),
                accentColor = if (kpi.pendingCount > 0) statusColors.lowStock else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            WorkKpiCard(
                label = "IN PROGRESS",
                value = kpi.inProgressCount.toString(),
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            WorkKpiCard(
                label = "DONE",
                value = kpi.doneCount.toString(),
                accentColor = if (kpi.doneCount > 0) statusColors.inStock else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun WorkKpiCard(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    BlueprintCard(modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = value,
                style = TabularNumberStyle.copy(fontSize = 24.sp),
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WorkAssignmentCard(
    work: WorkAssignment,
    onChangeStatus: (WorkStatus) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShareWhatsApp: () -> Unit
) {
    val statusColors = LocalBlueprintStatusColors.current
    val overdue = isTargetDateOverdue(work.targetDateMillis, work.status)

    BlueprintCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: House + Agency pills and Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                FlowRow(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Home,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = work.houseNumber,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Business,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = work.agencyName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                WorkStatusBadge(status = work.status)
            }

            // Work Description
            Text(
                text = work.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Meta details: Site, Assigned Engineer/Supervisor, Target Date
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (work.assignedToName.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = work.assignedToName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (work.siteName.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = work.siteName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (work.targetDateMillis != null && work.targetDateMillis > 0L) {
                    val dateColor = if (overdue) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            tint = dateColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = buildString {
                                append("Due ${formatTargetDate(work.targetDateMillis)}")
                                if (overdue) append(" (Overdue)")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (overdue) FontWeight.Bold else FontWeight.Medium,
                            color = dateColor
                        )
                    }
                }
            }

            if (work.notes.isNotBlank()) {
                Text(
                    text = work.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Quick 1-Tap Status Selector
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                WorkStatus.entries.forEach { statusOption ->
                    FilterChip(
                        selected = work.status == statusOption,
                        onClick = { onChangeStatus(statusOption) },
                        label = {
                            Text(
                                text = statusOption.label,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1
                            )
                        }
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Footer: Updated info + WhatsApp + Edit + Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${work.updatedByName.ifBlank { "Team" }} • ${formatTimestamp(work.updatedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onShareWhatsApp,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = statusColors.whatsAppGreen
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Share on WhatsApp",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("WhatsApp", style = MaterialTheme.typography.labelMedium)
                    }

                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit Work Assignment",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete Work Assignment",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun WorkAssignmentFormDialog(
    editingWork: WorkAssignment?,
    sites: List<Site>,
    currentSession: UserSession,
    availableAssignees: List<AssigneeOption>,
    onDismiss: () -> Unit,
    onSave: (
        houseNumber: String,
        agencyName: String,
        title: String,
        siteId: String,
        status: WorkStatus,
        targetDateMillis: Long?,
        assignedToUid: String,
        assignedToName: String,
        notes: String
    ) -> Unit
) {
    var houseNumber by remember { mutableStateOf(editingWork?.houseNumber.orEmpty()) }
    var agencyName by remember { mutableStateOf(editingWork?.agencyName.orEmpty()) }
    var title by remember { mutableStateOf(editingWork?.title.orEmpty()) }
    var selectedSiteId by remember {
        mutableStateOf(
            editingWork?.siteId?.takeIf { id -> sites.any { it.id == id } }.orEmpty()
        )
    }
    var status by remember { mutableStateOf(editingWork?.status ?: WorkStatus.PENDING) }
    var targetDateMillis by remember { mutableStateOf(editingWork?.targetDateMillis) }
    var assignedToUid by remember { mutableStateOf(editingWork?.assignedToUid.orEmpty()) }
    var assignedToName by remember { mutableStateOf(editingWork?.assignedToName.orEmpty()) }
    var notes by remember { mutableStateOf(editingWork?.notes.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var siteExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BlueprintCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (editingWork == null) "Assign Work" else "Edit Work Assignment",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = houseNumber,
                    onValueChange = {
                        houseNumber = it
                        validationError = null
                    },
                    label = { Text("House / Unit *") },
                    placeholder = { Text("e.g. House A-12, Villa 4") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = agencyName,
                    onValueChange = {
                        agencyName = it
                        validationError = null
                    },
                    label = { Text("Agency / Contractor *") },
                    placeholder = { Text("e.g. Shree Plumbing Agency") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        validationError = null
                    },
                    label = { Text("Work Description *") },
                    placeholder = { Text("e.g. Concealed bathroom piping") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                // Assigned Engineer / Supervisor
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = assignedToName,
                        onValueChange = { typed ->
                            assignedToName = typed
                            val matched = availableAssignees.firstOrNull {
                                normalizeName(it.name) == normalizeName(typed)
                            }
                            assignedToUid = matched?.uid.orEmpty()
                        },
                        label = { Text("Assigned Engineer / Supervisor") },
                        placeholder = { Text("Type name or pick below") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = assignedToName.isBlank(),
                                onClick = {
                                    assignedToUid = ""
                                    assignedToName = ""
                                },
                                label = { Text("Unassigned") }
                            )
                        }
                        item {
                            val isMe = normalizeName(assignedToName) == normalizeName(currentSession.displayName)
                            FilterChip(
                                selected = isMe,
                                onClick = {
                                    assignedToUid = currentSession.uid
                                    assignedToName = currentSession.displayName
                                },
                                label = { Text("Me (${currentSession.displayName})") }
                            )
                        }
                        items(
                            availableAssignees.filter {
                                normalizeName(it.name) != normalizeName(currentSession.displayName)
                            },
                            key = { normalizeName(it.name) }
                        ) { option ->
                            val selected = normalizeName(assignedToName) == normalizeName(option.name)
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    assignedToUid = option.uid
                                    assignedToName = option.name
                                },
                                label = { Text(option.name) }
                            )
                        }
                    }
                }

                // Optional Site Dropdown
                if (sites.isNotEmpty()) {
                    val selectedSiteLabel = sites.firstOrNull { it.id == selectedSiteId }?.name
                        ?: "No Specific Site"
                    ExposedDropdownMenuBox(
                        expanded = siteExpanded,
                        onExpandedChange = { siteExpanded = !siteExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedSiteLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Site (Optional)") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = siteExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = siteExpanded,
                            onDismissRequest = { siteExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("No Specific Site") },
                                onClick = {
                                    selectedSiteId = ""
                                    siteExpanded = false
                                }
                            )
                            sites.forEach { site ->
                                DropdownMenuItem(
                                    text = { Text(site.name) },
                                    onClick = {
                                        selectedSiteId = site.id
                                        siteExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                // Status Selector
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Status",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        WorkStatus.entries.forEach { statusOption ->
                            FilterChip(
                                selected = status == statusOption,
                                onClick = { status = statusOption },
                                label = {
                                    Text(
                                        text = statusOption.label,
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }

                // Target Date Picker Row
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "Target Date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatTargetDate(targetDateMillis),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (targetDateMillis != null) {
                                IconButton(
                                    onClick = { targetDateMillis = null },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Clear target date",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            TextButton(onClick = { showDatePicker = true }) {
                                Text(if (targetDateMillis == null) "Set Date" else "Change")
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes / Remarks") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                if (validationError != null) {
                    Text(
                        text = validationError!!,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel")
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            when {
                                houseNumber.trim().isEmpty() -> {
                                    validationError = "House / Unit number is required."
                                }
                                agencyName.trim().isEmpty() -> {
                                    validationError = "Agency / Contractor name is required."
                                }
                                title.trim().isEmpty() -> {
                                    validationError = "Work description is required."
                                }
                                else -> {
                                    onSave(
                                        houseNumber.trim(),
                                        agencyName.trim(),
                                        title.trim(),
                                        selectedSiteId,
                                        status,
                                        targetDateMillis,
                                        assignedToUid.trim(),
                                        assignedToName.trim(),
                                        notes.trim()
                                    )
                                }
                            }
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(if (editingWork == null) "Assign Work" else "Save Changes")
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = targetDateMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        targetDateMillis = datePickerState.selectedDateMillis
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}
