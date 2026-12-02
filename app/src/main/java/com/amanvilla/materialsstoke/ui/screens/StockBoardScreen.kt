package com.amanvilla.materialsstoke.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amanvilla.materialsstoke.model.MaterialCatalog
import com.amanvilla.materialsstoke.model.MaterialItem
import com.amanvilla.materialsstoke.model.Site
import com.amanvilla.materialsstoke.model.SortOption
import com.amanvilla.materialsstoke.model.StatusFilter
import com.amanvilla.materialsstoke.model.StockKpi
import com.amanvilla.materialsstoke.ui.components.BlueprintCard
import com.amanvilla.materialsstoke.ui.components.ConfirmDeleteDialog
import com.amanvilla.materialsstoke.ui.components.StatusBadge
import com.amanvilla.materialsstoke.ui.theme.LocalBlueprintStatusColors
import com.amanvilla.materialsstoke.ui.theme.TabularNumberStyle
import com.amanvilla.materialsstoke.util.formatQuantity
import com.amanvilla.materialsstoke.util.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StockBoardScreen(
    materials: List<MaterialItem>,
    sites: List<Site>,
    kpi: StockKpi,
    selectedSiteId: String?,
    searchQuery: String,
    statusFilter: StatusFilter,
    sortOption: SortOption,
    canEdit: Boolean,
    showAddMaterialDialog: Boolean,
    onDismissAddMaterialDialog: () -> Unit,
    onSelectSite: (String?) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onStatusFilterChange: (StatusFilter) -> Unit,
    onSortOptionChange: (SortOption) -> Unit,
    onAdjustQuantity: (MaterialItem, Double) -> Unit,
    onSetExactQuantity: (MaterialItem, Double) -> Unit,
    onSaveMaterial: (
        editingId: String?,
        name: String,
        category: String,
        siteId: String,
        quantity: Double,
        unit: String,
        minThreshold: Double,
        notes: String,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteMaterial: (MaterialItem) -> Unit,
    onShareMaterialWhatsApp: (MaterialItem) -> Unit
) {
    var quickAdjustTargetId by remember { mutableStateOf<String?>(null) }
    var editingMaterial by remember { mutableStateOf<MaterialItem?>(null) }
    var deletingMaterial by remember { mutableStateOf<MaterialItem?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    val quickAdjustItem = remember(quickAdjustTargetId, materials) {
        materials.firstOrNull { it.id == quickAdjustTargetId }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // KPI Summary 2x2 Grid
        item {
            KpiSummaryGrid(kpi = kpi)
        }

        // Horizontal Site Filter Chips
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedSiteId == null,
                        onClick = { onSelectSite(null) },
                        label = { Text("All Sites") }
                    )
                }
                items(sites, key = { it.id }) { site ->
                    FilterChip(
                        selected = selectedSiteId == site.id,
                        onClick = { onSelectSite(site.id) },
                        label = { Text(site.name, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search material, category, site, notes...") },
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

        // Status Chips + Sort Selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(StatusFilter.entries) { filter ->
                        FilterChip(
                            selected = statusFilter == filter,
                            onClick = { onStatusFilterChange(filter) },
                            label = { Text(filter.label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${materials.size} item${if (materials.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Box {
                        OutlinedButton(
                            onClick = { sortMenuExpanded = true },
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Sort,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(sortOption.label, style = MaterialTheme.typography.labelMedium)
                        }

                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            SortOption.entries.forEach { option ->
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

        if (materials.isEmpty()) {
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
                            imageVector = Icons.Outlined.Inventory2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No materials match the active filters",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (canEdit) {
                                "Tap + Add Material or adjust your site/status filters."
                            } else {
                                "Adjust your site or status filters to view stock."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(materials, key = { it.id }) { item ->
                MaterialStockCard(
                    item = item,
                    canEdit = canEdit,
                    onIncrement = { onAdjustQuantity(item, 1.0) },
                    onDecrement = { onAdjustQuantity(item, -1.0) },
                    onOpenQuickAdjust = { quickAdjustTargetId = item.id },
                    onEdit = { editingMaterial = item },
                    onDelete = { deletingMaterial = item },
                    onShareWhatsApp = { onShareMaterialWhatsApp(item) }
                )
            }
        }
    }

    // Quick Adjust Bottom Sheet
    if (quickAdjustItem != null && canEdit) {
        QuickAdjustBottomSheet(
            item = quickAdjustItem,
            onDismiss = { quickAdjustTargetId = null },
            onAdjustDelta = { delta -> onAdjustQuantity(quickAdjustItem, delta) },
            onApplyExact = { exactQty ->
                onSetExactQuantity(quickAdjustItem, exactQty)
                quickAdjustTargetId = null
            }
        )
    }

    // Add or Edit Material Dialog
    if (showAddMaterialDialog || editingMaterial != null) {
        MaterialFormDialog(
            editingItem = editingMaterial,
            sites = sites,
            defaultSiteId = selectedSiteId,
            onDismiss = {
                editingMaterial = null
                onDismissAddMaterialDialog()
            },
            onSave = { name, category, siteId, qty, unit, minThreshold, notes ->
                onSaveMaterial(
                    editingMaterial?.id,
                    name,
                    category,
                    siteId,
                    qty,
                    unit,
                    minThreshold,
                    notes
                ) {
                    editingMaterial = null
                    onDismissAddMaterialDialog()
                }
            }
        )
    }

    // Delete Confirmation AlertDialog
    if (deletingMaterial != null) {
        val target = deletingMaterial!!
        ConfirmDeleteDialog(
            title = "Delete Material?",
            message = "Remove '${target.name}' (${formatQuantity(target.safeQuantity)} ${target.unit}) from ${target.siteName}? This cannot be undone.",
            onConfirm = {
                onDeleteMaterial(target)
                deletingMaterial = null
            },
            onDismiss = { deletingMaterial = null }
        )
    }
}

@Composable
private fun KpiSummaryGrid(kpi: StockKpi) {
    val statusColors = LocalBlueprintStatusColors.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KpiCard(
                label = "TOTAL ITEMS",
                value = kpi.totalItems.toString(),
                accentColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = "LOW STOCK",
                value = kpi.lowStockCount.toString(),
                accentColor = if (kpi.lowStockCount > 0) statusColors.lowStock else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            KpiCard(
                label = "OUT OF STOCK",
                value = kpi.outOfStockCount.toString(),
                accentColor = if (kpi.outOfStockCount > 0) statusColors.outOfStock else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = "TOTAL UNITS",
                value = formatQuantity(kpi.totalUnits),
                accentColor = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun KpiCard(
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

@Composable
private fun MaterialStockCard(
    item: MaterialItem,
    canEdit: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onOpenQuickAdjust: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onShareWhatsApp: () -> Unit
) {
    val statusColors = LocalBlueprintStatusColors.current

    BlueprintCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Title + Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f).padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = item.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = item.siteName,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                StatusBadge(status = item.status)
            }

            // Quantity & Stepper Bar
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (canEdit) {
                                    Modifier.clickable(onClick = onOpenQuickAdjust)
                                } else {
                                    Modifier
                                }
                            )
                            .padding(end = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = formatQuantity(item.safeQuantity),
                                style = TabularNumberStyle.copy(fontSize = 26.sp),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = item.unit,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 2.dp)
                            )
                            if (canEdit) {
                                Icon(
                                    imageVector = Icons.Outlined.Tune,
                                    contentDescription = "Quick Adjust",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(bottom = 4.dp)
                                        .size(16.dp)
                                )
                            }
                        }
                        Text(
                            text = if (canEdit) {
                                "Min threshold: ${formatQuantity(item.minThreshold)} ${item.unit} • Tap qty for quick adjust"
                            } else {
                                "Min threshold: ${formatQuantity(item.minThreshold)} ${item.unit}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (canEdit) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(
                                onClick = onDecrement,
                                enabled = item.safeQuantity > 0.0,
                                modifier = Modifier.defaultMinSize(minWidth = 52.dp, minHeight = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Remove,
                                    contentDescription = "Decrease quantity by 1"
                                )
                            }
                            Button(
                                onClick = onIncrement,
                                modifier = Modifier.defaultMinSize(minWidth = 52.dp, minHeight = 48.dp),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "Increase quantity by 1"
                                )
                            }
                        }
                    }
                }
            }

            if (item.notes.isNotBlank()) {
                Text(
                    text = item.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // Footer: Updated meta + WhatsApp + Edit/Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${item.updatedByName.ifBlank { "Team" }} • ${formatTimestamp(item.updatedAt)}",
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

                    if (canEdit) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit Material",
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
                                contentDescription = "Delete Material",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickAdjustBottomSheet(
    item: MaterialItem,
    onDismiss: () -> Unit,
    onAdjustDelta: (Double) -> Unit,
    onApplyExact: (Double) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var exactInput by remember(item.id, item.quantity) {
        mutableStateOf(formatQuantity(item.safeQuantity))
    }
    var inputError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${item.siteName} • Min: ${formatQuantity(item.minThreshold)} ${item.unit}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(status = item.status)
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Current Stock", style = MaterialTheme.typography.labelLarge)
                    Text(
                        text = "${formatQuantity(item.safeQuantity)} ${item.unit}",
                        style = TabularNumberStyle.copy(fontSize = 22.sp),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Text(
                text = "Quick Increment / Decrement",
                style = MaterialTheme.typography.labelLarge
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(-10.0, -5.0, -1.0).forEach { delta ->
                    OutlinedButton(
                        onClick = { onAdjustDelta(delta) },
                        enabled = item.safeQuantity > 0.0,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = formatQuantity(delta).let { if (delta < 0) "-${formatQuantity(-delta)}" else it },
                            style = TabularNumberStyle.copy(fontSize = 15.sp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(1.0, 5.0, 10.0).forEach { delta ->
                    FilledTonalButton(
                        onClick = { onAdjustDelta(delta) },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "+${formatQuantity(delta)}",
                            style = TabularNumberStyle.copy(fontSize = 15.sp)
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = "Set Exact Quantity",
                style = MaterialTheme.typography.labelLarge
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = exactInput,
                    onValueChange = {
                        exactInput = it
                        inputError = null
                    },
                    label = { Text("Exact (${item.unit})") },
                    isError = inputError != null,
                    supportingText = inputError?.let { msg -> { Text(msg) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val parsed = exactInput.trim().toDoubleOrNull()
                        if (parsed == null || parsed < 0.0) {
                            inputError = "Enter a valid number >= 0"
                        } else {
                            onApplyExact(parsed)
                        }
                    },
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .height(52.dp),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Apply", fontWeight = FontWeight.Bold)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MaterialFormDialog(
    editingItem: MaterialItem?,
    sites: List<Site>,
    defaultSiteId: String?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: String,
        siteId: String,
        quantity: Double,
        unit: String,
        minThreshold: Double,
        notes: String
    ) -> Unit
) {
    var name by remember { mutableStateOf(editingItem?.name.orEmpty()) }
    var category by remember {
        mutableStateOf(editingItem?.category?.ifBlank { MaterialCatalog.categories.first() } ?: MaterialCatalog.categories.first())
    }
    var selectedSiteId by remember {
        mutableStateOf(
            editingItem?.siteId?.takeIf { id -> sites.any { it.id == id } }
                ?: defaultSiteId?.takeIf { id -> sites.any { it.id == id } }
                ?: sites.firstOrNull()?.id.orEmpty()
        )
    }
    var quantityText by remember {
        mutableStateOf(editingItem?.let { formatQuantity(it.safeQuantity) } ?: "0")
    }
    var unit by remember {
        mutableStateOf(editingItem?.unit?.ifBlank { MaterialCatalog.units.first() } ?: MaterialCatalog.units.first())
    }
    var minThresholdText by remember {
        mutableStateOf(editingItem?.let { formatQuantity(it.minThreshold) } ?: "10")
    }
    var notes by remember { mutableStateOf(editingItem?.notes.orEmpty()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var categoryExpanded by remember { mutableStateOf(false) }
    var siteExpanded by remember { mutableStateOf(false) }
    var unitExpanded by remember { mutableStateOf(false) }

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
                    text = if (editingItem == null) "Add Construction Material" else "Edit Material",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                if (sites.isEmpty()) {
                    Text(
                        text = "Please create at least one construction site in the Sites tab before adding materials.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) { Text("Close") }
                    }
                } else {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            validationError = null
                        },
                        label = { Text("Material Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Category Dropdown
                    ExposedDropdownMenuBox(
                        expanded = categoryExpanded,
                        onExpandedChange = { categoryExpanded = !categoryExpanded }
                    ) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Category") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false }
                        ) {
                            MaterialCatalog.categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat) },
                                    onClick = {
                                        category = cat
                                        categoryExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Site Dropdown
                    val selectedSiteName = sites.firstOrNull { it.id == selectedSiteId }?.name.orEmpty()
                    ExposedDropdownMenuBox(
                        expanded = siteExpanded,
                        onExpandedChange = { siteExpanded = !siteExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedSiteName,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Construction Site *") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = siteExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = siteExpanded,
                            onDismissRequest = { siteExpanded = false }
                        ) {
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

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = quantityText,
                            onValueChange = {
                                quantityText = it
                                validationError = null
                            },
                            label = { Text("Quantity *") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )

                        ExposedDropdownMenuBox(
                            expanded = unitExpanded,
                            onExpandedChange = { unitExpanded = !unitExpanded },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = unit,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Unit") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = unitExpanded) },
                                modifier = Modifier
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    .fillMaxWidth()
                            )
                            ExposedDropdownMenu(
                                expanded = unitExpanded,
                                onDismissRequest = { unitExpanded = false }
                            ) {
                                MaterialCatalog.units.forEach { u ->
                                    DropdownMenuItem(
                                        text = { Text(u) },
                                        onClick = {
                                            unit = u
                                            unitExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = minThresholdText,
                        onValueChange = {
                            minThresholdText = it
                            validationError = null
                        },
                        label = { Text("Minimum Reorder Threshold") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Site Notes / Storage Bay") },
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
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val cleanName = name.trim()
                                val qty = quantityText.trim().toDoubleOrNull()
                                val min = minThresholdText.trim().toDoubleOrNull()
                                when {
                                    cleanName.isEmpty() -> validationError = "Material name is required."
                                    selectedSiteId.isEmpty() -> validationError = "Please select a site."
                                    qty == null || qty < 0.0 -> validationError = "Quantity must be 0 or greater."
                                    min == null || min < 0.0 -> validationError = "Min threshold must be 0 or greater."
                                    else -> onSave(cleanName, category, selectedSiteId, qty, unit, min, notes)
                                }
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(if (editingItem == null) "Add Material" else "Save Changes")
                        }
                    }
                }
            }
        }
    }
}
