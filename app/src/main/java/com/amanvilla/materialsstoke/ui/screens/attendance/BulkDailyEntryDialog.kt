package com.amanvilla.materialsstoke.ui.screens.attendance

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.foundation.clickable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amanvilla.materialsstoke.model.LaborAgency
import com.amanvilla.materialsstoke.model.CANONICAL_AGENCY_ORDER
import com.amanvilla.materialsstoke.model.DailyLaborEntry
import com.amanvilla.materialsstoke.model.normalizeAgencyType
import com.amanvilla.materialsstoke.ui.components.NumberKeypadInputDialog
import com.amanvilla.materialsstoke.ui.theme.LabourBlue
import com.amanvilla.materialsstoke.ui.theme.SafetyAmberDark
import com.amanvilla.materialsstoke.util.LunarCycleHelper

data class KeypadInputData(
    val title: String,
    val subtitle: String,
    val currentValue: Int,
    val accentColor: Color,
    val onSave: (Int) -> Unit
)

@Composable
fun BulkDailyEntryDialog(
    date: String,
    agencies: List<LaborAgency>,
    existingEntries: List<DailyLaborEntry>,
    onDismiss: () -> Unit,
    onSaveAll: (List<DailyLaborEntry>) -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BulkDailyEntryScreen(
            date = date,
            agencies = agencies,
            existingEntries = existingEntries,
            onDismiss = onDismiss,
            onSaveAll = onSaveAll
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BulkDailyEntryScreen(
    date: String,
    agencies: List<LaborAgency>,
    existingEntries: List<DailyLaborEntry>,
    onDismiss: () -> Unit,
    onSaveAll: (List<DailyLaborEntry>) -> Unit
) {
    BackHandler(onBack = onDismiss)

    // Maps to hold counts per agencyId
    val karigarMap = remember {
        mutableStateMapOf<String, Int>().apply {
            agencies.forEach { agency ->
                val existing = existingEntries.find { it.agencyId == agency.id }
                put(agency.id, existing?.karigarCount ?: 0)
            }
        }
    }

    val majurMap = remember {
        mutableStateMapOf<String, Int>().apply {
            agencies.forEach { agency ->
                val existing = existingEntries.find { it.agencyId == agency.id }
                put(agency.id, existing?.majurCount ?: 0)
            }
        }
    }

    val saliyaKarigarMap = remember {
        mutableStateMapOf<String, Int>().apply {
            agencies.forEach { agency ->
                val existing = existingEntries.find { it.agencyId == agency.id }
                put(agency.id, existing?.saliyaKarigarCount ?: 0)
            }
        }
    }

    val saliyaMajurMap = remember {
        mutableStateMapOf<String, Int>().apply {
            agencies.forEach { agency ->
                val existing = existingEntries.find { it.agencyId == agency.id }
                put(agency.id, existing?.saliyaMajurCount ?: 0)
            }
        }
    }

    val sentingKarigarMap = remember {
        mutableStateMapOf<String, Int>().apply {
            agencies.forEach { agency ->
                val existing = existingEntries.find { it.agencyId == agency.id }
                put(agency.id, existing?.sentingKarigarCount ?: 0)
            }
        }
    }

    val sentingMajurMap = remember {
        mutableStateMapOf<String, Int>().apply {
            agencies.forEach { agency ->
                val existing = existingEntries.find { it.agencyId == agency.id }
                put(agency.id, existing?.sentingMajurCount ?: 0)
            }
        }
    }

    val epoxyMap = remember {
        mutableStateMapOf<String, Int>().apply {
            agencies.forEach { agency ->
                val existing = existingEntries.find { it.agencyId == agency.id }
                put(agency.id, existing?.epoxyCount ?: 0)
            }
        }
    }

    val waterproofingMap = remember {
        mutableStateMapOf<String, Int>().apply {
            agencies.forEach { agency ->
                val existing = existingEntries.find { it.agencyId == agency.id }
                put(agency.id, existing?.waterproofingCount ?: 0)
            }
        }
    }

    var keypadDialogData by remember { mutableStateOf<KeypadInputData?>(null) }

    // Totals
    val totalKarigar = karigarMap.values.sum() + saliyaKarigarMap.values.sum() + sentingKarigarMap.values.sum() + epoxyMap.values.sum()
    val totalMajur = majurMap.values.sum() + saliyaMajurMap.values.sum() + sentingMajurMap.values.sum() + waterproofingMap.values.sum()
    val grandTotal = totalKarigar + totalMajur

    // Group agencies by Type in canonical category order
    val canonicalOrder = CANONICAL_AGENCY_ORDER
    val groupedAgencies = remember(agencies) {
        val rawGrouped = agencies.groupBy { normalizeAgencyType(it.agencyType) }
        val orderedMap = linkedMapOf<String, List<LaborAgency>>()
        canonicalOrder.forEach { cat ->
            rawGrouped[cat]?.let { orderedMap[cat] = it }
        }
        rawGrouped.forEach { (cat, list) ->
            if (cat !in orderedMap) orderedMap[cat] = list
        }
        orderedMap
    }

    val performSave = {
        val entriesToSave = agencies.mapNotNull { agency ->
            val karigar = karigarMap[agency.id] ?: 0
            val majur = majurMap[agency.id] ?: 0
            val saliyaK = saliyaKarigarMap[agency.id] ?: 0
            val saliyaM = saliyaMajurMap[agency.id] ?: 0
            val sentingK = sentingKarigarMap[agency.id] ?: 0
            val sentingM = sentingMajurMap[agency.id] ?: 0
            val epoxy = epoxyMap[agency.id] ?: 0
            val waterpr = waterproofingMap[agency.id] ?: 0

            val agencyTotal = karigar + majur + saliyaK + saliyaM + sentingK + sentingM + epoxy + waterpr

            if (agencyTotal > 0) {
                val existing = existingEntries.find { it.agencyId == agency.id }
                DailyLaborEntry(
                    id = existing?.id ?: "",
                    date = date,
                    agencyId = agency.id,
                    agencyName = agency.name,
                    agencyType = agency.agencyType,
                    karigarCount = karigar,
                    majurCount = majur,
                    saliyaKarigarCount = saliyaK,
                    saliyaMajurCount = saliyaM,
                    sentingKarigarCount = sentingK,
                    sentingMajurCount = sentingM,
                    epoxyCount = epoxy,
                    waterproofingCount = waterpr,
                    locationOrTask = existing?.locationOrTask ?: "",
                    remarks = existing?.remarks ?: ""
                )
            } else null
        }
        onSaveAll(entriesToSave)
        onDismiss()
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "દૈનિક હાજરી પત્રક (Daily Sheet)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            LunarCycleHelper.formatDateForDisplay(date),
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        onClick = performSave,
                        colors = ButtonDefaults.buttonColors(containerColor = SafetyAmberDark, contentColor = Color.White),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.padding(end = 8.dp).height(38.dp)
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save All", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
                    // Summary Row: Grand Total + Karigar + Majur
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "કુલ વર્કર્સ: ",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "$grandTotal",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("કારીગર: ", fontSize = 12.sp, color = SafetyAmberDark, fontWeight = FontWeight.Medium)
                                Text("$totalKarigar", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SafetyAmberDark)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("મજૂર: ", fontSize = 12.sp, color = LabourBlue, fontWeight = FontWeight.Medium)
                                Text("$totalMajur", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = LabourBlue)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Highly visible, reliable Save Button designed for all phones including Samsung S24 FE
                    Button(
                        onClick = performSave,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SafetyAmberDark,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
                    ) {
                        Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Save All Attendance / હાજરી સાચવો",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            groupedAgencies.forEach { (type, agencyList) ->
                // Section Header for Agency Type - Compact & sleek
                item {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp)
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
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                items(agencyList, key = { it.id }) { agency ->
                    val isContractor = agency.hasSubTypes || agency.agencyType == "Contractors"
                    val isEpoxy = agency.isEpoxyWaterproofing || agency.name.contains("ધ્રુવ")
                    val isOnlyKarigar = agency.isOnlyKarigar || agency.name.contains("મોલ્ડિંગ")

                    val k = karigarMap[agency.id] ?: 0
                    val m = majurMap[agency.id] ?: 0
                    val saliyaK = saliyaKarigarMap[agency.id] ?: 0
                    val saliyaM = saliyaMajurMap[agency.id] ?: 0
                    val sentingK = sentingKarigarMap[agency.id] ?: 0
                    val sentingM = sentingMajurMap[agency.id] ?: 0
                    val epoxy = epoxyMap[agency.id] ?: 0
                    val waterpr = waterproofingMap[agency.id] ?: 0

                    val agencyTotal = k + m + saliyaK + saliyaM + sentingK + sentingM + epoxy + waterpr

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (agencyTotal > 0) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
                        ),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            if (agencyTotal > 0) SafetyAmberDark.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                            // Header: Agency Name + Total (Always visible at top of EVERY agency card!)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = agency.name,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (agency.trade.isNotBlank()) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "• ${agency.trade}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (agencyTotal > 0) SafetyAmberDark else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "Total ($agencyTotal)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = if (agencyTotal > 0) Color.White else Color.Gray,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            if (isContractor) {

                                // Compact 3 rows for Contractor
                                ContractorSubRow(
                                    title = "સામાન્ય",
                                    count1 = k,
                                    onMinus1 = { if (k > 0) karigarMap[agency.id] = k - 1 },
                                    onPlus1 = { karigarMap[agency.id] = k + 1 },
                                    onNumber1Click = {
                                        keypadDialogData = KeypadInputData(
                                            title = "${agency.name} - સામાન્ય કારીગર",
                                            subtitle = "કારીગર સંખ્યા (Karigar)",
                                            currentValue = k,
                                            accentColor = SafetyAmberDark,
                                            onSave = { karigarMap[agency.id] = it }
                                        )
                                    },
                                    count2 = m,
                                    onMinus2 = { if (m > 0) majurMap[agency.id] = m - 1 },
                                    onPlus2 = { majurMap[agency.id] = m + 1 },
                                    onNumber2Click = {
                                        keypadDialogData = KeypadInputData(
                                            title = "${agency.name} - સામાન્ય મજૂર",
                                            subtitle = "મજૂર સંખ્યા (Labour)",
                                            currentValue = m,
                                            accentColor = LabourBlue,
                                            onSave = { majurMap[agency.id] = it }
                                        )
                                    }
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                ContractorSubRow(
                                    title = "સળિયા",
                                    count1 = saliyaK,
                                    onMinus1 = { if (saliyaK > 0) saliyaKarigarMap[agency.id] = saliyaK - 1 },
                                    onPlus1 = { saliyaKarigarMap[agency.id] = saliyaK + 1 },
                                    onNumber1Click = {
                                        keypadDialogData = KeypadInputData(
                                            title = "${agency.name} - સળિયા કારીગર",
                                            subtitle = "સળિયા કારીગર સંખ્યા",
                                            currentValue = saliyaK,
                                            accentColor = SafetyAmberDark,
                                            onSave = { saliyaKarigarMap[agency.id] = it }
                                        )
                                    },
                                    count2 = saliyaM,
                                    onMinus2 = { if (saliyaM > 0) saliyaMajurMap[agency.id] = saliyaM - 1 },
                                    onPlus2 = { saliyaMajurMap[agency.id] = saliyaM + 1 },
                                    onNumber2Click = {
                                        keypadDialogData = KeypadInputData(
                                            title = "${agency.name} - સળિયા મજૂર",
                                            subtitle = "સળિયા મજૂર સંખ્યા",
                                            currentValue = saliyaM,
                                            accentColor = LabourBlue,
                                            onSave = { saliyaMajurMap[agency.id] = it }
                                        )
                                    }
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                ContractorSubRow(
                                    title = "સેન્ટીંગ",
                                    count1 = sentingK,
                                    onMinus1 = { if (sentingK > 0) sentingKarigarMap[agency.id] = sentingK - 1 },
                                    onPlus1 = { sentingKarigarMap[agency.id] = sentingK + 1 },
                                    onNumber1Click = {
                                        keypadDialogData = KeypadInputData(
                                            title = "${agency.name} - સેન્ટીંગ કારીગર",
                                            subtitle = "સેન્ટીંગ કારીગર સંખ્યા",
                                            currentValue = sentingK,
                                            accentColor = SafetyAmberDark,
                                            onSave = { sentingKarigarMap[agency.id] = it }
                                        )
                                    },
                                    count2 = sentingM,
                                    onMinus2 = { if (sentingM > 0) sentingMajurMap[agency.id] = sentingM - 1 },
                                    onPlus2 = { sentingMajurMap[agency.id] = sentingM + 1 },
                                    onNumber2Click = {
                                        keypadDialogData = KeypadInputData(
                                            title = "${agency.name} - સેન્ટીંગ મજૂર",
                                            subtitle = "સેન્ટીંગ મજૂર સંખ્યા",
                                            currentValue = sentingM,
                                            accentColor = LabourBlue,
                                            onSave = { sentingMajurMap[agency.id] = it }
                                        )
                                    }
                                )
                            } else if (isEpoxy) {
                                // Dhruvbhai: Epoxy & Waterproofing
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MiniStepper(
                                        label = "Epoxy",
                                        count = epoxy,
                                        accentColor = SafetyAmberDark,
                                        onMinus = { if (epoxy > 0) epoxyMap[agency.id] = epoxy - 1 },
                                        onPlus = { epoxyMap[agency.id] = epoxy + 1 },
                                        onNumberClick = {
                                            keypadDialogData = KeypadInputData(
                                                title = "${agency.name} - Epoxy",
                                                subtitle = "Epoxy સંખ્યા",
                                                currentValue = epoxy,
                                                accentColor = SafetyAmberDark,
                                                onSave = { epoxyMap[agency.id] = it }
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                    MiniStepper(
                                        label = "Waterpr",
                                        count = waterpr,
                                        accentColor = LabourBlue,
                                        onMinus = { if (waterpr > 0) waterproofingMap[agency.id] = waterpr - 1 },
                                        onPlus = { waterproofingMap[agency.id] = waterpr + 1 },
                                        onNumberClick = {
                                            keypadDialogData = KeypadInputData(
                                                title = "${agency.name} - Waterproofing",
                                                subtitle = "Waterproofing સંખ્યા",
                                                currentValue = waterpr,
                                                accentColor = LabourBlue,
                                                onSave = { waterproofingMap[agency.id] = it }
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            } else if (isOnlyKarigar) {
                                // Budhraj Molding: કારીગર
                                MiniStepper(
                                    label = "કારીગર",
                                    count = k,
                                    accentColor = SafetyAmberDark,
                                    onMinus = { if (k > 0) karigarMap[agency.id] = k - 1 },
                                    onPlus = { karigarMap[agency.id] = k + 1 },
                                    onNumberClick = {
                                        keypadDialogData = KeypadInputData(
                                            title = "${agency.name} - કારીગર",
                                            subtitle = "કારીગર સંખ્યા (Karigar)",
                                            currentValue = k,
                                            accentColor = SafetyAmberDark,
                                            onSave = { karigarMap[agency.id] = it }
                                        )
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                // Regular Agency: Two equal-width steppers that fit perfectly on all screens
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MiniStepper(
                                        label = "કારીગર",
                                        count = k,
                                        accentColor = SafetyAmberDark,
                                        onMinus = { if (k > 0) karigarMap[agency.id] = k - 1 },
                                        onPlus = { karigarMap[agency.id] = k + 1 },
                                        onNumberClick = {
                                            keypadDialogData = KeypadInputData(
                                                title = "${agency.name} - કારીગર",
                                                subtitle = "કારીગર સંખ્યા (Karigar)",
                                                currentValue = k,
                                                accentColor = SafetyAmberDark,
                                                onSave = { karigarMap[agency.id] = it }
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )

                                    MiniStepper(
                                        label = "મજૂર",
                                        count = m,
                                        accentColor = LabourBlue,
                                        onMinus = { if (m > 0) majurMap[agency.id] = m - 1 },
                                        onPlus = { majurMap[agency.id] = m + 1 },
                                        onNumberClick = {
                                            keypadDialogData = KeypadInputData(
                                                title = "${agency.name} - મજૂર",
                                                subtitle = "મજૂર સંખ્યા (Labour)",
                                                currentValue = m,
                                                accentColor = LabourBlue,
                                                onSave = { majurMap[agency.id] = it }
                                            )
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    keypadDialogData?.let { data ->
        NumberKeypadInputDialog(
            title = data.title,
            subtitle = data.subtitle,
            initialValue = data.currentValue,
            accentColor = data.accentColor,
            onDismiss = { keypadDialogData = null },
            onConfirm = { count ->
                data.onSave(count)
                keypadDialogData = null
            }
        )
    }
}

@Composable
private fun ContractorSubRow(
    title: String,
    count1: Int,
    onMinus1: () -> Unit,
    onPlus1: () -> Unit,
    onNumber1Click: () -> Unit,
    count2: Int,
    onMinus2: () -> Unit,
    onPlus2: () -> Unit,
    onNumber2Click: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.width(52.dp)
        ) {
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 3.dp, vertical = 4.dp)
            )
        }

        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            MiniStepper(
                label = "કારીગર",
                count = count1,
                accentColor = SafetyAmberDark,
                onMinus = onMinus1,
                onPlus = onPlus1,
                onNumberClick = onNumber1Click,
                modifier = Modifier.weight(1f)
            )

            MiniStepper(
                label = "મજૂર",
                count = count2,
                accentColor = LabourBlue,
                onMinus = onMinus2,
                onPlus = onPlus2,
                onNumberClick = onNumber2Click,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun MiniStepper(
    label: String,
    count: Int,
    accentColor: Color,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onNumberClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (count > 0) accentColor.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Minus button on the far left - well separated from plus!
            FilledIconButton(
                onClick = onMinus,
                enabled = count > 0,
                modifier = Modifier.size(28.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    disabledContentColor = Color.Gray.copy(alpha = 0.3f)
                )
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease", modifier = Modifier.size(14.dp))
            }

            // Center number box - touchable to open direct numeric keypad!
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(5.dp))
                    .clickable { onNumberClick() }
                    .background(if (count > 0) accentColor.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .border(1.dp, if (count > 0) accentColor.copy(alpha = 0.4f) else Color.Transparent, RoundedCornerShape(5.dp))
                    .padding(vertical = 3.dp),
                color = Color.Transparent
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$label:",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (count > 0) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "$count",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = if (count > 0) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            // Plus button on the far right - well separated from minus!
            FilledIconButton(
                onClick = onPlus,
                modifier = Modifier.size(28.dp),
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = accentColor,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(14.dp))
            }
        }
    }
}
