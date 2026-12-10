package com.amanvilla.materialsstoke.ui.screens.attendance

import android.content.Intent
import android.net.Uri
import com.amanvilla.materialsstoke.model.LaborAgency
import com.amanvilla.materialsstoke.model.CANONICAL_AGENCY_ORDER
import com.amanvilla.materialsstoke.model.normalizeAgencyType
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amanvilla.materialsstoke.ui.theme.SafetyAmber
import com.amanvilla.materialsstoke.ui.theme.SafetyAmberDark

@Composable
fun AgenciesScreen(
    agencies: List<LaborAgency>,
    onAddAgency: (name: String, agencyType: String, trade: String, contactPerson: String, phone: String, hasSubTypes: Boolean, isEpoxy: Boolean, isOnlyKarigar: Boolean) -> Unit,
    onUpdateAgency: (LaborAgency) -> Unit,
    onToggleActive: (LaborAgency) -> Unit,
    onDeleteAgency: (LaborAgency) -> Unit,
    onResetDefaults: () -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedTypeFilter by remember { mutableStateOf("All") }
    var showAddDialog by remember { mutableStateOf(false) }
    var showResetConfirmDialog by remember { mutableStateOf(false) }
    var agencyToEdit by remember { mutableStateOf<LaborAgency?>(null) }
    var agencyToDelete by remember { mutableStateOf<LaborAgency?>(null) }

    val agencyTypes = listOf("All", "Contractors", "Tiles work agencies", "Plumbers", "Electrician", "Color/laafi", "Others")

    val filteredAgencies = remember(agencies, searchQuery, selectedTypeFilter) {
        agencies.filter { agency ->
            val matchesSearch = searchQuery.isBlank() ||
                agency.name.contains(searchQuery, ignoreCase = true) ||
                agency.agencyType.contains(searchQuery, ignoreCase = true) ||
                agency.trade.contains(searchQuery, ignoreCase = true)

            val matchesType = selectedTypeFilter == "All" || agency.agencyType.equals(selectedTypeFilter, ignoreCase = true)

            matchesSearch && matchesType
        }
    }

    val canonicalOrder = CANONICAL_AGENCY_ORDER

    val groupedAgencies = remember(filteredAgencies) {
        val rawGrouped = filteredAgencies.groupBy { normalizeAgencyType(it.agencyType) }
        val orderedMap = linkedMapOf<String, List<LaborAgency>>()
        canonicalOrder.forEach { cat ->
            rawGrouped[cat]?.let { orderedMap[cat] = it }
        }
        rawGrouped.forEach { (cat, list) ->
            if (cat !in orderedMap) orderedMap[cat] = list
        }
        orderedMap
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header & Search
            item {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "એજન્સી લિસ્ટ (${agencies.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 20.sp
                            )
                            Text(
                                text = "Sorted by Types of Agency",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.Gray
                            )
                        }

                        OutlinedButton(
                            onClick = { showResetConfirmDialog = true },
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset List", fontSize = 12.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search agency name or type...") },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Horizontal Type Filter Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        agencyTypes.forEach { type ->
                            val isSelected = selectedTypeFilter == type
                            Surface(
                                modifier = Modifier.clickable { selectedTypeFilter = type },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) SafetyAmberDark else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = when (type) {
                                        "All" -> "બધા (All)"
                                        "Contractors" -> "Contractors"
                                        "Tiles work agencies" -> "Tiles"
                                        "Plumbers" -> "Plumbers"
                                        "Electrician" -> "Electrician"
                                        "Color/laafi" -> "Color/Laafi"
                                        else -> "Others"
                                    },
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (filteredAgencies.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Engineering,
                                contentDescription = null,
                                tint = Color.Gray,
                                modifier = Modifier.size(44.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "કોઈ એજન્સી મળેલ નથી",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                groupedAgencies.forEach { (type, agencyList) ->
                    item {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                        ) {
                            Text(
                                text = when (type) {
                                    "Contractors" -> "🏗️ Contractors (કોન્ટ્રાક્ટર)"
                                    "Tiles work agencies" -> "🔲 Tiles work agencies (ટાઇલ્સ)"
                                    "Plumbers" -> "🔧 Plumbers (પ્લમ્બર્સ)"
                                    "Electrician" -> "⚡ Electrician (ઇલેક્ટ્રિશિયન)"
                                    "Color/laafi" -> "🎨 Color/laafi (કલર / લાફી)"
                                    else -> "🔨 Others (અન્ય)"
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    items(agencyList, key = { it.id }) { agency ->
                        ElevatedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(42.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (agency.isActive) SafetyAmber.copy(alpha = 0.2f)
                                                    else Color.LightGray.copy(alpha = 0.3f)
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                Icons.Default.Engineering,
                                                contentDescription = null,
                                                tint = if (agency.isActive) SafetyAmberDark else Color.Gray,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column {
                                            Text(
                                                text = agency.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 17.sp,
                                                color = if (agency.isActive) MaterialTheme.colorScheme.onSurface else Color.Gray
                                            )
                                            if (agency.trade.isNotBlank()) {
                                                Text(
                                                    text = agency.trade,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color.Gray
                                                )
                                            }
                                        }
                                    }

                                    // Active Toggle
                                    Column(horizontalAlignment = Alignment.End) {
                                        Switch(
                                            checked = agency.isActive,
                                            onCheckedChange = { onToggleActive(agency) },
                                            colors = SwitchDefaults.colors(
                                                checkedThumbColor = SafetyAmberDark,
                                                checkedTrackColor = SafetyAmber.copy(alpha = 0.4f)
                                            )
                                        )
                                        Text(
                                            text = if (agency.isActive) "Active" else "Inactive",
                                            fontSize = 10.sp,
                                            color = if (agency.isActive) SafetyAmberDark else Color.Gray,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                if (agency.contactPerson.isNotBlank() || agency.phone.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    Spacer(modifier = Modifier.height(8.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            if (agency.contactPerson.isNotBlank()) {
                                                Text(agency.contactPerson, fontSize = 12.sp, color = Color.Gray)
                                            }
                                            if (agency.phone.isNotBlank()) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.clickable {
                                                        val callIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${agency.phone}"))
                                                        context.startActivity(callIntent)
                                                    }
                                                ) {
                                                    Icon(Icons.Default.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(agency.phone, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                                }
                                            }
                                        }

                                        Row {
                                            IconButton(onClick = { agencyToEdit = agency }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                            }
                                            IconButton(onClick = { agencyToDelete = agency }, modifier = Modifier.size(32.dp)) {
                                                Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                } else {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        IconButton(onClick = { agencyToEdit = agency }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(onClick = { agencyToDelete = agency }, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }

        // Add Agency FAB
        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = SafetyAmberDark,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Agency")
        }
    }

    // Add Agency Dialog
    if (showAddDialog) {
        AgencyFormDialog(
            agency = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, agencyType, trade, contact, phone, hasSubTypes, isEpoxy, isOnlyKarigar ->
                onAddAgency(name, agencyType, trade, contact, phone, hasSubTypes, isEpoxy, isOnlyKarigar)
                showAddDialog = false
            }
        )
    }

    // Edit Agency Dialog
    agencyToEdit?.let { agency ->
        AgencyFormDialog(
            agency = agency,
            onDismiss = { agencyToEdit = null },
            onSave = { name, agencyType, trade, contact, phone, hasSubTypes, isEpoxy, isOnlyKarigar ->
                onUpdateAgency(
                    agency.copy(
                        name = name,
                        agencyType = agencyType,
                        trade = trade,
                        contactPerson = contact,
                        phone = phone,
                        hasSubTypes = hasSubTypes,
                        isEpoxyWaterproofing = isEpoxy,
                        isOnlyKarigar = isOnlyKarigar
                    )
                )
                agencyToEdit = null
            }
        )
    }

    // Delete Confirmation Dialog
    agencyToDelete?.let { agency ->
        AlertDialog(
            onDismissRequest = { agencyToDelete = null },
            title = { Text("Delete '${agency.name}'?") },
            text = {
                Text("Are you sure you want to remove this agency? Existing past daily attendance logs will remain.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAgency(agency)
                        agencyToDelete = null
                    }
                ) {
                    Text("Delete", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { agencyToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Reset Confirmation Dialog
    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            title = { Text("Reset to Default Agencies?") },
            text = {
                Text("This will restore the 24 standard construction agencies (Contractors, Tiles, Plumbers, Electricians, Color/Laafi, Others).")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetDefaults()
                        showResetConfirmDialog = false
                    }
                ) {
                    Text("Reset List", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgencyFormDialog(
    agency: LaborAgency? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        agencyType: String,
        trade: String,
        contactPerson: String,
        phone: String,
        hasSubTypes: Boolean,
        isEpoxy: Boolean,
        isOnlyKarigar: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf(agency?.name ?: "") }
    var agencyType by remember { mutableStateOf(agency?.agencyType ?: "Contractors") }
    var trade by remember { mutableStateOf(agency?.trade ?: "") }
    var contactPerson by remember { mutableStateOf(agency?.contactPerson ?: "") }
    var phone by remember { mutableStateOf(agency?.phone ?: "") }

    var isTypeMenuExpanded by remember { mutableStateOf(false) }
    val typeOptions = listOf(
        "Contractors" to "🏗️ Contractors (કોન્ટ્રાક્ટર)",
        "Plumbers" to "🔧 Plumbers (પ્લમ્બર્સ)",
        "Tiles work agencies" to "🔲 Tiles work agencies (ટાઇલ્સ)",
        "Electrician" to "⚡ Electrician (ઇલેક્ટ્રિશિયન)",
        "Color/laafi" to "🎨 Color/laafi (કલર / લાફી)",
        "Others" to "🔨 Others (અન્ય)"
    )

    val currentTypeLabel = typeOptions.find { it.first == agencyType }?.second ?: agencyType
    val hasSubTypes = agencyType == "Contractors"
    val isEpoxy = agencyType == "Others" && name.contains("ધ્રુવ")
    val isOnlyKarigar = agencyType == "Others" && name.contains("મોલ્ડિંગ")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (agency == null) "Add New Agency" else "Edit Agency", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Type Dropdown
                Text("Agency Group / Category (ગ્રુપ)", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                Spacer(modifier = Modifier.height(4.dp))
                ExposedDropdownMenuBox(
                    expanded = isTypeMenuExpanded,
                    onExpandedChange = { isTypeMenuExpanded = !isTypeMenuExpanded }
                ) {
                    OutlinedTextField(
                        value = currentTypeLabel,
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isTypeMenuExpanded) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = isTypeMenuExpanded,
                        onDismissRequest = { isTypeMenuExpanded = false }
                    ) {
                        typeOptions.forEach { (typeKey, typeLabel) ->
                            DropdownMenuItem(
                                text = { Text(typeLabel, fontWeight = FontWeight.Bold) },
                                onClick = {
                                    agencyType = typeKey
                                    isTypeMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Agency Name / નામ (e.g. નવિનભાઈ) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = trade,
                    onValueChange = { trade = it },
                    label = { Text("Trade Description / વિગત (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number / ફોન (Optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(name.trim(), agencyType, trade.trim(), contactPerson.trim(), phone.trim(), hasSubTypes, isEpoxy, isOnlyKarigar)
                    }
                },
                enabled = name.isNotBlank()
            ) {
                Text("Save Agency", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
