package com.amanvilla.materialsstoke.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.amanvilla.materialsstoke.model.BOOTSTRAP_SUPERVISOR_EMAIL
import com.amanvilla.materialsstoke.model.DuplicateStrategy
import com.amanvilla.materialsstoke.model.MaterialItem
import com.amanvilla.materialsstoke.model.Site
import com.amanvilla.materialsstoke.model.TeamMember
import com.amanvilla.materialsstoke.model.ThemeMode
import com.amanvilla.materialsstoke.model.UserRole
import com.amanvilla.materialsstoke.model.UserSession
import com.amanvilla.materialsstoke.ui.components.BlueprintCard
import com.amanvilla.materialsstoke.ui.components.RoleBadge
import com.amanvilla.materialsstoke.ui.theme.LocalBlueprintStatusColors
import com.amanvilla.materialsstoke.util.ImportParseResult
import com.amanvilla.materialsstoke.util.StockSerializer
import com.amanvilla.materialsstoke.util.formatExportDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkspaceScreen(
    session: UserSession,
    sites: List<Site>,
    materials: List<MaterialItem>,
    teamMembers: List<TeamMember>,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    onShareFullSummaryWhatsApp: (scopeLabel: String, scopedMaterials: List<MaterialItem>) -> Unit,
    onBuildCsvExport: () -> String,
    onBuildJsonExport: () -> String,
    onImportParsed: (ImportParseResult, DuplicateStrategy, onDone: () -> Unit) -> Unit,
    onUpdateMemberRole: (TeamMember, UserRole) -> Unit,
    onSwitchDemoRole: (UserRole) -> Unit,
    onSignOut: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    val context = LocalContext.current
    val statusColors = LocalBlueprintStatusColors.current

    var selectedSummarySiteId by remember { mutableStateOf<String?>(null) }
    var summarySiteMenuOpen by remember { mutableStateOf(false) }

    var pendingImport by remember { mutableStateOf<ImportParseResult?>(null) }
    var selectedDuplicateStrategy by remember { mutableStateOf(DuplicateStrategy.SKIP) }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                val csv = onBuildCsvExport()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(csv.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("Exported CSV stock sheet.")
            } catch (e: Exception) {
                onShowMessage("CSV export failed: ${e.localizedMessage}")
            }
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            try {
                val json = onBuildJsonExport()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                onShowMessage("Exported JSON backup.")
            } catch (e: Exception) {
                onShowMessage("JSON export failed: ${e.localizedMessage}")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
                val fileName = uri.lastPathSegment
                val parsed = StockSerializer.parseImportAuto(content, fileName)
                if (parsed.materials.isEmpty() && parsed.sites.isEmpty()) {
                    val err = parsed.errors.firstOrNull() ?: "No valid materials or sites found in file."
                    onShowMessage(err)
                } else {
                    pendingImport = parsed
                }
            } catch (e: Exception) {
                onShowMessage("Could not read file: ${e.localizedMessage}")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile & Role Card
        item {
            BlueprintCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = session.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = session.email,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        RoleBadge(role = session.role)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = if (session.isDemo) "OFFLINE / DEMO MODE" else "FIREBASE CLOUD SYNC",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        TextButton(
                            onClick = onSignOut,
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (session.isDemo) "Exit Demo" else "Sign Out")
                        }
                    }

                    if (session.isDemo) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Text(
                            text = "Preview Demo Access Level",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            UserRole.entries.forEach { demoRole ->
                                FilterChip(
                                    selected = session.role == demoRole,
                                    onClick = { onSwitchDemoRole(demoRole) },
                                    label = { Text(demoRole.label) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Theme Selector Card
        item {
            BlueprintCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Appearance Theme",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.label) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Share Full Site Summary to WhatsApp Card
        item {
            val selectedSite = sites.firstOrNull { it.id == selectedSummarySiteId }
            val scopeLabel = selectedSite?.name ?: "All Construction Sites"
            val scopedMaterials = remember(selectedSummarySiteId, materials) {
                if (selectedSummarySiteId == null) materials
                else materials.filter { it.siteId == selectedSummarySiteId }
            }

            BlueprintCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            tint = statusColors.whatsAppGreen
                        )
                        Text(
                            text = "WhatsApp Site Summary",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    ExposedDropdownMenuBox(
                        expanded = summarySiteMenuOpen,
                        onExpandedChange = { summarySiteMenuOpen = !summarySiteMenuOpen }
                    ) {
                        OutlinedTextField(
                            value = scopeLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Report Scope") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = summarySiteMenuOpen)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = summarySiteMenuOpen,
                            onDismissRequest = { summarySiteMenuOpen = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Construction Sites") },
                                onClick = {
                                    selectedSummarySiteId = null
                                    summarySiteMenuOpen = false
                                }
                            )
                            sites.forEach { site ->
                                DropdownMenuItem(
                                    text = { Text(site.name) },
                                    onClick = {
                                        selectedSummarySiteId = site.id
                                        summarySiteMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onShareFullSummaryWhatsApp(scopeLabel, scopedMaterials) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = statusColors.whatsAppGreen
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share Full Site Summary to WhatsApp", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Export & Import (SAF - Zero Storage Permissions)
        item {
            BlueprintCard(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Stock Export & Import",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Uses Android Storage Access Framework — no storage permissions required.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val stamp = formatExportDateTime()
                                exportCsvLauncher.launch("materials_stoke_$stamp.csv")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export CSV")
                        }

                        OutlinedButton(
                            onClick = {
                                val stamp = formatExportDateTime()
                                exportJsonLauncher.launch("materials_stoke_$stamp.json")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                    }

                    if (session.role.canEdit) {
                        Button(
                            onClick = {
                                importLauncher.launch(
                                    arrayOf(
                                        "text/csv",
                                        "text/comma-separated-values",
                                        "application/csv",
                                        "application/json",
                                        "text/plain",
                                        "*/*"
                                    )
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Import Stock (CSV / JSON)", fontWeight = FontWeight.Bold)
                        }
                    } else {
                        Text(
                            text = "Builder role is read-only. Supervisors & Engineers can import stock.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Team Role Management (Supervisors Only)
        if (session.role.canManageTeam) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Group,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Team Role Management",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (teamMembers.isEmpty()) {
                item {
                    BlueprintCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "No team members registered yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(teamMembers, key = { it.uid }) { member ->
                    TeamMemberRow(
                        member = member,
                        isBootstrapSupervisor = member.email.equals(
                            BOOTSTRAP_SUPERVISOR_EMAIL,
                            ignoreCase = true
                        ),
                        onChangeRole = { newRole -> onUpdateMemberRole(member, newRole) }
                    )
                }
            }
        }
    }

    // Import Confirmation & Duplicate Strategy Dialog
    if (pendingImport != null) {
        val parsed = pendingImport!!
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("Import Stock Data") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Ready to import ${parsed.materials.size} material(s) across ${parsed.sites.size} site(s).",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (parsed.errors.isNotEmpty()) {
                        Text(
                            text = "${parsed.errors.size} row(s) had warnings and will be skipped.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    HorizontalDivider()
                    Text(
                        text = "Duplicate Handling (Site + Material Name):",
                        style = MaterialTheme.typography.labelLarge
                    )
                    DuplicateStrategy.entries.forEach { strategy ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedDuplicateStrategy = strategy },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = selectedDuplicateStrategy == strategy,
                                onClick = { selectedDuplicateStrategy = strategy }
                            )
                            Text(
                                text = strategy.label,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val toImport = parsed
                        val strategy = selectedDuplicateStrategy
                        pendingImport = null
                        onImportParsed(toImport, strategy) {}
                    }
                ) {
                    Text("Import Now")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun TeamMemberRow(
    member: TeamMember,
    isBootstrapSupervisor: Boolean,
    onChangeRole: (UserRole) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    BlueprintCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = member.displayName.ifBlank { member.email.substringBefore("@") },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = member.email,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isBootstrapSupervisor) {
                    Text(
                        text = "Primary Bootstrap Supervisor",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Box {
                Surface(
                    onClick = { if (!isBootstrapSupervisor) menuExpanded = true },
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RoleBadge(role = member.role)
                    }
                }

                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    UserRole.entries.forEach { role ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = role.label,
                                    fontWeight = if (role == member.role) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                if (role != member.role) {
                                    onChangeRole(role)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
