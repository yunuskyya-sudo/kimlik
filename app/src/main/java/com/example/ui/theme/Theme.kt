package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.ThemePreference

// 1. Safir & Arduvaz (Global Slate — Default WCAG AA/AAA Standard)
private val GlobalSlateLightColors = lightColorScheme(
    primary = GlobalPrimaryLight,
    onPrimary = OnGlobalPrimaryLight,
    primaryContainer = GlobalContainerLight,
    onPrimaryContainer = OnGlobalContainerLight,
    secondary = GlobalSecondaryLight,
    onSecondary = OnGlobalSecondaryLight,
    secondaryContainer = GlobalSecondaryContainerLight,
    onSecondaryContainer = OnGlobalSecondaryContainerLight,
    tertiary = GlobalTertiaryLight,
    onTertiary = OnGlobalTertiaryLight,
    tertiaryContainer = GlobalTertiaryContainerLight,
    onTertiaryContainer = OnGlobalTertiaryContainerLight,
    background = GlobalBgLight,
    onBackground = GlobalInkLight,
    surface = GlobalBgLight,
    onSurface = GlobalInkLight,
    surfaceContainerLowest = GlobalSurfaceLowestLight,
    surfaceContainerLow = GlobalSurfaceLowLight,
    surfaceContainer = GlobalSurfaceMedLight,
    surfaceContainerHigh = GlobalSurfaceHighLight,
    surfaceVariant = GlobalSurfaceMedLight,
    onSurfaceVariant = GlobalMutedInkLight,
    outline = GlobalOutlineLight,
    outlineVariant = GlobalOutlineVariantLight,
    error = GlobalErrorLight,
    errorContainer = GlobalErrorContainerLight
)

private val GlobalSlateDarkColors = darkColorScheme(
    primary = GlobalPrimaryDark,
    onPrimary = OnGlobalPrimaryDark,
    primaryContainer = GlobalContainerDark,
    onPrimaryContainer = OnGlobalContainerDark,
    secondary = GlobalSecondaryDark,
    onSecondary = OnGlobalSecondaryDark,
    secondaryContainer = GlobalSecondaryContainerDark,
    onSecondaryContainer = OnGlobalSecondaryContainerDark,
    tertiary = GlobalTertiaryDark,
    onTertiary = OnGlobalTertiaryDark,
    tertiaryContainer = GlobalTertiaryContainerDark,
    onTertiaryContainer = OnGlobalTertiaryContainerDark,
    background = GlobalBgDark,
    onBackground = GlobalInkDark,
    surface = GlobalBgDark,
    onSurface = GlobalInkDark,
    surfaceContainerLowest = GlobalSurfaceLowestDark,
    surfaceContainerLow = GlobalSurfaceLowDark,
    surfaceContainer = GlobalSurfaceMedDark,
    surfaceContainerHigh = GlobalSurfaceHighDark,
    surfaceVariant = GlobalSurfaceMedDark,
    onSurfaceVariant = GlobalMutedInkDark,
    outline = GlobalOutlineDark,
    outlineVariant = GlobalOutlineVariantDark,
    error = GlobalErrorDark,
    errorContainer = GlobalErrorContainerDark
)

// 2. Gece Indigosu (Midnight Indigo & Crisp Lavender-Slate)
private val IndigoLightColors = lightColorScheme(
    primary = Color(0xFF4338CA),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFC7D2FE),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF3730A3),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDDFF8),
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = Color(0xFFB45309),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFDE68A),
    onTertiaryContainer = Color(0xFF451A03),
    background = Color(0xFFEEF0FD),
    onBackground = Color(0xFF111428),
    surface = Color(0xFFEEF0FD),
    onSurface = Color(0xFF111428),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFE3E6FA),
    surfaceContainer = Color(0xFFD5D9F6),
    surfaceContainerHigh = Color(0xFFC5CBF0),
    surfaceVariant = Color(0xFFD5D9F6),
    onSurfaceVariant = Color(0xFF424769),
    outline = Color(0xFFA2AAE0),
    outlineVariant = Color(0xFFCCD2F0),
    error = GlobalErrorLight,
    errorContainer = GlobalErrorContainerLight
)

