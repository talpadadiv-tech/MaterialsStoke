package com.amanvilla.materialsstoke.ui.screens.attendance

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amanvilla.materialsstoke.model.DailyLaborEntry
import com.amanvilla.materialsstoke.model.LaborAgency
import com.amanvilla.materialsstoke.ui.components.NumberKeypadInputDialog
import com.amanvilla.materialsstoke.ui.theme.LabourBlue
import com.amanvilla.materialsstoke.ui.theme.SafetyAmberDark
import com.amanvilla.materialsstoke.util.LunarCycleHelper

@Composable
fun AgencyEntryDialog(
    date: String = "",
    initialEntry: DailyLaborEntry? = null,
    availableAgencies: List<LaborAgency>,
    existingEntries: List<DailyLaborEntry> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        AgencyEntryScreen(
            date = date,
            initialEntry = initialEntry,
            availableAgencies = availableAgencies,
            existingEntries = existingEntries,
            onDismiss = onDismiss,
            onSave = onSave
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgencyEntryScreen(
    date: String = "",
    initialEntry: DailyLaborEntry? = null,
    availableAgencies: List<LaborAgency>,
    existingEntries: List<DailyLaborEntry> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (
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
    ) -> Unit
) {
    BackHandler(onBack = onDismiss)

    var selectedAgency by remember {
        mutableStateOf(
            if (initialEntry != null) {
                availableAgencies.find { it.id == initialEntry.agencyId }
                    ?: LaborAgency(
                        id = initialEntry.agencyId,
                        name = initialEntry.agencyName,
                        agencyType = initialEntry.agencyType
                    )
            } else {
                availableAgencies.firstOrNull()
            }
        )
    }

    var isDropdownExpanded by remember { mutableStateOf(false) }

    // Find if this agency already has attendance saved today
    val existingEntry = remember(selectedAgency?.id, existingEntries, initialEntry) {
        initialEntry ?: existingEntries.find { it.agencyId == selectedAgency?.id }
    }

    // Two modes when existing record exists:
    // isAddMode = true -> Counter represents extra workers to add (+1, +2...)
    // isAddMode = false -> Counter represents the absolute total
    var isAddMode by remember { mutableStateOf(existingEntry != null && initialEntry == null) }

    // Extra / incremental counts (used in isAddMode)
    var extraKarigar by remember { mutableIntStateOf(0) }
    var extraMajur by remember { mutableIntStateOf(0) }
    var extraSaliyaKarigar by remember { mutableIntStateOf(0) }
    var extraSaliyaMajur by remember { mutableIntStateOf(0) }
    var extraSentingKarigar by remember { mutableIntStateOf(0) }
    var extraSentingMajur by remember { mutableIntStateOf(0) }
    var extraEpoxy by remember { mutableIntStateOf(0) }
    var extraWaterproofing by remember { mutableIntStateOf(0) }

    // Absolute counts (used when isAddMode is false or no existing entry)
    var directKarigar by remember { mutableIntStateOf(existingEntry?.karigarCount ?: 0) }
    var directMajur by remember { mutableIntStateOf(existingEntry?.majurCount ?: 0) }
    var directSaliyaKarigar by remember { mutableIntStateOf(existingEntry?.saliyaKarigarCount ?: 0) }
    var directSaliyaMajur by remember { mutableIntStateOf(existingEntry?.saliyaMajurCount ?: 0) }
    var directSentingKarigar by remember { mutableIntStateOf(existingEntry?.sentingKarigarCount ?: 0) }
    var directSentingMajur by remember { mutableIntStateOf(existingEntry?.sentingMajurCount ?: 0) }
    var directEpoxy by remember { mutableIntStateOf(existingEntry?.epoxyCount ?: 0) }
    var directWaterproofing by remember { mutableIntStateOf(existingEntry?.waterproofingCount ?: 0) }

    var locationOrTask by remember { mutableStateOf(existingEntry?.locationOrTask ?: "") }
    var remarks by remember { mutableStateOf(existingEntry?.remarks ?: "") }

    // When agency changes in dropdown (Add flow only), reset or sync counts
    LaunchedEffect(selectedAgency?.id) {
        if (initialEntry != null) return@LaunchedEffect
        val existing = existingEntries.find { it.agencyId == selectedAgency?.id }
        extraKarigar = 0
        extraMajur = 0
        extraSaliyaKarigar = 0
        extraSaliyaMajur = 0
        extraSentingKarigar = 0
        extraSentingMajur = 0
        extraEpoxy = 0
        extraWaterproofing = 0

        if (existing != null) {
            isAddMode = true
            directKarigar = existing.karigarCount
            directMajur = existing.majurCount
            directSaliyaKarigar = existing.saliyaKarigarCount
            directSaliyaMajur = existing.saliyaMajurCount
            directSentingKarigar = existing.sentingKarigarCount
            directSentingMajur = existing.sentingMajurCount
            directEpoxy = existing.epoxyCount
            directWaterproofing = existing.waterproofingCount
            locationOrTask = existing.locationOrTask
            remarks = existing.remarks
        } else {
            isAddMode = false
            directKarigar = 0
            directMajur = 0
            directSaliyaKarigar = 0
            directSaliyaMajur = 0
            directSentingKarigar = 0
            directSentingMajur = 0
            directEpoxy = 0
            directWaterproofing = 0
            locationOrTask = ""
            remarks = ""
        }
    }

    val agency = selectedAgency
    val isContractor = agency?.hasSubTypes == true || agency?.agencyType == "Contractors"
    val isEpoxy = agency?.isEpoxyWaterproofing == true || agency?.name?.contains("ધ્રુવ") == true
    val isOnlyKarigar = agency?.isOnlyKarigar == true || agency?.name?.contains("મોલ્ડિંગ") == true

    // Computed Final Totals to be saved
    val finalKarigar = if (isAddMode && existingEntry != null) (existingEntry.karigarCount + extraKarigar) else directKarigar
    val finalMajur = if (isAddMode && existingEntry != null) (existingEntry.majurCount + extraMajur) else directMajur
    val finalSaliyaKarigar = if (isAddMode && existingEntry != null) (existingEntry.saliyaKarigarCount + extraSaliyaKarigar) else directSaliyaKarigar
    val finalSaliyaMajur = if (isAddMode && existingEntry != null) (existingEntry.saliyaMajurCount + extraSaliyaMajur) else directSaliyaMajur
    val finalSentingKarigar = if (isAddMode && existingEntry != null) (existingEntry.sentingKarigarCount + extraSentingKarigar) else directSentingKarigar
    val finalSentingMajur = if (isAddMode && existingEntry != null) (existingEntry.sentingMajurCount + extraSentingMajur) else directSentingMajur
    val finalEpoxy = if (isAddMode && existingEntry != null) (existingEntry.epoxyCount + extraEpoxy) else directEpoxy
    val finalWaterproofing = if (isAddMode && existingEntry != null) (existingEntry.waterproofingCount + extraWaterproofing) else directWaterproofing

    val totalKarigarWorkers = finalKarigar + finalSaliyaKarigar + finalSentingKarigar + finalEpoxy
    val totalMajurWorkers = finalMajur + finalSaliyaMajur + finalSentingMajur + finalWaterproofing
    val grandTotalWorkers = totalKarigarWorkers + totalMajurWorkers

    val performSave = {
        selectedAgency?.let { ag ->
            onSave(
                ag.id,
                ag.name,
                ag.agencyType,
                finalKarigar,
                finalMajur,
                finalSaliyaKarigar,
                finalSaliyaMajur,
                finalSentingKarigar,
                finalSentingMajur,
                finalEpoxy,
                finalWaterproofing,
                locationOrTask.trim(),
                remarks.trim()
            )
            onDismiss()
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (initialEntry == null) "દૈનિક હાજરી ઉમેરો (Add Entry)" else "હાજરી સુધારો (Edit Entry)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitleText = when {
                            date.isNotBlank() -> LunarCycleHelper.formatDateForDisplay(date)
                            initialEntry != null -> initialEntry.agencyName
                            else -> "Add Daily Agency Labor"
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onDismiss, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Close", modifier = Modifier.size(24.dp))
                    }
                },
                actions = {
                    Button(
                        onClick = { performSave() },
                        enabled = selectedAgency != null,
                        colors = ButtonDefaults.buttonColors(containerColor = SafetyAmberDark, contentColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .height(38.dp)
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save", fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 1)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 16.dp,
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "સાચવવાનો કુલ: ",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$grandTotalWorkers",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("કારીગર: ", fontSize = 12.sp, color = SafetyAmberDark, fontWeight = FontWeight.Medium)
                                Text("$totalKarigarWorkers", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SafetyAmberDark)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("મજૂર: ", fontSize = 12.sp, color = LabourBlue, fontWeight = FontWeight.Medium)
                                Text("$totalMajurWorkers", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = LabourBlue)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(0.35f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("Cancel", fontWeight = FontWeight.SemiBold, maxLines = 1)
                        }

                        Button(
                            onClick = { performSave() },
                            enabled = selectedAgency != null,
                            modifier = Modifier
                                .weight(0.65f)
                                .height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SafetyAmberDark,
                                contentColor = Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                        ) {
                            Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Save Entry ($grandTotalWorkers)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // 1. Agency Selector Dropdown or Fixed Header
            if (initialEntry == null) {
                Text(
                    text = "Select Agency / એજન્સી પસંદ કરો",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))

                ExposedDropdownMenuBox(
                    expanded = isDropdownExpanded,
                    onExpandedChange = { isDropdownExpanded = !isDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedAgency?.name ?: "Choose an agency",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = isDropdownExpanded) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = isDropdownExpanded,
                        onDismissRequest = { isDropdownExpanded = false }
                    ) {
                        var lastType = ""
                        availableAgencies.forEach { ag ->
                            if (ag.agencyType != lastType) {
                                lastType = ag.agencyType
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = lastType,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            DropdownMenuItem(
                                text = {
                                    val hasEntry = existingEntries.any { it.agencyId == ag.id }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(ag.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        if (hasEntry) {
                                            Surface(
                                                color = SafetyAmberDark.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    "હાજર",
                                                    fontSize = 10.sp,
                                                    color = SafetyAmberDark,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                },
                                onClick = {
                                    selectedAgency = ag
                                    isDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = selectedAgency?.agencyType ?: initialEntry.agencyType,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = selectedAgency?.name ?: initialEntry.agencyName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 2. Existing Attendance Notice Banner (if already recorded today)
            if (existingEntry != null) {
                Surface(
                    color = SafetyAmberDark.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SafetyAmberDark.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📌 આજની સેવ થયેલ હાજરી:",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = SafetyAmberDark
                            )
                            Text(
                                text = "કુલ: ${existingEntry.totalWorkers}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = SafetyAmberDark
                            )
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "હાલમાં સેવ છે: ${existingEntry.totalKarigar} કારીગર, ${existingEntry.totalMajur} મજૂર",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Clean full-width mode toggle without text collision or wrapping
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { isAddMode = true },
                                shape = RoundedCornerShape(6.dp),
                                color = if (isAddMode) SafetyAmberDark else Color.Transparent
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "+ વધારાના ઉમેરો",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAddMode) Color.White else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Add More",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (isAddMode) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        isAddMode = false
                                        directKarigar = existingEntry.karigarCount + extraKarigar
                                        directMajur = existingEntry.majurCount + extraMajur
                                        directSaliyaKarigar = existingEntry.saliyaKarigarCount + extraSaliyaKarigar
                                        directSaliyaMajur = existingEntry.saliyaMajurCount + extraSaliyaMajur
                                        directSentingKarigar = existingEntry.sentingKarigarCount + extraSentingKarigar
                                        directSentingMajur = existingEntry.sentingMajurCount + extraSentingMajur
                                        directEpoxy = existingEntry.epoxyCount + extraEpoxy
                                        directWaterproofing = existingEntry.waterproofingCount + extraWaterproofing
                                    },
                                shape = RoundedCornerShape(6.dp),
                                color = if (!isAddMode) SafetyAmberDark else Color.Transparent
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = "કુલ સંખ્યા સેટ કરો",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!isAddMode) Color.White else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "Set Total",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (!isAddMode) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // 3. Counter Rows
            if (isContractor) {
                ContractorGroupCard(title = "1. સામાન્ય કારીગર & મજૂર") {
                    LaborCounterRow(
                        label = "કારીગર",
                        count = if (isAddMode) extraKarigar else directKarigar,
                        accentColor = SafetyAmberDark,
                        icon = Icons.Default.Engineering,
                        isAddMode = isAddMode
                    ) {
                        if (isAddMode) extraKarigar = it else directKarigar = it
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LaborCounterRow(
                        label = "મજૂર",
                        count = if (isAddMode) extraMajur else directMajur,
                        accentColor = LabourBlue,
                        icon = Icons.Default.Handyman,
                        isAddMode = isAddMode
                    ) {
                        if (isAddMode) extraMajur = it else directMajur = it
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                ContractorGroupCard(title = "2. સળિયા કારીગર & મજૂર") {
                    LaborCounterRow(
                        label = "સળિયા કારીગર",
                        count = if (isAddMode) extraSaliyaKarigar else directSaliyaKarigar,
                        accentColor = SafetyAmberDark,
                        icon = Icons.Default.Engineering,
                        isAddMode = isAddMode
                    ) {
                        if (isAddMode) extraSaliyaKarigar = it else directSaliyaKarigar = it
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LaborCounterRow(
                        label = "સળિયા મજૂર",
                        count = if (isAddMode) extraSaliyaMajur else directSaliyaMajur,
                        accentColor = LabourBlue,
                        icon = Icons.Default.Handyman,
                        isAddMode = isAddMode
                    ) {
                        if (isAddMode) extraSaliyaMajur = it else directSaliyaMajur = it
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                ContractorGroupCard(title = "3. સેન્ટીંગ કારીગર & મજૂર") {
                    LaborCounterRow(
                        label = "સેન્ટીંગ કારીગર",
                        count = if (isAddMode) extraSentingKarigar else directSentingKarigar,
                        accentColor = SafetyAmberDark,
                        icon = Icons.Default.Engineering,
                        isAddMode = isAddMode
                    ) {
                        if (isAddMode) extraSentingKarigar = it else directSentingKarigar = it
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LaborCounterRow(
                        label = "સેન્ટીંગ મજૂર",
                        count = if (isAddMode) extraSentingMajur else directSentingMajur,
                        accentColor = LabourBlue,
                        icon = Icons.Default.Handyman,
                        isAddMode = isAddMode
                    ) {
                        if (isAddMode) extraSentingMajur = it else directSentingMajur = it
                    }
                }
            } else if (isEpoxy) {
                ContractorGroupCard(title = "Epoxy & Waterproofing") {
                    LaborCounterRow(
                        label = "Epoxy",
                        count = if (isAddMode) extraEpoxy else directEpoxy,
                        accentColor = SafetyAmberDark,
                        icon = Icons.Default.Engineering,
                        isAddMode = isAddMode
                    ) {
                        if (isAddMode) extraEpoxy = it else directEpoxy = it
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    LaborCounterRow(
                        label = "Waterproofing",
                        count = if (isAddMode) extraWaterproofing else directWaterproofing,
                        accentColor = LabourBlue,
                        icon = Icons.Default.Handyman,
                        isAddMode = isAddMode
                    ) {
                        if (isAddMode) extraWaterproofing = it else directWaterproofing = it
                    }
                }
            } else if (isOnlyKarigar) {
                LaborCounterRow(
                    label = "કારીગર (Karigar)",
                    count = if (isAddMode) extraKarigar else directKarigar,
                    accentColor = SafetyAmberDark,
                    icon = Icons.Default.Engineering,
                    isAddMode = isAddMode
                ) {
                    if (isAddMode) extraKarigar = it else directKarigar = it
                }
            } else {
                LaborCounterRow(
                    label = "કારીગર (Karigar)",
                    count = if (isAddMode) extraKarigar else directKarigar,
                    accentColor = SafetyAmberDark,
                    icon = Icons.Default.Engineering,
                    isAddMode = isAddMode
                ) {
                    if (isAddMode) extraKarigar = it else directKarigar = it
                }
                Spacer(modifier = Modifier.height(8.dp))
                LaborCounterRow(
                    label = "મજૂર (Majur)",
                    count = if (isAddMode) extraMajur else directMajur,
                    accentColor = LabourBlue,
                    icon = Icons.Default.Handyman,
                    isAddMode = isAddMode
                ) {
                    if (isAddMode) extraMajur = it else directMajur = it
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. Work Location / Task
            OutlinedTextField(
                value = locationOrTask,
                onValueChange = { locationOrTask = it },
                label = { Text("Work Location / કામની જગ્યા (Optional)", fontSize = 12.sp) },
                placeholder = { Text("e.g. Tower A Slab, Basement", fontSize = 12.sp) },
                leadingIcon = { Icon(Icons.Default.Place, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 5. Remarks
            OutlinedTextField(
                value = remarks,
                onValueChange = { remarks = it },
                label = { Text("Remarks / નોંધ (Optional)", fontSize = 12.sp) },
                placeholder = { Text("e.g. 1 મજૂર બપોરે 11 વાગ્યે આવ્યો", fontSize = 12.sp) },
                singleLine = true,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ContractorGroupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
fun LaborCounterRow(
    label: String,
    count: Int,
    accentColor: Color,
    icon: ImageVector,
    isAddMode: Boolean = false,
    onCountChange: (Int) -> Unit
) {
    var showNumberKeypad by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            1.dp,
            if (count > 0) accentColor.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant
        ),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(17.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = label,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isAddMode) {
                        Text(
                            text = "+ વધારાના ઉમેરો",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = accentColor,
                            maxLines = 1
                        )
                    }
                }
            }

            // Stepper controls - Minus on left, clickable number box in center, Plus on right
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledIconButton(
                    onClick = { onCountChange((count - 1).coerceAtLeast(0)) },
                    enabled = count > 0,
                    modifier = Modifier.size(38.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Decrease", modifier = Modifier.size(18.dp))
                }

                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showNumberKeypad = true }
                        .border(
                            1.5.dp,
                            if (count > 0) accentColor else MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(8.dp)
                        ),
                    color = if (count > 0) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Box(
                        modifier = Modifier
                            .width(54.dp)
                            .height(38.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$count",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 17.sp,
                            color = if (count > 0) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                FilledIconButton(
                    onClick = { onCountChange(count + 1) },
                    modifier = Modifier.size(38.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = accentColor,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    if (showNumberKeypad) {
        NumberKeypadInputDialog(
            title = if (isAddMode) "+ વધારાના $label" else label,
            initialValue = count,
            accentColor = accentColor,
            onDismiss = { showNumberKeypad = false },
            onConfirm = { newCount ->
                onCountChange(newCount)
                showNumberKeypad = false
            }
        )
    }
}
