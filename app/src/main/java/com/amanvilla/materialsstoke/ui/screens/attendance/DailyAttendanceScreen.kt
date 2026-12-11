package com.amanvilla.materialsstoke.ui.screens.attendance

import android.app.DatePickerDialog
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import com.amanvilla.materialsstoke.ui.components.NumberKeypadInputDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amanvilla.materialsstoke.model.LaborAgency
import com.amanvilla.materialsstoke.model.DailyLaborEntry
import com.amanvilla.materialsstoke.model.CANONICAL_AGENCY_ORDER
import com.amanvilla.materialsstoke.model.normalizeAgencyType
import com.amanvilla.materialsstoke.ui.theme.LabourBlue
import com.amanvilla.materialsstoke.ui.theme.NavyDark
import com.amanvilla.materialsstoke.ui.theme.SafetyAmber
import com.amanvilla.materialsstoke.ui.theme.SafetyAmberDark
import com.amanvilla.materialsstoke.util.LunarCycleHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@Composable
fun DailyAttendanceScreen(
    selectedDate: String,
    dailyEntries: List<DailyLaborEntry>,
    activeAgencies: List<LaborAgency>,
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
    onShareJpg: () -> Unit,
    onShareWhatsAppText: () -> Unit = {},
    onOpenBulkSheet: (() -> Unit)? = null,
    onOpenAgencyEntry: ((DailyLaborEntry?) -> Unit)? = null,
    onQuickIncrement: (DailyLaborEntry, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    var showSingleEntryDialog by remember { mutableStateOf(false) }
    var showBulkSheetDialog by remember { mutableStateOf(false) }
    var entryToEdit by remember { mutableStateOf<DailyLaborEntry?>(null) }

    val openBulkSheet = {
        if (onOpenBulkSheet != null) {
            onOpenBulkSheet()
        } else {
            showBulkSheetDialog = true
        }
    }

    val openSingleEntry: (DailyLaborEntry?) -> Unit = { entry ->
        if (onOpenAgencyEntry != null) {
            onOpenAgencyEntry(entry)
        } else {
            entryToEdit = entry
            showSingleEntryDialog = true
        }
    }

    val todayIso = LunarCycleHelper.getTodayIsoString()
    val isToday = selectedDate == todayIso

    val totalKarigar = dailyEntries.sumOf { it.totalKarigar }
    val totalMajur = dailyEntries.sumOf { it.totalMajur }
    val totalWorkers = totalKarigar + totalMajur
    val agencyCount = dailyEntries.size

    val calendar = remember(selectedDate) {
        val cal = Calendar.getInstance()
        try {
            val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(selectedDate)
            if (date != null) cal.time = date
        } catch (_: Exception) {}
        cal
    }

    val openDatePicker = {
        DatePickerDialog(
            context,
            { _, year, month, dayOfMonth ->
                val newCal = Calendar.getInstance().apply { set(year, month, dayOfMonth) }
                val newIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(newCal.time)
                onDateSelected(newIso)
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    val shiftDay = { days: Int ->
        val newCal = (calendar.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, days) }
        val newIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(newCal.time)
        onDateSelected(newIso)
    }

    // Canonical agency type ordering
    val canonicalOrder = CANONICAL_AGENCY_ORDER
    val groupedEntries = remember(dailyEntries) {
        val rawGrouped = dailyEntries.groupBy { normalizeAgencyType(it.agencyType) }
        val orderedMap = linkedMapOf<String, List<DailyLaborEntry>>()
        canonicalOrder.forEach { cat ->
            rawGrouped[cat]?.let { orderedMap[cat] = it }
        }
        rawGrouped.forEach { (cat, list) ->
            if (cat !in orderedMap) orderedMap[cat] = list
        }
        orderedMap
    }

    var keypadTarget by remember {
        mutableStateOf<Triple<DailyLaborEntry, String, Int>?>(null)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- 1. Date Navigation Bar ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { shiftDay(-1) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Day")
                        }

                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { openDatePicker() }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = LunarCycleHelper.formatDateForDisplay(selectedDate),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                                if (isToday) {
                                    Text(
                                        text = "Today (આજે)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        IconButton(onClick = { shiftDay(1) }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Day")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        QuickDateChip(
                            label = "ગઈકાલે (Yesterday)",
                            onClick = {
                                val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, -1) }
                                onDateSelected(SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time))
                            }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        QuickDateChip(
                            label = "આજે (Today)",
                            selected = isToday,
                            onClick = { onDateSelected(todayIso) }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        QuickDateChip(
                            label = "તારીખ પસંદ કરો",
                            onClick = { openDatePicker() }
                        )
                    }
                }
            }
        }

        // --- 2. Construction Site Daily KPI Summary Banner ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = NavyDark)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "દૈનિક હાજરી (DAILY TOTAL)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF94A3B8),
                                letterSpacing = 0.5.sp
                            )
                            Text(
                                text = "$totalWorkers",
                                fontSize = 34.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SafetyAmber
                            )
                            Text(
                                text = "કુલ વર્કર્સ ($agencyCount એજન્સીઓ હાજર)",
                                fontSize = 12.sp,
                                color = Color(0xFFE2E8F0)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(SafetyAmber.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Groups,
                                contentDescription = null,
                                tint = SafetyAmber,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = Color(0xFF334155))
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // કારીગર (Karigar) KPI
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E293B))
                                .padding(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(SafetyAmberDark.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Engineering, contentDescription = null, tint = SafetyAmber, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("કારીગર", fontSize = 10.sp, color = Color(0xFF94A3B8))
                                Text("$totalKarigar", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = SafetyAmber)
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // મજૂર (Majur) KPI
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1E293B))
                                .padding(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(LabourBlue.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Handyman, contentDescription = null, tint = LabourBlue, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Column {
                                Text("મજૂર", fontSize = 10.sp, color = Color(0xFF94A3B8))
                                Text("$totalMajur", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        // --- 3. Fast Action Buttons Row ---
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Button(
                    onClick = openBulkSheet,
                    modifier = Modifier.weight(1.35f).height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SafetyAmberDark)
                ) {
                    Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Fast Daily Sheet",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = { openSingleEntry(null) },
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "Add Entry",
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onShareJpg,
                    modifier = Modifier.height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share JPG", modifier = Modifier.size(16.dp))
                }

                Button(
                    onClick = onShareWhatsAppText,
                    modifier = Modifier.height(42.dp),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White)
                ) {
                    Icon(Icons.Default.Chat, contentDescription = "Share WhatsApp Text", modifier = Modifier.size(16.dp))
                }
            }
        }

        // --- 4. Empty State or Grouped Agency Cards ---
        if (dailyEntries.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Engineering,
                            contentDescription = null,
                            tint = Color.Gray,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "આ તારીખ માટે કોઈ હાજરી નોંધાયેલી નથી",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "બધી એજન્સીઓની એકસાથે હાજરી પૂરવા માટે 'Fast Daily Sheet' બટન દબાવો.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = openBulkSheet,
                            colors = ButtonDefaults.buttonColors(containerColor = SafetyAmberDark),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Open Fast Attendance Sheet")
                        }
                    }
                }
            }
        } else {
            groupedEntries.forEach { (type, entriesInGroup) ->
                item {
                    Text(
                        text = when (type) {
                            "Contractors" -> "🏗️ Contractors (કોન્ટ્રાક્ટર)"
                            "Tiles work agencies" -> "🔲 Tiles work agencies (ટાઇલ્સ)"
                            "Plumbers" -> "🔧 Plumbers (પ્લમ્બર્સ)"
                            "Electrician" -> "⚡ Electrician (ઇલેક્ટ્રિશિયન)"
                            "Color/laafi" -> "🎨 Color/laafi (કલર / લાફી)"
                            else -> "🔨 Others (અન્ય)"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(entriesInGroup, key = { it.id }) { entry ->
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            // Top Row: Agency Name & Total (X)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.agencyName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                    if (entry.locationOrTask.isNotBlank()) {
                                        Text(
                                            text = "📍 ${entry.locationOrTask}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                    if (entry.remarks.isNotBlank()) {
                                        Text(
                                            text = "નોંધ: ${entry.remarks}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontSize = 10.sp,
                                            color = Color.Gray
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "Total (${entry.totalWorkers})",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                            Spacer(modifier = Modifier.height(6.dp))

                            // Breakdown Lines
                            if (entry.saliyaKarigarCount > 0 || entry.sentingKarigarCount > 0 || entry.agencyType == "Contractors") {
                                // Contractor with sub-gangs - touch any number to open number keypad!
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    SubCountPillRow(
                                        title = "સામાન્ય",
                                        karigar = entry.karigarCount,
                                        majur = entry.majurCount,
                                        onKarigarClick = { keypadTarget = Triple(entry, "karigar", entry.karigarCount) },
                                        onMajurClick = { keypadTarget = Triple(entry, "majur", entry.majurCount) }
                                    )
                                    SubCountPillRow(
                                        title = "સળિયા",
                                        karigar = entry.saliyaKarigarCount,
                                        majur = entry.saliyaMajurCount,
                                        onKarigarClick = { keypadTarget = Triple(entry, "saliyaKarigar", entry.saliyaKarigarCount) },
                                        onMajurClick = { keypadTarget = Triple(entry, "saliyaMajur", entry.saliyaMajurCount) }
                                    )
                                    SubCountPillRow(
                                        title = "સેન્ટીંગ",
                                        karigar = entry.sentingKarigarCount,
                                        majur = entry.sentingMajurCount,
                                        onKarigarClick = { keypadTarget = Triple(entry, "sentingKarigar", entry.sentingKarigarCount) },
                                        onMajurClick = { keypadTarget = Triple(entry, "sentingMajur", entry.sentingMajurCount) }
                                    )
                                }
                            } else if (entry.epoxyCount > 0 || entry.waterproofingCount > 0) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SubCountTag("Epoxy", entry.epoxyCount, SafetyAmberDark) {
                                        keypadTarget = Triple(entry, "epoxy", entry.epoxyCount)
                                    }
                                    SubCountTag("Waterproofing", entry.waterproofingCount, LabourBlue) {
                                        keypadTarget = Triple(entry, "waterproofing", entry.waterproofingCount)
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        SubCountTag("કારીગર", entry.karigarCount, SafetyAmberDark) {
                                            keypadTarget = Triple(entry, "karigar", entry.karigarCount)
                                        }
                                        SubCountTag("મજૂર", entry.majurCount, LabourBlue) {
                                            keypadTarget = Triple(entry, "majur", entry.majurCount)
                                        }
                                    }

                                    // Quick +1 buttons
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Surface(
                                            modifier = Modifier.clickable { onQuickIncrement(entry, "karigar") },
                                            shape = RoundedCornerShape(6.dp),
                                            color = SafetyAmberDark.copy(alpha = 0.15f),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, SafetyAmberDark.copy(alpha = 0.4f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, tint = SafetyAmberDark, modifier = Modifier.size(12.dp))
                                                Text("+1 કારીગર", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SafetyAmberDark)
                                            }
                                        }

                                        Surface(
                                            modifier = Modifier.clickable { onQuickIncrement(entry, "majur") },
                                            shape = RoundedCornerShape(6.dp),
                                            color = LabourBlue.copy(alpha = 0.15f),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, LabourBlue.copy(alpha = 0.4f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, tint = LabourBlue, modifier = Modifier.size(12.dp))
                                                Text("+1 મજૂર", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = LabourBlue)
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            // Edit and Delete Icons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                IconButton(
                                    onClick = { openSingleEntry(entry) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Edit,
                                        contentDescription = "Edit",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteEntry(entry) },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Delete",
                                        tint = Color.Red.copy(alpha = 0.7f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Dialogs
    if (showSingleEntryDialog) {
        AgencyEntryDialog(
            date = selectedDate,
            initialEntry = entryToEdit,
            availableAgencies = activeAgencies,
            existingEntries = dailyEntries,
            onDismiss = { showSingleEntryDialog = false },
            onSave = onSaveEntry
        )
    }

    if (showBulkSheetDialog) {
        BulkDailyEntryDialog(
            date = selectedDate,
            agencies = activeAgencies,
            existingEntries = dailyEntries,
            onDismiss = { showBulkSheetDialog = false },
            onSaveAll = { entries ->
                onSaveBulkEntries(entries)
                showBulkSheetDialog = false
            }
        )
    }

    keypadTarget?.let { (entry, craftType, currentVal) ->
        val craftLabel = when (craftType) {
            "karigar" -> "સામાન્ય કારીગર"
            "majur" -> "સામાન્ય મજૂર"
            "saliyaKarigar" -> "સળિયા કારીગર"
            "saliyaMajur" -> "સળિયા મજૂર"
            "sentingKarigar" -> "સેન્ટીંગ કારીગર"
            "sentingMajur" -> "સેન્ટીંગ મજૂર"
            "epoxy" -> "Epoxy"
            "waterproofing" -> "Waterproofing"
            else -> "હાજરી"
        }
        val accent = if (craftType == "majur" || craftType == "saliyaMajur" || craftType == "sentingMajur" || craftType == "waterproofing") LabourBlue else SafetyAmberDark
        NumberKeypadInputDialog(
            title = "${entry.agencyName} - $craftLabel",
            subtitle = "$craftLabel સંખ્યા દાખલ કરો",
            initialValue = currentVal,
            accentColor = accent,
            onDismiss = { keypadTarget = null },
            onConfirm = { newCount ->
                val updated = when (craftType) {
                    "karigar" -> entry.copy(karigarCount = newCount)
                    "majur" -> entry.copy(majurCount = newCount)
                    "saliyaKarigar" -> entry.copy(saliyaKarigarCount = newCount)
                    "saliyaMajur" -> entry.copy(saliyaMajurCount = newCount)
                    "sentingKarigar" -> entry.copy(sentingKarigarCount = newCount)
                    "sentingMajur" -> entry.copy(sentingMajurCount = newCount)
                    "epoxy" -> entry.copy(epoxyCount = newCount)
                    "waterproofing" -> entry.copy(waterproofingCount = newCount)
                    else -> entry
                }
                onSaveEntry(
                    updated.agencyId,
                    updated.agencyName,
                    updated.agencyType,
                    updated.karigarCount,
                    updated.majurCount,
                    updated.saliyaKarigarCount,
                    updated.saliyaMajurCount,
                    updated.sentingKarigarCount,
                    updated.sentingMajurCount,
                    updated.epoxyCount,
                    updated.waterproofingCount,
                    updated.locationOrTask,
                    updated.remarks
                )
                keypadTarget = null
            }
        )
    }
}

@Composable
private fun SubCountPillRow(
    title: String,
    karigar: Int,
    majur: Int,
    onKarigarClick: (() -> Unit)? = null,
    onMajurClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (karigar > 0) SafetyAmberDark.copy(alpha = 0.15f) else Color.Transparent,
                border = if (karigar > 0) androidx.compose.foundation.BorderStroke(1.dp, SafetyAmberDark.copy(alpha = 0.4f)) else null,
                modifier = if (onKarigarClick != null) Modifier.clickable { onKarigarClick() } else Modifier
            ) {
                Text(
                    "કારીગર-$karigar",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = SafetyAmberDark,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (majur > 0) LabourBlue.copy(alpha = 0.15f) else Color.Transparent,
                border = if (majur > 0) androidx.compose.foundation.BorderStroke(1.dp, LabourBlue.copy(alpha = 0.4f)) else null,
                modifier = if (onMajurClick != null) Modifier.clickable { onMajurClick() } else Modifier
            ) {
                Text(
                    "મજૂર-$majur",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = LabourBlue,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun SubCountTag(
    label: String,
    count: Int,
    color: Color,
    onClick: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.12f),
        border = androidx.compose.foundation.BorderStroke(1.dp, color.copy(alpha = 0.35f)),
        modifier = if (onClick != null) Modifier.clickable { onClick() } else Modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("$label: ", fontSize = 12.sp, color = color, fontWeight = FontWeight.Medium)
            Text("$count", fontSize = 12.sp, color = color, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun QuickDateChip(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(8.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