private val IndigoDarkColors = darkColorScheme(
    primary = Color(0xFF818CF8),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF334155),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0D111C),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF0D111C),
    onSurface = Color(0xFFF3F4F6),
    surfaceContainerLowest = Color(0xFF131826),
    surfaceContainerLow = Color(0xFF181E2E),
    surfaceContainer = Color(0xFF1F273B),
    surfaceContainerHigh = Color(0xFF29324A),
    surfaceVariant = Color(0xFF1F273B),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF4B5563),
    outlineVariant = Color(0xFF2B3447),
    error = GlobalErrorDark,
    errorContainer = GlobalErrorContainerDark
)

// 3. Kuzey Monokrom (Nordic Monochrome — Architectural Gallery Stone & Charcoal)
private val NordicLightColors = lightColorScheme(
    primary = Color(0xFF18181B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD4D4D8),
    onPrimaryContainer = Color(0xFF09090B),
    secondary = Color(0xFF3F3F46),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE4E4E7),
    onSecondaryContainer = Color(0xFF18181B),
    tertiary = Color(0xFF2563EB),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBFDBFE),
    onTertiaryContainer = Color(0xFF1E3A8A),
    background = Color(0xFFF0F0F3),
    onBackground = Color(0xFF141417),
    surface = Color(0xFFF0F0F3),
    onSurface = Color(0xFF141417),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFE6E6EA),
    surfaceContainer = Color(0xFFD9D9DF),
    surfaceContainerHigh = Color(0xFFCBCBD2),
    surfaceVariant = Color(0xFFD9D9DF),
    onSurfaceVariant = Color(0xFF4A4A52),
    outline = Color(0xFFA8A8B3),
    outlineVariant = Color(0xFFD0D0D7),
    error = GlobalErrorLight,
    errorContainer = GlobalErrorContainerLight
)

private val NordicDarkColors = darkColorScheme(
    primary = Color(0xFFF4F4F5),
    onPrimary = Color(0xFF18181B),
    primaryContainer = Color(0xFF3F3F46),
    onPrimaryContainer = Color(0xFFFAFAFA),
    secondary = Color(0xFFA1A1AA),
    onSecondary = Color(0xFF18181B),
    secondaryContainer = Color(0xFF27272A),
    onSecondaryContainer = Color(0xFFE4E4E7),
    tertiary = Color(0xFF60A5FA),
    onTertiary = Color(0xFF0B1F4B),
    tertiaryContainer = Color(0xFF1E3A5F),
    onTertiaryContainer = Color(0xFFDBEAFE),
    background = Color(0xFF09090B),
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF09090B),
    onSurface = Color(0xFFF4F4F5),
    surfaceContainerLowest = Color(0xFF121215),
    surfaceContainerLow = Color(0xFF18181B),
    surfaceContainer = Color(0xFF222226),
    surfaceContainerHigh = Color(0xFF2E2E33),
    surfaceVariant = Color(0xFF222226),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF52525B),
    outlineVariant = Color(0xFF27272A),
    error = GlobalErrorDark,
    errorContainer = GlobalErrorContainerDark
)

// 4. Okyanus Celigi (Ocean Steel Blue & Crisp Sea-Ice Canvas)
private val OceanSteelLightColors = lightColorScheme(
    primary = Color(0xFF026AA2),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFBAE6FD),
    onPrimaryContainer = Color(0xFF082F49),
    secondary = Color(0xFF0E7490),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF164E63),
    tertiary = Color(0xFF0369A1),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF0C4A6E),
    background = Color(0xFFECF5FB),
    onBackground = Color(0xFF0B1C29),
    surface = Color(0xFFECF5FB),
    onSurface = Color(0xFF0B1C29),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFDFEFF9),
    surfaceContainer = Color(0xFFCDE6F5),
    surfaceContainerHigh = Color(0xFFB9DBEF),
    surfaceVariant = Color(0xFFCDE6F5),
    onSurfaceVariant = Color(0xFF3A556A),
    outline = Color(0xFF8EC0DF),
    outlineVariant = Color(0xFFC1DDEF),
    error = GlobalErrorLight,
    errorContainer = GlobalErrorContainerLight
)

