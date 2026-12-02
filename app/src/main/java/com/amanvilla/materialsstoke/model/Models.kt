package com.amanvilla.materialsstoke.model

const val BOOTSTRAP_SUPERVISOR_EMAIL = "TALPADADIV@gmail.com"

enum class UserRole(val firestoreValue: String, val label: String) {
    SUPERVISOR("supervisor", "Supervisor"),
    ENGINEER("engineer", "Engineer"),
    BUILDER("builder", "Builder");

    val canEdit: Boolean
        get() = this == SUPERVISOR || this == ENGINEER

    val canManageTeam: Boolean
        get() = this == SUPERVISOR

    companion object {
        fun fromString(value: String?): UserRole {
            return entries.firstOrNull {
                it.firestoreValue.equals(value?.trim(), ignoreCase = true)
            } ?: BUILDER
        }
    }
}

enum class StockStatus(val label: String) {
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock")
}

enum class StatusFilter(val label: String) {
    ALL("All"),
    IN_STOCK("In Stock"),
    LOW_STOCK("Low Stock"),
    OUT_OF_STOCK("Out of Stock")
}

enum class SortOption(val label: String) {
    RECENTLY_UPDATED("Recently Updated"),
    NAME_ASC("Name A-Z"),
    NAME_DESC("Name Z-A"),
    QUANTITY_LOW_HIGH("Quantity Low-High"),
    QUANTITY_HIGH_LOW("Quantity High-Low")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class DuplicateStrategy(val label: String) {
    SKIP("Skip Duplicates"),
    UPDATE("Update Existing")
}

enum class MainTab(val label: String) {
    STOCK("Stock"),
    SITES("Sites"),
    WORKSPACE("Workspace")
}

object MaterialCatalog {
    val categories = listOf(
        "Cement & Concrete",
        "Steel & Rebar",
        "Aggregates & Sand",
        "Bricks & Blocks",
        "Timber",
        "Plumbing",
        "Electrical",
        "Paint & Finishing",
        "Other"
    )

    val units = listOf(
        "Bags",
        "Tons",
        "m³",
        "kg",
        "Pcs",
        "Bundles",
        "Liters",
        "Rods",
        "Sheets"
    )
}

data class UserSession(
    val uid: String,
    val email: String,
    val displayName: String,
    val role: UserRole,
    val isDemo: Boolean = false
)

data class TeamMember(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: UserRole = UserRole.BUILDER,
    val updatedAt: Long = 0L
)

data class Site(
    val id: String = "",
    val name: String = "",
    val location: String = "",
    val notes: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val updatedBy: String = ""
) {
    val normalizedName: String
        get() = normalizeName(name)
}

data class MaterialItem(
    val id: String = "",
    val name: String = "",
    val category: String = MaterialCatalog.categories.first(),
    val siteId: String = "",
    val siteName: String = "",
    val quantity: Double = 0.0,
    val unit: String = MaterialCatalog.units.first(),
    val minThreshold: Double = 0.0,
    val notes: String = "",
    val updatedByUid: String = "",
    val updatedByName: String = "",
    val updatedAt: Long = 0L
) {
    val normalizedName: String
        get() = normalizeName(name)

    val safeQuantity: Double
        get() = quantity.coerceAtLeast(0.0)

    val status: StockStatus
        get() = when {
            safeQuantity <= 0.0 -> StockStatus.OUT_OF_STOCK
            safeQuantity <= minThreshold -> StockStatus.LOW_STOCK
            else -> StockStatus.IN_STOCK
        }
}

data class StockKpi(
    val totalItems: Int = 0,
    val lowStockCount: Int = 0,
    val outOfStockCount: Int = 0,
    val totalUnits: Double = 0.0
)

data class ImportSummary(
    val sitesCreated: Int = 0,
    val materialsAdded: Int = 0,
    val materialsUpdated: Int = 0,
    val duplicatesSkipped: Int = 0,
    val errors: List<String> = emptyList()
)

fun normalizeName(raw: String): String {
    return raw.trim().lowercase().replace(Regex("\\s+"), " ")
}

fun normalizeMaterialKey(siteId: String, materialName: String): String {
    return "${siteId.trim()}::${normalizeName(materialName)}"
}
