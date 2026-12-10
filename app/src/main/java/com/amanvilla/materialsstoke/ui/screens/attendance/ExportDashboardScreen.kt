package com.amanvilla.materialsstoke.ui.screens.attendance

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.amanvilla.materialsstoke.model.AgencyPeriodSummary
import com.amanvilla.materialsstoke.model.DailyLaborEntry
import com.amanvilla.materialsstoke.ui.theme.LabourBlue
import com.amanvilla.materialsstoke.ui.theme.NavyDark
import com.amanvilla.materialsstoke.ui.theme.SafetyAmber
import com.amanvilla.materialsstoke.ui.theme.SafetyAmberDark
import com.amanvilla.materialsstoke.util.BillingPeriod
import com.amanvilla.materialsstoke.util.LunarCycleHelper
import kotlinx.coroutines.launch

@Composable
fun ExportDashboardScreen(
    siteName: String,
    selectedDate: String,
    completeDailyEntries: List<DailyLaborEntry>,
    selectedCycle: BillingPeriod,
    completeCycleSummaries: List<AgencyPeriodSummary>,
    onEditSiteDetails: (() -> Unit)? = null,
    onShareDailyJpg: () -> Unit,
    onShareDailyWhatsAppText: () -> Unit,
    onCopyDailyWhatsAppText: () -> Unit,
    onSaveDailyJpg: () -> Unit,
    onShareCycleJpg: () -> Unit,
    onShareCycleWhatsAppText: () -> Unit,
    onCopyCycleWhatsAppText: () -> Unit,
    onSaveCycleJpg: () -> Unit,
    onGenerateDailyBitmap: suspend () -> Bitmap,
    onGenerateCycleBitmap: suspend () -> Bitmap
) {
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableIntStateOf(0) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoadingPreview by remember { mutableStateOf(false) }
    var showFullPreviewDialog by remember { mutableStateOf(false) }

    val totalDailyKarigar = completeDailyEntries.sumOf { it.totalKarigar }
    val totalDailyMajur = completeDailyEntries.sumOf { it.totalMajur }
    val totalDailyWorkers = totalDailyKarigar + totalDailyMajur

    val totalCycleKarigar = completeCycleSummaries.sumOf { it.totalKarigar }
    val totalCycleMajur = completeCycleSummaries.sumOf { it.totalMajur }
    val totalCycleWorkers = totalCycleKarigar + totalCycleMajur
    val totalCycleSaliya = completeCycleSummaries.sumOf { it.totalSaliya }
    val totalCycleSenting = completeCycleSummaries.sumOf { it.totalSenting }
    val totalCycleGeneral = completeCycleSummaries.sumOf { it.totalGeneral }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Title & Site Banner
        item {
            Column(modifier = Modifier.padding(top = 10.dp)) {
                Text(
                    text = "Report Dashboard & Export",
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Text(
                    text = "Export high-resolution JPG image or formatted text directly for WhatsApp.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
        }

        // Project Site Card
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "PROJECT / SITE",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            letterSpacing = 0.5.sp
                        )
                        Text(
                            text = siteName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                    }

                    if (onEditSiteDetails != null) {
                        OutlinedButton(
                            onClick = onEditSiteDetails,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Tab Row: Daily vs New Moon / Monthly Cycle
        item {
            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = {
                        selectedTab = 0
                        previewBitmap = null
                    },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Daily Report", fontWeight = FontWeight.Bold)
                        }
                    }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        previewBitmap = null
                    },
                    text = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Nightlight, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Cycle Report", fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
        }

        // Summary KPI Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NavyDark)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = if (selectedTab == 0) "DAILY REPORT SUMMARY" else "NEW MOON / PERIOD SUMMARY",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF94A3B8),
                        letterSpacing = 1.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (selectedTab == 0) LunarCycleHelper.formatDateForDisplay(selectedDate) else "${selectedCycle.title} (${selectedCycle.subtitle})",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = Color(0xFF334155))
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("કુલ વર્કર્સ", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text(
                                text = if (selectedTab == 0) "$totalDailyWorkers" else "$totalCycleWorkers",
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = SafetyAmber
                            )
                        }

                        Column {
                            Text("કારીગર (Skilled)", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text(
                                text = if (selectedTab == 0) "$totalDailyKarigar" else "$totalCycleKarigar",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = SafetyAmber
                            )
                        }

                        Column {
                            Text("મજૂર (Labour)", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text(
                                text = if (selectedTab == 0) "$totalDailyMajur" else "$totalCycleMajur",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = LabourBlue
                            )
                        }

                        Column {
                            Text("એજન્સીઓ", fontSize = 11.sp, color = Color(0xFF94A3B8))
                            Text(
                                text = if (selectedTab == 0) "${completeDailyEntries.size}" else "${completeCycleSummaries.size}",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    if (selectedTab == 1 && (totalCycleSaliya > 0 || totalCycleSenting > 0)) {
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider(color = Color(0xFF334155))
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "સળિયા (Saliya): $totalCycleSaliya",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = SafetyAmber
                            )
                            Text(
                                "સેન્ટીંગ (Senting): $totalCycleSenting",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = LabourBlue
                            )
                            Text(
                                "સામાન્ય: $totalCycleGeneral",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // WhatsApp Text Share Action Box
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "💬 WhatsApp Text Export",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Share or copy formatted text breakdown ready for WhatsApp chats and groups.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                if (selectedTab == 0) onShareDailyWhatsAppText() else onShareCycleWhatsAppText()
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .height(46.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share WhatsApp Text", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                if (selectedTab == 0) onCopyDailyWhatsAppText() else onCopyCycleWhatsAppText()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Copy Text", fontSize = 13.sp)
                        }
                    }
                }
            }
        }

        // JPG Export Actions Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "🖼️ JPG Report Image Export",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = "Big fonts with all 24 agencies (including 0s). Columns: Agency - Details - કારીગર - મજૂર - Total.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.Gray,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    Button(
                        onClick = {
                            if (selectedTab == 0) onShareDailyJpg() else onShareCycleJpg()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SafetyAmberDark)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (selectedTab == 0) "Share Daily JPG Report" else "Share Cycle JPG Report",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (selectedTab == 0) onSaveDailyJpg() else onSaveCycleJpg()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save to Photos", fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    isLoadingPreview = true
                                    previewBitmap = if (selectedTab == 0) {
                                        onGenerateDailyBitmap()
                                    } else {
                                        onGenerateCycleBitmap()
                                    }
                                    isLoadingPreview = false
                                    showFullPreviewDialog = true
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            if (isLoadingPreview) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("View JPG", fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        // Live Table Preview matching exact columns: agency - details - કારીગર - મજૂર - total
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
                            text = "Report Table Preview",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = if (selectedTab == 0) "${completeDailyEntries.size} Agencies" else "${completeCycleSummaries.size} Agencies",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Table Header: agency - details - કારીગર - મજૂર - total
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Agency", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(2f))
                        Text("Details", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(2f))
                        Text("કારીગર", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1.1f))
                        Text("મજૂર", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1.1f))
                        Text("Total", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.weight(1.1f))
                    }

                    if (selectedTab == 0) {
                        val activeDaily = completeDailyEntries.filter { it.totalWorkers > 0 }
                        if (activeDaily.isEmpty()) {
                            Text(
                                "આ તારીખ માટે કોઈ હાજરી નોંધાયેલી નથી (No Attendance Recorded)",
                                fontSize = 13.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            activeDaily.forEachIndexed { idx, entry ->
                                val detailsParts = mutableListOf<String>()
                                if (entry.saliyaKarigarCount > 0 || entry.saliyaMajurCount > 0) {
                                    val p = mutableListOf<String>()
                                    if (entry.saliyaKarigarCount > 0) p.add("કા:${entry.saliyaKarigarCount}")
                                    if (entry.saliyaMajurCount > 0) p.add("મ:${entry.saliyaMajurCount}")
                                    detailsParts.add("સળિયા(${p.joinToString("+")})")
                                }
                                if (entry.sentingKarigarCount > 0 || entry.sentingMajurCount > 0) {
                                    val p = mutableListOf<String>()
                                    if (entry.sentingKarigarCount > 0) p.add("કા:${entry.sentingKarigarCount}")
                                    if (entry.sentingMajurCount > 0) p.add("મ:${entry.sentingMajurCount}")
                                    detailsParts.add("સેન્ટીંગ(${p.joinToString("+")})")
                                }
                                if (entry.epoxyCount > 0) detailsParts.add("Epoxy:${entry.epoxyCount}")
                                if (entry.waterproofingCount > 0) detailsParts.add("Waterpr:${entry.waterproofingCount}")

                                val details = when {
                                    detailsParts.isNotEmpty() -> detailsParts.joinToString(" | ")
                                    entry.locationOrTask.isNotBlank() -> entry.locationOrTask
                                    else -> entry.agencyType
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        entry.agencyName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(2f)
                                    )
                                    Text(
                                        details,
                                        fontSize = 12.sp,
                                        color = Color.Gray,
                                        modifier = Modifier.weight(2f)
                                    )
                                    Text(
                                        if (entry.totalKarigar > 0) "${entry.totalKarigar}" else "",
                                        fontSize = 14.sp,
                                        color = SafetyAmberDark,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    Text(
                                        if (entry.totalMajur > 0) "${entry.totalMajur}" else "",
                                        fontSize = 14.sp,
                                        color = LabourBlue,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    Text(
                                        "${entry.totalWorkers}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                }
                                if (idx < activeDaily.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    } else {
                        val activeCycle = completeCycleSummaries.filter { it.totalWorkers > 0 }
                        if (activeCycle.isEmpty()) {
                            Text(
                                "આ સમયગાળા માટે કોઈ હાજરી નોંધાયેલી નથી (No Attendance in Period)",
                                fontSize = 13.sp,
                                color = Color.Gray,
                                modifier = Modifier.padding(16.dp)
                            )
                        } else {
                            activeCycle.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        item.agencyName,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(2f)
                                    )
                                    val cycleDetailsParts = mutableListOf<String>()
                                    if (item.hasSubgangs) {
                                        if (item.saliyaKarigar > 0 || item.saliyaMajur > 0) {
                                            val p = mutableListOf<String>()
                                            if (item.saliyaKarigar > 0) p.add("કા:${item.saliyaKarigar}")
                                            if (item.saliyaMajur > 0) p.add("મ:${item.saliyaMajur}")
                                            cycleDetailsParts.add("સળિયા(${p.joinToString("+")})")
                                        }
                                        if (item.sentingKarigar > 0 || item.sentingMajur > 0) {
                                            val p = mutableListOf<String>()
                                            if (item.sentingKarigar > 0) p.add("કા:${item.sentingKarigar}")
                                            if (item.sentingMajur > 0) p.add("મ:${item.sentingMajur}")
                                            cycleDetailsParts.add("સેન્ટીંગ(${p.joinToString("+")})")
                                        }
                                    } else if (item.isSpecialEpoxy) {
                                        if (item.epoxyCount > 0) cycleDetailsParts.add("Epoxy:${item.epoxyCount}")
                                        if (item.waterproofingCount > 0) cycleDetailsParts.add("Waterpr:${item.waterproofingCount}")
                                    }
                                    val cycleDetails = if (cycleDetailsParts.isNotEmpty()) {
                                        cycleDetailsParts.joinToString(" | ")
                                    } else {
                                        "${item.daysPresent} days (${item.agencyType})"
                                    }
                                    Text(
                                        cycleDetails,
                                        fontSize = 12.sp,
                                        color = Color.Gray,
                                        modifier = Modifier.weight(2f)
                                    )
                                    Text(
                                        if (item.totalKarigar > 0) "${item.totalKarigar}" else "",
                                        fontSize = 14.sp,
                                        color = SafetyAmberDark,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    Text(
                                        if (item.totalMajur > 0) "${item.totalMajur}" else "",
                                        fontSize = 14.sp,
                                        color = LabourBlue,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                    Text(
                                        "${item.totalWorkers}",
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                }
                                if (idx < activeCycle.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(30.dp))
        }
    }

    // Full Bitmap Preview Dialog
    if (showFullPreviewDialog && previewBitmap != null) {
        Dialog(
            onDismissRequest = { showFullPreviewDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black),
                color = Color.Black
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Generated JPG Report",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        IconButton(onClick = { showFullPreviewDialog = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = previewBitmap!!.asImageBitmap(),
                            contentDescription = "Report JPG Preview",
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                showFullPreviewDialog = false
                                if (selectedTab == 0) onShareDailyJpg() else onShareCycleJpg()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = SafetyAmberDark)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share JPG")
                        }

                        Button(
                            onClick = {
                                if (selectedTab == 0) onSaveDailyJpg() else onSaveCycleJpg()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save JPG")
                        }
                    }
                }
            }
        }
    }
}