private val OceanSteelDarkColors = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF082F49),
    primaryContainer = Color(0xFF075985),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF334155),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFF22D3EE),
    onTertiary = Color(0xFF083344),
    tertiaryContainer = Color(0xFF155E75),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = Color(0xFF0A121D),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF0A121D),
    onSurface = Color(0xFFF1F5F9),
    surfaceContainerLowest = Color(0xFF101B2B),
    surfaceContainerLow = Color(0xFF152236),
    surfaceContainer = Color(0xFF1D2C42),
    surfaceContainerHigh = Color(0xFF263852),
    surfaceVariant = Color(0xFF1D2C42),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF233247),
    error = GlobalErrorDark,
    errorContainer = GlobalErrorContainerDark
)

// 5. Sicak Tas & Kehribar (Warm Travertine Stone & Rich Amber)
private val WarmStoneLightColors = lightColorScheme(
    primary = Color(0xFFB45309),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFDE68A),
    onPrimaryContainer = Color(0xFF451A03),
    secondary = Color(0xFF78716C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE7E0D5),
    onSecondaryContainer = Color(0xFF1C1917),
    tertiary = Color(0xFF0369A1),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFBAE6FD),
    onTertiaryContainer = Color(0xFF0C4A6E),
    background = Color(0xFFF8F3E9),
    onBackground = Color(0xFF1C1814),
    surface = Color(0xFFF8F3E9),
    onSurface = Color(0xFF1C1814),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1E8D8),
    surfaceContainer = Color(0xFFE7DBC5),
    surfaceContainerHigh = Color(0xFFDBCCB0),
    surfaceVariant = Color(0xFFE7DBC5),
    onSurfaceVariant = Color(0xFF5A5144),
    outline = Color(0xFFCBB898),
    outlineVariant = Color(0xFFE1D5BE),
    error = GlobalErrorLight,
    errorContainer = GlobalErrorContainerLight
)

private val WarmStoneDarkColors = darkColorScheme(
    primary = Color(0xFFF59E0B),
    onPrimary = Color(0xFF451A03),
    primaryContainer = Color(0xFF78350F),
    onPrimaryContainer = Color(0xFFFEF3C7),
    secondary = Color(0xFFA8A29E),
    onSecondary = Color(0xFF1C1917),
    secondaryContainer = Color(0xFF44403C),
    onSecondaryContainer = Color(0xFFE7E5E4),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF082F49),
    tertiaryContainer = Color(0xFF075985),
    onTertiaryContainer = Color(0xFFE0F2FE),
    background = Color(0xFF141210),
    onBackground = Color(0xFFF5F5F4),
    surface = Color(0xFF141210),
    onSurface = Color(0xFFF5F5F4),
    surfaceContainerLowest = Color(0xFF1A1715),
    surfaceContainerLow = Color(0xFF201C1A),
    surfaceContainer = Color(0xFF292524),
    surfaceContainerHigh = Color(0xFF36312F),
    surfaceVariant = Color(0xFF292524),
    onSurfaceVariant = Color(0xFFA8A29E),
    outline = Color(0xFF57534E),
    outlineVariant = Color(0xFF332E2B),
    error = GlobalErrorDark,
    errorContainer = GlobalErrorContainerDark
)

// 6. Kizil & Arduvaz (Global Standard Crimson Red & Soft Rose-Slate — WCAG AA/AAA)
private val CrimsonSlateLightColors = lightColorScheme(
    primary = Color(0xFFB91C1C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFECACA),
    onPrimaryContainer = Color(0xFF7F1D1D),
    secondary = Color(0xFF9F1239),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFDE0E6),
    onSecondaryContainer = Color(0xFF4C0519),
    tertiary = Color(0xFF475569),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE2E8F0),
    onTertiaryContainer = Color(0xFF1E293B),
    background = Color(0xFFFDF2F2),
    onBackground = Color(0xFF211214),
    surface = Color(0xFFFDF2F2),
    onSurface = Color(0xFF211214),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFAE5E6),
    surfaceContainer = Color(0xFFF4D5D7),
    surfaceContainerHigh = Color(0xFFECC2C5),
    surfaceVariant = Color(0xFFF4D5D7),
    onSurfaceVariant = Color(0xFF664348),
    outline = Color(0xFFDFA3A8),
    outlineVariant = Color(0xFFF0CBCE),
    error = Color(0xFF991B1B),
    errorContainer = Color(0xFFFECACA)
)

