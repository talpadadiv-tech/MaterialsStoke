package com.amanvilla.materialsstoke.model

enum class AttendanceSubTab(val label: String) {
    DAILY_LOG("Daily Log"),
    CYCLE_REPORT("Cycle Report"),
    AGENCIES("Agencies"),
    EXPORT("Export JPG")
}

data class LaborAgency(
    val id: String = "",
    val name: String = "",
    val agencyType: String = "Contractors",
    val trade: String = "",
    val contactPerson: String = "",
    val phone: String = "",
    val defaultDailyRate: Double = 0.0,
    val hasSubTypes: Boolean = false,
    val isEpoxyWaterproofing: Boolean = false,
    val isOnlyKarigar: Boolean = false,
    val orderIndex: Int = 0,
    val isActive: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = 0L,
    val updatedByUid: String = "",
    val updatedByName: String = ""
)

data class DailyLaborEntry(
    val id: String = "",
    val date: String = "", // YYYY-MM-DD
    val agencyId: String = "",
    val agencyName: String = "",
    val agencyType: String = "",
    val karigarCount: Int = 0,
    val majurCount: Int = 0,
    val saliyaKarigarCount: Int = 0,
    val saliyaMajurCount: Int = 0,
    val sentingKarigarCount: Int = 0,
    val sentingMajurCount: Int = 0,
    val epoxyCount: Int = 0,
    val waterproofingCount: Int = 0,
    val overtimeHours: Double = 0.0,
    val locationOrTask: String = "",
    val remarks: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val updatedByUid: String = "",
    val updatedByName: String = ""
) {
    val totalKarigar: Int
        get() = karigarCount + saliyaKarigarCount + sentingKarigarCount + epoxyCount

    val totalMajur: Int
        get() = majurCount + saliyaMajurCount + sentingMajurCount + waterproofingCount

    val totalWorkers: Int
        get() = totalKarigar + totalMajur
}

data class AgencyPeriodSummary(
    val agencyId: String,
    val agencyName: String,
    val agencyType: String,
    val totalKarigar: Int,
    val totalMajur: Int,
    val totalWorkers: Int,
    val daysPresent: Int,
    val saliyaKarigar: Int = 0,
    val saliyaMajur: Int = 0,
    val sentingKarigar: Int = 0,
    val sentingMajur: Int = 0,
    val generalKarigar: Int = 0,
    val generalMajur: Int = 0,
    val epoxyCount: Int = 0,
    val waterproofingCount: Int = 0
) {
    val totalSaliya: Int get() = saliyaKarigar + saliyaMajur
    val totalSenting: Int get() = sentingKarigar + sentingMajur
    val totalGeneral: Int get() = generalKarigar + generalMajur
    val hasSubgangs: Boolean
        get() = saliyaKarigar > 0 || saliyaMajur > 0 || sentingKarigar > 0 || sentingMajur > 0
    val isSpecialEpoxy: Boolean get() = epoxyCount > 0 || waterproofingCount > 0
}

data class DailyDateSummary(
    val date: String,
    val totalKarigar: Int,
    val totalMajur: Int,
    val totalWorkers: Int,
    val agencyCount: Int
)

val CANONICAL_AGENCY_ORDER = listOf(
    "Contractors",
    "Tiles work agencies",
    "Plumbers",
    "Electrician",
    "Color/laafi",
    "Others"
)

fun normalizeAgencyType(rawType: String): String {
    val t = rawType.trim()
    return when {
        t.startsWith("Contractor", ignoreCase = true) || t.contains("કોન્ટ્રાક્ટર") -> "Contractors"
        t.startsWith("Plumber", ignoreCase = true) || t.contains("પ્લમ્બર્સ") || t.contains("પ્લમ્બર") -> "Plumbers"
        t.startsWith("Tile", ignoreCase = true) || t.contains("ટાઇલ્સ") -> "Tiles work agencies"
        t.startsWith("Electri", ignoreCase = true) || t.contains("ઇલેક્ટ્રિ") -> "Electrician"
        t.startsWith("Color", ignoreCase = true) || t.contains("કલર") || t.contains("laafi") -> "Color/laafi"
        else -> "Others"
    }
}

fun agencyTypeSortOrder(rawType: String): Int {
    val normalized = normalizeAgencyType(rawType)
    val idx = CANONICAL_AGENCY_ORDER.indexOf(normalized)
    return if (idx >= 0) idx else CANONICAL_AGENCY_ORDER.size
}

fun defaultLaborAgencies(now: Long = System.currentTimeMillis()): List<LaborAgency> {
    val list = mutableListOf<LaborAgency>()
    var order = 1

    fun addAgency(
        name: String,
        agencyType: String,
        trade: String,
        hasSubTypes: Boolean = false,
        isEpoxyWaterproofing: Boolean = false,
        isOnlyKarigar: Boolean = false
    ) {
        val idx = order++
        list.add(
            LaborAgency(
                id = "default_agency_${idx.toString().padStart(2, '0')}",
                name = name,
                agencyType = agencyType,
                trade = trade,
                hasSubTypes = hasSubTypes,
                isEpoxyWaterproofing = isEpoxyWaterproofing,
                isOnlyKarigar = isOnlyKarigar,
                orderIndex = idx,
                isActive = true,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    listOf("નવિનભાઈ", "શૈલેષભાઈ", "જયેશભાઈ", "કિસનભાઈ", "યુસુફભાઈ").forEach { name ->
        addAgency(name, "Contractors", "કારીગર, સળિયા, સેન્ટીંગ", hasSubTypes = true)
    }
    listOf("ભરતભાઈ", "જયેશભાઈ", "વાસુભાઈ", "નિલેશભાઈ", "ભરતભાઈ ટીકડી").forEach { name ->
        addAgency(name, "Tiles work agencies", "ટાઇલ્સ ફિટિંગ")
    }
    listOf("કમલેશભાઈ બચુભાઈ", "કમલેશ દાવલીયા", "ચંદુભાઈ", "કનુભાઈ", "રિયાજભાઈ").forEach { name ->
        addAgency(name, "Plumbers", "પ્લમ્બિંગ અને ડ્રેનેજ")
    }
    addAgency("વિજય જરીવાળા", "Electrician", "ઇલેક્ટ્રિકલ વાયરિંગ")
    listOf("રામવીરભાઈ", "જીતુ ટેક્ચર").forEach { name ->
        addAgency(name, "Color/laafi", "કલર / લાફી / ટેક્ચર")
    }
    addAgency("છોટુભાઈ ડિઝાઇન", "Others", "ડિઝાઇન વર્ક")
    addAgency("બત્તીભાઈ બ્રિક્સ", "Others", "બ્રિક્સ વર્ક")
    addAgency("ધ્રુવભાઈ", "Others", "Epoxy / Waterproofing", isEpoxyWaterproofing = true)
    addAgency("પંકજભાઇ નળિયા", "Others", "નળિયા ફિટિંગ")
    addAgency("બુધરાજ મોલ્ડિંગ", "Others", "મોલ્ડિંગ વર્ક", isOnlyKarigar = true)

    return list
}
