package com.amanvilla.materialsstoke.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amanvilla.materialsstoke.model.MaterialItem
import com.amanvilla.materialsstoke.model.Site
import com.amanvilla.materialsstoke.model.StockStatus
import com.amanvilla.materialsstoke.ui.components.BlueprintCard
import com.amanvilla.materialsstoke.ui.components.ConfirmDeleteDialog
import com.amanvilla.materialsstoke.ui.theme.LocalBlueprintStatusColors
import com.amanvilla.materialsstoke.ui.theme.TabularNumberStyle

@Composable
fun SitesScreen(
    sites: List<Site>,
    materials: List<MaterialItem>,
    canEdit: Boolean,
    showAddSiteDialog: Boolean,
    onDismissAddSiteDialog: () -> Unit,
    onOpenSiteStock: (Site) -> Unit,
    onSaveSite: (
        editingId: String?,
        name: String,
        location: String,
        notes: String,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteSite: (Site) -> Unit
) {
    var editingSite by remember { mutableStateOf<Site?>(null) }
    var deletingSite by remember { mutableStateOf<Site?>(null) }
    var blockedDeleteSite by remember { mutableStateOf<Pair<Site, Int>?>(null) }

    val materialsBySite = remember(materials) { materials.groupBy { it.siteId } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (sites.isEmpty()) {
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
                            imageVector = Icons.Outlined.Apartment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No construction sites yet",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = if (canEdit) {
                                "Tap + Add Site to register your first project site."
                            } else {
                                "Ask a Supervisor or Engineer to add construction sites."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(sites, key = { it.id }) { site ->
                val siteMaterials = materialsBySite[site.id].orEmpty()
                val totalCount = siteMaterials.size
                val lowOrOutCount = siteMaterials.count {
                    it.status == StockStatus.LOW_STOCK || it.status == StockStatus.OUT_OF_STOCK
                }
                val outCount = siteMaterials.count { it.status == StockStatus.OUT_OF_STOCK }

                SiteCard(
                    site = site,
                    materialCount = totalCount,
                    lowStockCount = lowOrOutCount,
                    outOfStockCount = outCount,
                    canEdit = canEdit,
                    onClick = { onOpenSiteStock(site) },
                    onEdit = { editingSite = site },
                    onDelete = {
                        if (totalCount > 0) {
                            blockedDeleteSite = site to totalCount
                        } else {
                            deletingSite = site
                        }
                    }
                )
            }
        }
    }

    if (showAddSiteDialog || editingSite != null) {
        SiteFormDialog(
            editingSite = editingSite,
            onDismiss = {
                editingSite = null
                onDismissAddSiteDialog()
            },
            onSave = { name, location, notes ->
                onSaveSite(editingSite?.id, name, location, notes) {
                    editingSite = null
                    onDismissAddSiteDialog()
                }
            }
        )
    }

    if (deletingSite != null) {
        val target = deletingSite!!
        ConfirmDeleteDialog(
            title = "Delete Site?",
            message = "Remove '${target.name}' from the site directory? This action cannot be undone.",
            onConfirm = {
                onDeleteSite(target)
                deletingSite = null
            },
            onDismiss = { deletingSite = null }
        )
    }

    if (blockedDeleteSite != null) {
        val (site, linkedCount) = blockedDeleteSite!!
        AlertDialog(
            onDismissRequest = { blockedDeleteSite = null },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.WarningAmber,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
            },
            title = { Text("Site Still Has Materials") },
            text = {
                Text(
                    "Cannot delete '${site.name}' while $linkedCount material(s) are assigned to it. " +
                        "Reassign or delete those materials on the Stock tab first."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        blockedDeleteSite = null
                        onOpenSiteStock(site)
                    }
                ) {
                    Text("View Site Stock")
                }
            },
            dismissButton = {
                TextButton(onClick = { blockedDeleteSite = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun SiteCard(
    site: Site,
    materialCount: Int,
    lowStockCount: Int,
    outOfStockCount: Int,
    canEdit: Boolean,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val statusColors = LocalBlueprintStatusColors.current

    BlueprintCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                        text = site.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (site.location.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = site.location,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (canEdit) {
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Edit Site",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Delete Site",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (site.notes.isNotBlank()) {
                Text(
                    text = site.notes,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = materialCount.toString(),
                                style = TabularNumberStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Material${if (materialCount == 1) "" else "s"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    val alertBg = when {
                        outOfStockCount > 0 -> statusColors.outOfStockContainer
                        lowStockCount > 0 -> statusColors.lowStockContainer
                        else -> statusColors.inStockContainer
                    }
                    val alertFg = when {
                        outOfStockCount > 0 -> statusColors.outOfStockOnContainer
                        lowStockCount > 0 -> statusColors.lowStockOnContainer
                        else -> statusColors.inStockOnContainer
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = alertBg,
                        border = BorderStroke(1.dp, alertFg.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lowStockCount.toString(),
                                style = TabularNumberStyle,
                                color = alertFg
                            )
                            Text(
                                text = "Low / Out",
                                style = MaterialTheme.typography.labelMedium,
                                color = alertFg
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Filter Stock",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SiteFormDialog(
    editingSite: Site?,
    onDismiss: () -> Unit,
    onSave: (name: String, location: String, notes: String) -> Unit
) {
    var name by remember { mutableStateOf(editingSite?.name.orEmpty()) }
    var location by remember { mutableStateOf(editingSite?.location.orEmpty()) }
    var notes by remember { mutableStateOf(editingSite?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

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
                    text = if (editingSite == null) "Add Construction Site" else "Edit Site",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text("Site Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Location / Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Project Notes") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                if (error != null) {
                    Text(
                        text = error!!,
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
                            if (name.trim().isEmpty()) {
                                error = "Site name is required."
                            } else {
                                onSave(name.trim(), location.trim(), notes.trim())
                            }
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(if (editingSite == null) "Add Site" else "Save Changes")
                    }
                }
            }
        }
    }
}