private val CrimsonSlateDarkColors = darkColorScheme(
    primary = Color(0xFFF87171),               // Luminous Coral Crimson 400 (eye-resting on dark)
    onPrimary = Color(0xFF450A0A),
    primaryContainer = Color(0xFF7F1D1D),      // Deep Crimson 900
    onPrimaryContainer = Color(0xFFFEE2E2),
    secondary = Color(0xFFA1A1AA),             // Neutral Zinc 400
    onSecondary = Color(0xFF18181B),
    secondaryContainer = Color(0xFF27272A),
    onSecondaryContainer = Color(0xFFE4E4E7),
    tertiary = Color(0xFFFB7185),              // Refined Rose 400
    onTertiary = Color(0xFF4C0519),
    tertiaryContainer = Color(0xFF881337),
    onTertiaryContainer = Color(0xFFFFE4E6),
    background = Color(0xFF0E0F12),            // Deep Carbon Slate
    onBackground = Color(0xFFF4F4F5),
    surface = Color(0xFF0E0F12),
    onSurface = Color(0xFFF4F4F5),
    surfaceContainerLowest = Color(0xFF141519),
    surfaceContainerLow = Color(0xFF1A1C22),
    surfaceContainer = Color(0xFF23252D),
    surfaceContainerHigh = Color(0xFF2E313B),
    surfaceVariant = Color(0xFF23252D),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF52525B),
    outlineVariant = Color(0xFF2B2D36),
    error = Color(0xFFFCA5A5),
    errorContainer = Color(0xFF7F1D1D)
)

// 7. Zumrut Orman (Emerald Forest — Rich Botanical Green & Fresh Mint Canvas)
private val EmeraldForestLightColors = lightColorScheme(
    primary = Color(0xFF047857),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFA7F3D0),
    onPrimaryContainer = Color(0xFF022C22),
    secondary = Color(0xFF3F6212),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD9F99D),
    onSecondaryContainer = Color(0xFF1A2E05),
    tertiary = Color(0xFF0F766E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF99F6E4),
    onTertiaryContainer = Color(0xFF134E4A),
    background = Color(0xFFEBF7F1),
    onBackground = Color(0xFF0B2017),
    surface = Color(0xFFEBF7F1),
    onSurface = Color(0xFF0B2017),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFDDF1E7),
    surfaceContainer = Color(0xFFCAE7D9),
    surfaceContainerHigh = Color(0xFFB4DCC9),
    surfaceVariant = Color(0xFFCAE7D9),
    onSurfaceVariant = Color(0xFF2F5445),
    outline = Color(0xFF82C4A6),
    outlineVariant = Color(0xFFBCDEC9),
    error = GlobalErrorLight,
    errorContainer = GlobalErrorContainerLight
)

private val EmeraldForestDarkColors = darkColorScheme(
    primary = Color(0xFF34D399),
    onPrimary = Color(0xFF052E1E),
    primaryContainer = Color(0xFF065F46),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Color(0xFFA3E635),
    onSecondary = Color(0xFF1A2E05),
    secondaryContainer = Color(0xFF365314),
    onSecondaryContainer = Color(0xFFECFCCB),
    tertiary = Color(0xFF2DD4BF),
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF115E59),
    onTertiaryContainer = Color(0xFFCCFBF1),
    background = Color(0xFF091310),
    onBackground = Color(0xFFECFDF5),
    surface = Color(0xFF091310),
    onSurface = Color(0xFFECFDF5),
    surfaceContainerLowest = Color(0xFF0F1C18),
    surfaceContainerLow = Color(0xFF14241F),
    surfaceContainer = Color(0xFF1B2F29),
    surfaceContainerHigh = Color(0xFF243D35),
    surfaceVariant = Color(0xFF1B2F29),
    onSurfaceVariant = Color(0xFF9BB5AA),
    outline = Color(0xFF436156),
    outlineVariant = Color(0xFF233830),
    error = GlobalErrorDark,
    errorContainer = GlobalErrorContainerDark
)

