package com.amanvilla.materialsstoke.ui.screens.attendance

import android.app.DatePickerDialog
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.amanvilla.materialsstoke.model.AgencyPeriodSummary
import com.amanvilla.materialsstoke.model.DailyDateSummary
import com.amanvilla.materialsstoke.ui.theme.LabourBlue
import com.amanvilla.materialsstoke.ui.theme.NavyDark
import com.amanvilla.materialsstoke.ui.theme.SafetyAmber
import com.amanvilla.materialsstoke.ui.theme.SafetyAmberDark
import com.amanvilla.materialsstoke.util.BillingPeriod
import com.amanvilla.materialsstoke.util.LunarCycleHelper
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CycleReportScreen(
    currentPeriod: BillingPeriod,
    summaries: List<AgencyPeriodSummary>,
    dailySummaries: List<DailyDateSummary>,
    onSelectPeriod: (BillingPeriod) -> Unit,
    onCustomRangeSelected: (String, String) -> Unit,
    onShareCycleJpg: () -> Unit
) {
    val context = LocalContext.current
    val recentLunarCycles = remember { LunarCycleHelper.getRecentLunarCycles() }
    val calendarMonthPeriod = remember { LunarCycleHelper.getCalendarMonthPeriod() }

    var showCustomRangeDialog by remember { mutableStateOf(false) }

    // Aggregates
    val totalKarigarDays = summaries.sumOf { it.totalKarigar }
    val totalMajurDays = summaries.sumOf { it.totalMajur }
    val totalManDays = totalKarigarDays + totalMajurDays
    val totalSaliyaDays = summaries.sumOf { it.totalSaliya }
    val totalSentingDays = summaries.sumOf { it.totalSenting }
    val totalGeneralDays = summaries.sumOf { it.totalGeneral }
    val activeDays = dailySummaries.size
    val avgWorkersPerDay = if (activeDays > 0) totalManDays.toDouble() / activeDays else 0.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // --- 1. Cycle Selector Pills ---
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                if (currentPeriod.isLunar) Icons.Default.Nightlight else Icons.Default.DateRange,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "લેબર સાયકલ (Billing Cycle)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (currentPeriod.isLunar) SafetyAmber.copy(alpha = 0.2f) else MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = if (currentPeriod.isLunar) "અમાસ થી અમાસ (New Moon)" else "Monthly",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (currentPeriod.isLunar) SafetyAmberDark else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = currentPeriod.subtitle,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Horizontal Scrollable Cycle Switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        recentLunarCycles.take(3).forEach { cycle ->
                            val isSelected = currentPeriod.startDate == cycle.startDate && currentPeriod.endDate == cycle.endDate
                            CycleChip(
                                title = cycle.title.replace("New Moon Cycle", "અમાસ સાયકલ"),
                                subtitle = cycle.subtitle,
                                selected = isSelected,
                                onClick = { onSelectPeriod(cycle) }
                            )
                        }

                        val isMonthSelected = currentPeriod.startDate == calendarMonthPeriod.startDate && currentPeriod.endDate == calendarMonthPeriod.endDate
                        CycleChip(
                            title = calendarMonthPeriod.title,
                            subtitle = calendarMonthPeriod.subtitle,
                            selected = isMonthSelected,
                            onClick = { onSelectPeriod(calendarMonthPeriod) }
                        )

                        CycleChip(
                            title = "Custom Range...",
                            subtitle = "Pick Dates",
                            selected = !currentPeriod.isLunar && !isMonthSelected,
                            onClick = { showCustomRangeDialog = true }
                        )
                    }
                }
            }
        }

        // --- 2. High-Impact Cycle Totals Banner ---
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = NavyDark)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "સાયકલમાં કુલ વર્કર્સ (TOTAL MAN-DAYS)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF94A3B8),
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "$totalManDays",
                                fontSize = 42.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SafetyAmber
                            )
                            Text(
                                text = "$activeDays દિવસોની કુલ હાજરી (Man-Days)",
                                fontSize = 13.sp,
                                color = Color(0xFFE2E8F0)
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(SafetyAmber.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = SafetyAmber,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = Color(0xFF334155))
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // કારીગર Days
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1E293B))
                                .padding(10.dp)
                        ) {
                            Text("કારીગર Days", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text("$totalKarigarDays", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = SafetyAmber)
                            Text("Skilled", fontSize = 10.sp, color = Color(0xFF64748B))
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // મજૂર Days
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1E293B))
                                .padding(10.dp)
                        ) {
                            Text("મજૂર Days", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text("$totalMajurDays", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = LabourBlue)
                            Text("Labour", fontSize = 10.sp, color = Color(0xFF64748B))
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Average Daily
                        Column(
                            modifier = Modifier
                                .weight(1.1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1E293B))
                                .padding(10.dp)
                        ) {
                            Text("દૈનિક એવરેજ", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text(String.format(Locale.US, "%.1f", avgWorkersPerDay), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text("વર્કર્સ / દિવસ", fontSize = 10.sp, color = Color(0xFF64748B))
                        }
                    }

                    // Contractor Gangs Sub-summary (સળિયા & સેન્ટીંગ) - Always clearly visible in Cycle Report
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFF1E293B).copy(alpha = 0.95f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "🏗️ કોન્ટ્રાક્ટર વિગત (Contractor Gangs):",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF94A3B8)
                                )
                                Text(
                                    text = "સળિયા & સેન્ટીંગ",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = SafetyAmber
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("સામાન્ય (General)", fontSize = 10.sp, color = Color(0xFF94A3B8))
                                    Text("$totalGeneralDays Days", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("સળિયા (Saliya)", fontSize = 10.sp, color = SafetyAmber)
                                    Text("$totalSaliyaDays Days", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = SafetyAmber)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("સેન્ટીંગ (Senting)", fontSize = 10.sp, color = LabourBlue)
                                    Text("$totalSentingDays Days", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = LabourBlue)
                                }
                            }
                        }
                    }
                }
            }
        }

        // --- 3. Share JPG Button ---
        item {
            Button(
                onClick = onShareCycleJpg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SafetyAmberDark)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Export & Share Cycle JPG Report", fontWeight = FontWeight.Bold)
            }
        }

        // --- 4. Daily Attendance Trend Chart ---
        if (dailySummaries.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "દૈનિક હાજરી ગ્રાફ (Daily Trend)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                LegendDot(color = SafetyAmberDark, label = "કારીગર")
                                LegendDot(color = LabourBlue, label = "મજૂર")
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        DailyAttendanceChart(
                            dailySummaries = dailySummaries,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                        )
                    }
                }
            }
        }

        // --- 5. Agency Breakdown List ---
        item {
            Text(
                text = "એજન્સી પ્રમાણે સમરી (${summaries.size} Agencies)",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (summaries.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "આ સાયકલમાં કોઈ રેકોર્ડ મળેલ નથી",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(summaries, key = { it.agencyId }) { item ->
                val percentage = if (totalManDays > 0) (item.totalWorkers.toFloat() / totalManDays.toFloat()) else 0f

                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.agencyName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp
                                )
                                Text(
                                    text = "${item.agencyType} • ${item.daysPresent} દિવસ હાજર",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.Gray
                                )
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${item.totalWorkers}",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "કુલ વર્કર્સ",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LinearProgressIndicator(
                            progress = { percentage },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp)),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Engineering, contentDescription = null, tint = SafetyAmberDark, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("કારીગર: ${item.totalKarigar}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SafetyAmberDark)
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Handyman, contentDescription = null, tint = LabourBlue, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("મજૂર: ${item.totalMajur}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = LabourBlue)
                            }

                            Text(
                                text = String.format(Locale.US, "%.1f%%", percentage * 100f),
                                fontSize = 12.sp,
                                color = Color.Gray,
                                fontWeight = FontWeight.Medium
                            )
                        }

                        // Detailed Saliya / Senting / Epoxy breakdown
                        if (item.hasSubgangs || item.agencyType == "Contractors") {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                SubCountPillRow("સામાન્ય (General)", item.generalKarigar, item.generalMajur)
                                SubContractorCraftRow("સળિયા (Saliya)", item.saliyaKarigar, SafetyAmberDark)
                                SubContractorCraftRow("સેન્ટીંગ (Senting)", item.sentingKarigar, LabourBlue)
                            }
                        } else if (item.isSpecialEpoxy) {
                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = SafetyAmberDark.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        "Epoxy: ${item.epoxyCount}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SafetyAmberDark,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = LabourBlue.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        "Waterproofing: ${item.waterproofingCount}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = LabourBlue,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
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

    if (showCustomRangeDialog) {
        CustomRangeSelectorDialog(
            currentStart = currentPeriod.startDate,
            currentEnd = currentPeriod.endDate,
            onDismiss = { showCustomRangeDialog = false },
            onConfirm = { start, end ->
                onCustomRangeSelected(start, end)
                showCustomRangeDialog = false
            }
        )
    }
}

