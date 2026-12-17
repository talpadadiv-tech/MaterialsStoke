package com.amanvilla.materialsstoke

import com.amanvilla.materialsstoke.data.NotificationSyncState
import com.amanvilla.materialsstoke.data.PendingWorkWidgetStore
import com.amanvilla.materialsstoke.model.BOOTSTRAP_SUPERVISOR_EMAIL
import com.amanvilla.materialsstoke.model.DailyLaborEntry
import com.amanvilla.materialsstoke.model.MaterialItem
import com.amanvilla.materialsstoke.model.Site
import com.amanvilla.materialsstoke.model.StockStatus
import com.amanvilla.materialsstoke.model.UserRole
import com.amanvilla.materialsstoke.model.WorkAssignment
import com.amanvilla.materialsstoke.model.WorkStatus
import com.amanvilla.materialsstoke.model.defaultLaborAgencies
import com.amanvilla.materialsstoke.model.normalizeAgencyType
import com.amanvilla.materialsstoke.model.normalizeMaterialKey
import com.amanvilla.materialsstoke.util.DailyReportData
import com.amanvilla.materialsstoke.util.JpgReportExporter
import com.amanvilla.materialsstoke.util.StockSerializer
import com.amanvilla.materialsstoke.util.WhatsAppShareHelper
import com.amanvilla.materialsstoke.util.formatQuantity
import com.amanvilla.materialsstoke.util.formatTargetDate
import com.amanvilla.materialsstoke.util.isTargetDateOverdue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MaterialsStokeUnitTest {

    @Test
    fun materialStatus_respectsThresholdsAndZeroFloor() {
        val inStock = MaterialItem(quantity = 51.0, minThreshold = 50.0)
        val lowBoundary = MaterialItem(quantity = 50.0, minThreshold = 50.0)
        val lowBelow = MaterialItem(quantity = 12.0, minThreshold = 50.0)
        val outZero = MaterialItem(quantity = 0.0, minThreshold = 50.0)
        val outNegativeClamped = MaterialItem(quantity = -4.0, minThreshold = 10.0)

        assertEquals(StockStatus.IN_STOCK, inStock.status)
        assertEquals(StockStatus.LOW_STOCK, lowBoundary.status)
        assertEquals(StockStatus.LOW_STOCK, lowBelow.status)
        assertEquals(StockStatus.OUT_OF_STOCK, outZero.status)
        assertEquals(StockStatus.OUT_OF_STOCK, outNegativeClamped.status)
        assertEquals(0.0, outNegativeClamped.safeQuantity, 0.001)
    }

    @Test
    fun userRole_permissionsAndParsing() {
        assertTrue(UserRole.SUPERVISOR.canEdit)
        assertTrue(UserRole.SUPERVISOR.canManageTeam)
        assertTrue(UserRole.ENGINEER.canEdit)
        assertFalse(UserRole.ENGINEER.canManageTeam)
        assertFalse(UserRole.BUILDER.canEdit)
        assertFalse(UserRole.BUILDER.canManageTeam)

        assertEquals(UserRole.SUPERVISOR, UserRole.fromString("supervisor"))
        assertEquals(UserRole.ENGINEER, UserRole.fromString("ENGINEER"))
        assertEquals(UserRole.BUILDER, UserRole.fromString("unknown"))
        assertTrue("talpadadiv@gmail.com".equals(BOOTSTRAP_SUPERVISOR_EMAIL, ignoreCase = true))
    }

    @Test
    fun duplicateKeyNormalization_collapsesWhitespaceAndCase() {
        val k1 = normalizeMaterialKey("site-1", "  OPC  53   Cement ")
        val k2 = normalizeMaterialKey("site-1", "opc 53 cement")
        assertEquals(k1, k2)
    }

    @Test
    fun formatQuantity_stripsTrailingZeros() {
        assertEquals("50", formatQuantity(50.0))
        assertEquals("12.5", formatQuantity(12.50))
        assertEquals("0", formatQuantity(-3.0))
    }

    @Test
    fun csvExportAndParse_roundTripPreservesQuotedNotes() {
        val site = Site(id = "s1", name = "Tower A", location = "North Plot")
        val item = MaterialItem(
            id = "m1",
            name = "OPC 53 Cement",
            category = "Cement & Concrete",
            siteId = "s1",
            siteName = "Tower A",
            quantity = 120.5,
            unit = "Bags",
            minThreshold = 40.0,
            notes = "Bay 2, keep \"dry\""
        )

        val csv = StockSerializer.exportToCsv(listOf(site), listOf(item))
        val parsed = StockSerializer.parseCsv(csv)

        assertTrue(parsed.errors.isEmpty())
        assertEquals(1, parsed.sites.size)
        assertEquals(1, parsed.materials.size)
        val imported = parsed.materials.first()
        assertEquals("OPC 53 Cement", imported.name)
        assertEquals("Tower A", imported.siteName)
        assertEquals(120.5, imported.quantity, 0.001)
        assertEquals("Bay 2, keep \"dry\"", imported.notes)
    }

    @Test
    fun whatsAppFormatting_includesRequiredFields() {
        val item = MaterialItem(
            id = "m1",
            name = "TMT Rebar 16mm",
            category = "Steel & Rebar",
            siteId = "s1",
            siteName = "Bridge Pier 4",
            quantity = 8.0,
            unit = "Tons",
            minThreshold = 10.0,
            notes = "Urgent reorder",
            updatedByName = "Rohan",
            updatedAt = System.currentTimeMillis()
        )
        val singleReport = WhatsAppShareHelper.formatMaterialReport(item)
        assertTrue(singleReport.contains("TMT Rebar 16mm"))
        assertTrue(singleReport.contains("Bridge Pier 4"))
        assertTrue(singleReport.contains("8 Tons"))
        assertTrue(singleReport.contains("Low Stock"))
        assertTrue(singleReport.contains("Urgent reorder"))

        val summary = WhatsAppShareHelper.formatSiteSummaryReport("All Sites", listOf(item))
        assertTrue(summary.contains("MATERIALS STOKE - SITE SUMMARY"))
        assertTrue(summary.contains("Low Stock: 1"))
    }

    @Test
    fun workStatus_parsingAndTransitions() {
        assertEquals(WorkStatus.PENDING, WorkStatus.fromString("pending"))
        assertEquals(WorkStatus.IN_PROGRESS, WorkStatus.fromString("in_progress"))
        assertEquals(WorkStatus.IN_PROGRESS, WorkStatus.fromString("In Progress"))
        assertEquals(WorkStatus.DONE, WorkStatus.fromString("DONE"))
        assertEquals(WorkStatus.PENDING, WorkStatus.fromString("invalid"))

        assertEquals(WorkStatus.IN_PROGRESS, WorkStatus.PENDING.next())
        assertEquals(WorkStatus.DONE, WorkStatus.IN_PROGRESS.next())
        assertEquals(WorkStatus.PENDING, WorkStatus.DONE.next())
    }

    @Test
    fun workTargetDate_formattingAndOverdueCheck() {
        assertEquals("No target date", formatTargetDate(null))
        val dec15Utc = 1797292800000L // 2026-12-15 00:00:00 UTC
        val formatted = formatTargetDate(dec15Utc)
        assertTrue(formatted.contains("15") && formatted.contains("2026"))

        val dayLater = dec15Utc + 86_400_000L * 2
        assertTrue(isTargetDateOverdue(dec15Utc, WorkStatus.PENDING, nowMillis = dayLater))
        assertFalse(isTargetDateOverdue(dec15Utc, WorkStatus.DONE, nowMillis = dayLater))
        assertFalse(isTargetDateOverdue(dayLater, WorkStatus.PENDING, nowMillis = dec15Utc))
    }

    @Test
    fun whatsAppWorkFormatting_includesHouseAgencyAndAssignee() {
        val work = WorkAssignment(
            id = "w1",
            houseNumber = "House A-12",
            agencyName = "Shree Plumbing Agency",
            title = "Bathroom concealed piping",
            siteName = "Aman Villa",
            status = WorkStatus.IN_PROGRESS,
            assignedToName = "Rohan Engineer",
            notes = "Pressure test pending",
            updatedByName = "Supervisor",
            updatedAt = System.currentTimeMillis()
        )
        val report = WhatsAppShareHelper.formatWorkAssignmentReport(work)
        assertTrue(report.contains("House A-12"))
        assertTrue(report.contains("Shree Plumbing Agency"))
        assertTrue(report.contains("Bathroom concealed piping"))
        assertTrue(report.contains("Rohan Engineer"))
        assertTrue(report.contains("In Progress"))

        val summary = WhatsAppShareHelper.formatWorkSummaryReport("All Work", listOf(work))
        assertTrue(summary.contains("MATERIALS STOKE - WORK SUMMARY"))
        assertTrue(summary.contains("In Progress: 1"))
        assertTrue(summary.contains("House A-12"))
    }

    @Test
    fun notificationFiltering_skipsOwnUpdatesAndOldTimestamps() {
        val lastSeen = 1_000L
        val works = listOf(
            WorkAssignment(
                id = "old",
                houseNumber = "House 1",
                updatedByUid = "other-uid",
                updatedByName = "Rohan",
                updatedAt = 900L
            ),
            WorkAssignment(
                id = "mine",
                houseNumber = "House 2",
                updatedByUid = "me-uid",
                updatedByName = "Div",
                updatedAt = 1_500L
            ),
            WorkAssignment(
                id = "other-new",
                houseNumber = "House 3",
                updatedByUid = "other-uid",
                updatedByName = "Rohan",
                updatedAt = 2_000L
            )
        )
        val filteredWorks = NotificationSyncState.filterUnseenWorkUpdates(
            items = works,
            lastSeenTs = lastSeen,
            currentUid = "me-uid",
            currentDisplayName = "Div"
        )
        assertEquals(1, filteredWorks.size)
        assertEquals("other-new", filteredWorks.first().id)

        val sites = listOf(
            Site(
                id = "s-legacy-mine",
                name = "Tower A",
                updatedBy = "Div",
                updatedByUid = "",
                updatedAt = 2_000L
            ),
            Site(
                id = "s-other",
                name = "Tower B",
                updatedBy = "Rohan",
                updatedByUid = "other-uid",
                updatedAt = 2_500L
            )
        )
        val filteredSites = NotificationSyncState.filterUnseenSiteUpdates(
            sites = sites,
            lastSeenTs = lastSeen,
            currentUid = "me-uid",
            currentDisplayName = "Div"
        )
        assertEquals(1, filteredSites.size)
        assertEquals("s-other", filteredSites.first().id)
    }

    @Test
    fun laborAttendance_totalsDefaultsAndWhatsAppReport() {
        val defaults = defaultLaborAgencies()
        assertTrue(defaults.size >= 20)
        assertEquals("Contractors", normalizeAgencyType("Contractors"))
        assertEquals("Plumbers", normalizeAgencyType("Plumber"))

        val entry = DailyLaborEntry(
            id = "2026-12-09__default_agency_01",
            date = "2026-12-09",
            agencyId = "default_agency_01",
            agencyName = "નવિનભાઈ",
            agencyType = "Contractors",
            karigarCount = 3,
            majurCount = 4,
            saliyaKarigarCount = 2,
            saliyaMajurCount = 1,
            sentingKarigarCount = 1,
            sentingMajurCount = 2
        )
        assertEquals(6, entry.totalKarigar)
        assertEquals(7, entry.totalMajur)
        assertEquals(13, entry.totalWorkers)

        val text = JpgReportExporter.generateDailyReportWhatsAppText(
            DailyReportData(
                siteName = "Amanvilla",
                date = "2026-12-09",
                entries = listOf(entry)
            )
        )
        assertTrue(text.contains("Amanvilla"))
        assertTrue(text.contains("નવિનભાઈ"))
        assertTrue(text.contains("13"))
    }

    @Test
    fun pendingWorkWidget_filtersUnfinishedAndFormatsLines() {
        val pending = WorkAssignment(
            id = "w1",
            houseNumber = "196",
            agencyName = "Patel Plaster",
            title = "Elevation bricks column",
            status = WorkStatus.PENDING,
            updatedAt = 2_000L
        )
        val inProgress = WorkAssignment(
            id = "w2",
            houseNumber = "195",
            agencyName = "Apex Electricals",
            title = "Motor panel wire change",
            status = WorkStatus.IN_PROGRESS,
            updatedAt = 3_000L
        )
        val done = WorkAssignment(
            id = "w3",
            houseNumber = "194",
            agencyName = "Shree Plumbing",
            title = "Concealed piping",
            status = WorkStatus.DONE,
            updatedAt = 4_000L
        )

        val filtered = PendingWorkWidgetStore.filterPendingForWidget(listOf(pending, inProgress, done))
        assertEquals(listOf("w2", "w1"), filtered.map { it.id })

        val (p1, s1) = PendingWorkWidgetStore.formatWidgetItemLines(pending)
        assertEquals("196 — Elevation bricks column", p1)
        assertEquals("Patel Plaster", s1)

        val (p2, s2) = PendingWorkWidgetStore.formatWidgetItemLines(inProgress)
        assertEquals("195 — Motor panel wire change", p2)
        assertEquals("Apex Electricals • In Progress", s2)
    }
}