// 8. Kraliyet Ametist (Royal Amethyst — Vibrant Violet & Distinct Lavender Mist)
private val RoyalAmethystLightColors = lightColorScheme(
    primary = Color(0xFF7C3AED),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDDD6FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = Color(0xFF9333EA),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9D5FF),
    onSecondaryContainer = Color(0xFF3B0764),
    tertiary = Color(0xFFDB2777),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFBCFE8),
    onTertiaryContainer = Color(0xFF831843),
    background = Color(0xFFF3EEFD),
    onBackground = Color(0xFF1B1130),
    surface = Color(0xFFF3EEFD),
    onSurface = Color(0xFF1B1130),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFE9E0FB),
    surfaceContainer = Color(0xFFDBD0F7),
    surfaceContainerHigh = Color(0xFFCABAF2),
    surfaceVariant = Color(0xFFDBD0F7),
    onSurfaceVariant = Color(0xFF4F4072),
    outline = Color(0xFFB098EA),
    outlineVariant = Color(0xFFD3C5F4),
    error = GlobalErrorLight,
    errorContainer = GlobalErrorContainerLight
)

private val RoyalAmethystDarkColors = darkColorScheme(
    primary = Color(0xFFC084FC),
    onPrimary = Color(0xFF2E1065),
    primaryContainer = Color(0xFF5B21B6),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = Color(0xFFA78BFA),
    onSecondary = Color(0xFF1E1B4B),
    secondaryContainer = Color(0xFF4C1D95),
    onSecondaryContainer = Color(0xFFEDE9FE),
    tertiary = Color(0xFFF472B6),
    onTertiary = Color(0xFF500724),
    tertiaryContainer = Color(0xFF9D174D),
    onTertiaryContainer = Color(0xFFFCE7F3),
    background = Color(0xFF0F0B1A),
    onBackground = Color(0xFFF5F3FF),
    surface = Color(0xFF0F0B1A),
    onSurface = Color(0xFFF5F3FF),
    surfaceContainerLowest = Color(0xFF151024),
    surfaceContainerLow = Color(0xFF1C1630),
    surfaceContainer = Color(0xFF251D3D),
    surfaceContainerHigh = Color(0xFF31274F),
    surfaceVariant = Color(0xFF251D3D),
    onSurfaceVariant = Color(0xFFABA0C7),
    outline = Color(0xFF544778),
    outlineVariant = Color(0xFF2E2547),
    error = GlobalErrorDark,
    errorContainer = GlobalErrorContainerDark
)

// 9. Gun Batimi Bakir (Sunset Terracotta — Rich Clay Orange & Sun-Warmed Sand)
private val SunsetTerracottaLightColors = lightColorScheme(
    primary = Color(0xFFC2410C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFED7AA),
    onPrimaryContainer = Color(0xFF431407),
    secondary = Color(0xFFB45309),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFDE68A),
    onSecondaryContainer = Color(0xFF451A03),
    tertiary = Color(0xFFBE123C),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFECDD3),
    onTertiaryContainer = Color(0xFF881337),
    background = Color(0xFFFDF2E9),
    onBackground = Color(0xFF26140A),
    surface = Color(0xFFFDF2E9),
    onSurface = Color(0xFF26140A),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9E5D5),
    surfaceContainer = Color(0xFFF2D5BE),
    surfaceContainerHigh = Color(0xFFE9C2A4),
    surfaceVariant = Color(0xFFF2D5BE),
    onSurfaceVariant = Color(0xFF6B4733),
    outline = Color(0xFFDEA67F),
    outlineVariant = Color(0xFFEDCBB2),
    error = GlobalErrorLight,
    errorContainer = GlobalErrorContainerLight
)

