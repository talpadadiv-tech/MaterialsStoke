package com.amanvilla.materialsstoke.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.amanvilla.materialsstoke.model.ThemeMode

// Light Theme Palette ("Industrial Blueprint")
val LightBackground = Color(0xFFF4F6F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceVariant = Color(0xFFE8EEF5)
val LightPrimary = Color(0xFF1E3A5F)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFD6E4F5)
val LightOnPrimaryContainer = Color(0xFF0F2542)
val LightSecondary = Color(0xFFD97706)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFFEF3C7)
val LightOnSecondaryContainer = Color(0xFF78350F)
val LightOutline = Color(0xFFCBD5E1)
val LightOutlineVariant = Color(0xFFE2E8F0)
val LightOnBackground = Color(0xFF0F172A)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceVariant = Color(0xFF475569)

// Dark Theme Palette ("Industrial Blueprint")
val DarkBackground = Color(0xFF0F172A)
val DarkSurface = Color(0xFF1E293B)
val DarkSurfaceVariant = Color(0xFF293548)
val DarkPrimary = Color(0xFFF59E0B)
val DarkOnPrimary = Color(0xFF0F172A)
val DarkPrimaryContainer = Color(0xFF452A04)
val DarkOnPrimaryContainer = Color(0xFFFDE68A)
val DarkSecondary = Color(0xFF60A5FA)
val DarkOnSecondary = Color(0xFF0F172A)
val DarkSecondaryContainer = Color(0xFF1E3A5F)
val DarkOnSecondaryContainer = Color(0xFFDBEAFE)
val DarkOutline = Color(0xFF334155)
val DarkOutlineVariant = Color(0xFF283548)
val DarkOnBackground = Color(0xFFF8FAFC)
val DarkOnSurface = Color(0xFFF8FAFC)
val DarkOnSurfaceVariant = Color(0xFF94A3B8)

// Status Colors
val StatusInStock = Color(0xFF15803D)
val StatusLowStock = Color(0xFFD97706)
val StatusOutOfStock = Color(0xFFDC2626)

// Attendance & Report Accent Colors
val SafetyAmber = Color(0xFFF59E0B)
val SafetyAmberDark = Color(0xFFD97706)
val NavyDark = Color(0xFF0F172A)
val LabourBlue = Color(0xFF0284C7)

@Immutable
data class BlueprintStatusColors(
    val inStock: Color,
    val inStockContainer: Color,
    val inStockOnContainer: Color,
    val lowStock: Color,
    val lowStockContainer: Color,
    val lowStockOnContainer: Color,
    val outOfStock: Color,
    val outOfStockContainer: Color,
    val outOfStockOnContainer: Color,
    val whatsAppGreen: Color
)

private val LightBlueprintStatusColors = BlueprintStatusColors(
    inStock = StatusInStock,
    inStockContainer = Color(0xFFDCFCE7),
    inStockOnContainer = Color(0xFF14532D),
    lowStock = StatusLowStock,
    lowStockContainer = Color(0xFFFEF3C7),
    lowStockOnContainer = Color(0xFF78350F),
    outOfStock = StatusOutOfStock,
    outOfStockContainer = Color(0xFFFEE2E2),
    outOfStockOnContainer = Color(0xFF7F1D1D),
    whatsAppGreen = Color(0xFF128C7E)
)

private val DarkBlueprintStatusColors = BlueprintStatusColors(
    inStock = Color(0xFF22C55E),
    inStockContainer = Color(0xFF14532D),
    inStockOnContainer = Color(0xFFBBF7D0),
    lowStock = Color(0xFFF59E0B),
    lowStockContainer = Color(0xFF451A03),
    lowStockOnContainer = Color(0xFFFDE68A),
    outOfStock = Color(0xFFEF4444),
    outOfStockContainer = Color(0xFF450A0A),
    outOfStockOnContainer = Color(0xFFFECACA),
    whatsAppGreen = Color(0xFF25D366)
)

val LocalBlueprintStatusColors = staticCompositionLocalOf { LightBlueprintStatusColors }

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    onSecondaryContainer = LightOnSecondaryContainer,
    background = LightBackground,
    onBackground = LightOnBackground,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = StatusOutOfStock,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = Color(0xFFEF4444),
    onError = Color(0xFF0F172A)
)

val BlueprintTypography = Typography(
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

val TabularNumberStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum",
    fontWeight = FontWeight.Bold
)

@Composable
fun MaterialsStokeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val colorScheme = if (useDark) DarkColorScheme else LightColorScheme
    val statusColors = if (useDark) DarkBlueprintStatusColors else LightBlueprintStatusColors

    CompositionLocalProvider(LocalBlueprintStatusColors provides statusColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = BlueprintTypography,
            content = content
        )
    }
}