@Composable
private fun CycleChip(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)) {
            Text(
                text = title,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                fontSize = 10.sp,
                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else Color.Gray
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, fontSize = 11.sp, color = Color.Gray)
    }
}

@Composable
private fun DailyAttendanceChart(
    dailySummaries: List<DailyDateSummary>,
    modifier: Modifier = Modifier
) {
    val maxWorkers = dailySummaries.maxOfOrNull { it.totalWorkers } ?: 1
    val safeMax = Math.max(maxWorkers, 10)

    Canvas(modifier = modifier) {
        val barCount = dailySummaries.size
        if (barCount == 0) return@Canvas

        val availableWidth = size.width
        val availableHeight = size.height - 10f
        val totalSlotWidth = availableWidth / barCount
        val barWidth = (totalSlotWidth * 0.65f).coerceIn(6f, 32f)

        dailySummaries.forEachIndexed { index, summary ->
            val slotCenter = (index * totalSlotWidth) + (totalSlotWidth / 2f)
            val barLeft = slotCenter - (barWidth / 2f)

            val totalHeight = (summary.totalWorkers.toFloat() / safeMax.toFloat()) * availableHeight
            val karigarRatio = if (summary.totalWorkers > 0) summary.totalKarigar.toFloat() / summary.totalWorkers.toFloat() else 0f
            val karigarHeight = totalHeight * karigarRatio
            val majurHeight = totalHeight - karigarHeight

            val baseBottom = availableHeight

            if (majurHeight > 0) {
                drawRoundRect(
                    color = LabourBlue,
                    topLeft = Offset(barLeft, baseBottom - totalHeight),
                    size = Size(barWidth, majurHeight),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }

            if (karigarHeight > 0) {
                drawRoundRect(
                    color = SafetyAmberDark,
                    topLeft = Offset(barLeft, baseBottom - karigarHeight),
                    size = Size(barWidth, karigarHeight),
                    cornerRadius = CornerRadius(4f, 4f)
                )
            }
        }
    }
}

@Composable
fun CustomRangeSelectorDialog(
    currentStart: String,
    currentEnd: String,
    onDismiss: () -> Unit,
    onConfirm: (startDate: String, endDate: String) -> Unit
) {
    val context = LocalContext.current
    var startDate by remember { mutableStateOf(currentStart) }
    var endDate by remember { mutableStateOf(currentEnd) }

    val pickDate = { isStart: Boolean ->
        val currentStr = if (isStart) startDate else endDate
        val cal = Calendar.getInstance()
        try {
            val d = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(currentStr)
            if (d != null) cal.time = d
        } catch (_: Exception) {}

        DatePickerDialog(
            context,
            { _, year, month, day ->
                val newCal = Calendar.getInstance().apply { set(year, month, day) }
                val formatted = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(newCal.time)
                if (isStart) startDate = formatted else endDate = formatted
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Custom Date Range") },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Select custom start and end dates for reporting:", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(14.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { pickDate(true) },
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Start Date", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                            Text(LunarCycleHelper.formatDateForDisplay(startDate), fontWeight = FontWeight.Bold)
                        }
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { pickDate(false) },
                    shape = RoundedCornerShape(10.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("End Date", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                            Text(LunarCycleHelper.formatDateForDisplay(endDate), fontWeight = FontWeight.Bold)
                        }
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(
                onClick = {
                    onConfirm(startDate, endDate)
                }
            ) {
                Text("Apply Range", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun SubCountPillRow(title: String, karigar: Int, majur: Int) {
    val total = karigar + majur
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("કારીગર: $karigar", fontSize = 11.sp, color = SafetyAmberDark, fontWeight = FontWeight.Bold)
            Text("મજૂર: $majur", fontSize = 11.sp, color = LabourBlue, fontWeight = FontWeight.Bold)
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Text(
                    "કુલ: $total",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
        }
    }
}

@Composable
private fun SubContractorCraftRow(title: String, karigar: Int, color: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = color.copy(alpha = 0.15f)
        ) {
            Text(
                "કારીગર: $karigar",
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                color = color,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}