private val SunsetTerracottaDarkColors = darkColorScheme(
    primary = Color(0xFFFB923C),
    onPrimary = Color(0xFF431407),
    primaryContainer = Color(0xFF9A3412),
    onPrimaryContainer = Color(0xFFFFEDD5),
    secondary = Color(0xFFFBBF24),
    onSecondary = Color(0xFF451A03),
    secondaryContainer = Color(0xFF78350F),
    onSecondaryContainer = Color(0xFFFEF3C7),
    tertiary = Color(0xFFFB7185),
    onTertiary = Color(0xFF4C0519),
    tertiaryContainer = Color(0xFF881337),
    onTertiaryContainer = Color(0xFFFFE4E6),
    background = Color(0xFF160F0B),
    onBackground = Color(0xFFFFF7ED),
    surface = Color(0xFF160F0B),
    onSurface = Color(0xFFFFF7ED),
    surfaceContainerLowest = Color(0xFF1E1510),
    surfaceContainerLow = Color(0xFF261B15),
    surfaceContainer = Color(0xFF31231B),
    surfaceContainerHigh = Color(0xFF3F2D23),
    surfaceVariant = Color(0xFF31231B),
    onSurfaceVariant = Color(0xFFC4A795),
    outline = Color(0xFF6B5040),
    outlineVariant = Color(0xFF3B2B21),
    error = GlobalErrorDark,
    errorContainer = GlobalErrorContainerDark
)

// 10. Ege Turkuazi (Aegean Turquoise — Vivid Aegean Teal & Crisp Seafoam Canvas)
private val AegeanTurquoiseLightColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF99F6E4),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = Color(0xFF0284C7),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFBAE6FD),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = Color(0xFF059669),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFA7F3D0),
    onTertiaryContainer = Color(0xFF065F46),
    background = Color(0xFFE9F7F5),
    onBackground = Color(0xFF0A2120),
    surface = Color(0xFFE9F7F5),
    onSurface = Color(0xFF0A2120),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFDAF1EE),
    surfaceContainer = Color(0xFFC6E7E3),
    surfaceContainerHigh = Color(0xFFB0DCD6),
    surfaceVariant = Color(0xFFC6E7E3),
    onSurfaceVariant = Color(0xFF2F5754),
    outline = Color(0xFF7BC4BC),
    outlineVariant = Color(0xFFB9DFDA),
    error = GlobalErrorLight,
    errorContainer = GlobalErrorContainerLight
)

private val AegeanTurquoiseDarkColors = darkColorScheme(
    primary = Color(0xFF2DD4BF),
    onPrimary = Color(0xFF042F2E),
    primaryContainer = Color(0xFF115E59),
    onPrimaryContainer = Color(0xFFCCFBF1),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF082F49),
    secondaryContainer = Color(0xFF075985),
    onSecondaryContainer = Color(0xFFE0F2FE),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF052E1E),
    tertiaryContainer = Color(0xFF065F46),
    onTertiaryContainer = Color(0xFFD1FAE5),
    background = Color(0xFF071415),
    onBackground = Color(0xFFF0FDFA),
    surface = Color(0xFF071415),
    onSurface = Color(0xFFF0FDFA),
    surfaceContainerLowest = Color(0xFF0C1D1E),
    surfaceContainerLow = Color(0xFF112527),
    surfaceContainer = Color(0xFF183134),
    surfaceContainerHigh = Color(0xFF203F43),
    surfaceVariant = Color(0xFF183134),
    onSurfaceVariant = Color(0xFF92B5B2),
    outline = Color(0xFF3D615E),
    outlineVariant = Color(0xFF1E393C),
    error = GlobalErrorDark,
    errorContainer = GlobalErrorContainerDark
)

// 11. Bogurtlen & Gul (Berry Plum — Rich Magenta Rose & Blush Canvas)
private val BerryPlumLightColors = lightColorScheme(
    primary = Color(0xFFBE185D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFBCFE8),
    onPrimaryContainer = Color(0xFF500724),
    secondary = Color(0xFF86198F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF5D0FE),
    onSecondaryContainer = Color(0xFF4A044E),
    tertiary = Color(0xFFE11D48),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFECDD3),
    onTertiaryContainer = Color(0xFF881337),
    background = Color(0xFFFDF0F6),
    onBackground = Color(0xFF280E1C),
    surface = Color(0xFFFDF0F6),
    onSurface = Color(0xFF280E1C),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF9E1EC),
    surfaceContainer = Color(0xFFF2CEE0),
    surfaceContainerHigh = Color(0xFFE9B9D1),
    surfaceVariant = Color(0xFFF2CEE0),
    onSurfaceVariant = Color(0xFF693E56),
    outline = Color(0xFFDC96BA),
    outlineVariant = Color(0xFFECC5D9),
    error = GlobalErrorLight,
    errorContainer = GlobalErrorContainerLight
)

private val BerryPlumDarkColors = darkColorScheme(
    primary = Color(0xFFF472B6),
    onPrimary = Color(0xFF500724),
    primaryContainer = Color(0xFF9D174D),
    onPrimaryContainer = Color(0xFFFCE7F3),
    secondary = Color(0xFFE879F9),
    onSecondary = Color(0xFF4A044E),
    secondaryContainer = Color(0xFF701A75),
    onSecondaryContainer = Color(0xFFFAE8FF),
    tertiary = Color(0xFFFB7185),
    onTertiary = Color(0xFF4C0519),
    tertiaryContainer = Color(0xFF9F1239),
    onTertiaryContainer = Color(0xFFFFE4E6),
    background = Color(0xFF170B13),
    onBackground = Color(0xFFFDF2F8),
    surface = Color(0xFF170B13),
    onSurface = Color(0xFFFDF2F8),
    surfaceContainerLowest = Color(0xFF20101B),
    surfaceContainerLow = Color(0xFF291523),
    surfaceContainer = Color(0xFF351C2D),
    surfaceContainerHigh = Color(0xFF44253B),
    surfaceVariant = Color(0xFF351C2D),
    onSurfaceVariant = Color(0xFFC59EB4),
    outline = Color(0xFF6E475D),
    outlineVariant = Color(0xFF3E2235),
    error = GlobalErrorDark,
    errorContainer = GlobalErrorContainerDark
)

// 12. Obsidyen & Altin (Obsidian Gold — Executive Warm Ivory & Burnished Gold)
private val ObsidianGoldLightColors = lightColorScheme(
    primary = Color(0xFF9A6B16),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFDE68A),
    onPrimaryContainer = Color(0xFF422006),
    secondary = Color(0xFF1E293B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE4EE),
    onSecondaryContainer = Color(0xFF0F172A),
    tertiary = Color(0xFFB45309),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFED7AA),
    onTertiaryContainer = Color(0xFF7C2D12),
    background = Color(0xFFF7F2E6),
    onBackground = Color(0xFF16130C),
    surface = Color(0xFFF7F2E6),
    onSurface = Color(0xFF16130C),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEFE7D4),
    surfaceContainer = Color(0xFFE4D8BE),
    surfaceContainerHigh = Color(0xFFD7C7A5),
    surfaceVariant = Color(0xFFE4D8BE),
    onSurfaceVariant = Color(0xFF594F3C),
    outline = Color(0xFFC5B184),
    outlineVariant = Color(0xFFDDD1B4),
    error = GlobalErrorLight,
    errorContainer = GlobalErrorContainerLight
)

private val ObsidianGoldDarkColors = darkColorScheme(
    primary = Color(0xFFE5BE5C),
    onPrimary = Color(0xFF241802),
    primaryContainer = Color(0xFF574110),
    onPrimaryContainer = Color(0xFFFEF3C7),
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF0F172A),
    secondaryContainer = Color(0xFF1E293B),
    onSecondaryContainer = Color(0xFFE2E8F0),
    tertiary = Color(0xFFF59E0B),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0C111D),
    onBackground = Color(0xFFF8F5EB),
    surface = Color(0xFF0C111D),
    onSurface = Color(0xFFF8F5EB),
    surfaceContainerLowest = Color(0xFF12192A),
    surfaceContainerLow = Color(0xFF172035),
    surfaceContainer = Color(0xFF1E2942),
    surfaceContainerHigh = Color(0xFF273554),
    surfaceVariant = Color(0xFF1E2942),
    onSurfaceVariant = Color(0xFFB3AB96),
    outline = Color(0xFF57503E),
    outlineVariant = Color(0xFF27324A),
    error = GlobalErrorDark,
    errorContainer = GlobalErrorContainerDark
)

fun palettePreviewSwatches(palette: AppColorPalette): Triple<Color, Color, Color> = when (palette) {
    AppColorPalette.GLOBAL_SLATE -> Triple(Color(0xFF2563EB), Color(0xFF475569), Color(0xFFF8FAFC))
    AppColorPalette.CRIMSON_SLATE -> Triple(Color(0xFFB91C1C), Color(0xFF18181B), Color(0xFFFEE2E2))
    AppColorPalette.MIDNIGHT_INDIGO -> Triple(Color(0xFF4338CA), Color(0xFFB45309), Color(0xFFF3F4F6))
    AppColorPalette.NORDIC_MONO -> Triple(Color(0xFF18181B), Color(0xFF2563EB), Color(0xFFF4F4F5))
    AppColorPalette.OCEAN_STEEL -> Triple(Color(0xFF0369A1), Color(0xFF0E7490), Color(0xFFF1F5F9))
    AppColorPalette.WARM_STONE -> Triple(Color(0xFFB45309), Color(0xFF57534E), Color(0xFFF5F5F4))
    AppColorPalette.EMERALD_FOREST -> Triple(Color(0xFF047857), Color(0xFF34D399), Color(0xFFD1FAE5))
    AppColorPalette.ROYAL_AMETHYST -> Triple(Color(0xFF7C3AED), Color(0xFFDB2777), Color(0xFFEDE9FE))
    AppColorPalette.SUNSET_TERRACOTTA -> Triple(Color(0xFFC2410C), Color(0xFFFBBF24), Color(0xFFFFEDD5))
    AppColorPalette.AEGEAN_TURQUOISE -> Triple(Color(0xFF0F766E), Color(0xFF2DD4BF), Color(0xFFCCFBF1))
    AppColorPalette.BERRY_PLUM -> Triple(Color(0xFFBE185D), Color(0xFF86198F), Color(0xFFFCE7F3))
    AppColorPalette.OBSIDIAN_GOLD -> Triple(Color(0xFFE5BE5C), Color(0xFF0C111D), Color(0xFFFEF3C7))
}

internal fun resolvePaletteScheme(palette: AppColorPalette, darkTheme: Boolean): ColorScheme = when (palette) {
    AppColorPalette.GLOBAL_SLATE -> if (darkTheme) GlobalSlateDarkColors else GlobalSlateLightColors
    AppColorPalette.CRIMSON_SLATE -> if (darkTheme) CrimsonSlateDarkColors else CrimsonSlateLightColors
    AppColorPalette.MIDNIGHT_INDIGO -> if (darkTheme) IndigoDarkColors else IndigoLightColors
    AppColorPalette.NORDIC_MONO -> if (darkTheme) NordicDarkColors else NordicLightColors
    AppColorPalette.OCEAN_STEEL -> if (darkTheme) OceanSteelDarkColors else OceanSteelLightColors
    AppColorPalette.WARM_STONE -> if (darkTheme) WarmStoneDarkColors else WarmStoneLightColors
    AppColorPalette.EMERALD_FOREST -> if (darkTheme) EmeraldForestDarkColors else EmeraldForestLightColors
    AppColorPalette.ROYAL_AMETHYST -> if (darkTheme) RoyalAmethystDarkColors else RoyalAmethystLightColors
    AppColorPalette.SUNSET_TERRACOTTA -> if (darkTheme) SunsetTerracottaDarkColors else SunsetTerracottaLightColors
    AppColorPalette.AEGEAN_TURQUOISE -> if (darkTheme) AegeanTurquoiseDarkColors else AegeanTurquoiseLightColors
    AppColorPalette.BERRY_PLUM -> if (darkTheme) BerryPlumDarkColors else BerryPlumLightColors
    AppColorPalette.OBSIDIAN_GOLD -> if (darkTheme) ObsidianGoldDarkColors else ObsidianGoldLightColors
}

val KimlikIzShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KimlikIzTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    colorPalette: AppColorPalette = AppColorPalette.GLOBAL_SLATE,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> resolvePaletteScheme(colorPalette, darkTheme)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = KimlikIzTypography,
        shapes = KimlikIzShapes,
        content = content
    )
}
