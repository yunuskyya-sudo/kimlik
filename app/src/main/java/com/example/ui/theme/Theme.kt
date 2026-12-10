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

// 1. Adacayi & Toprak (Sage Editorial)
private val SageLightColors = lightColorScheme(
    primary = SagePrimaryLight,
    onPrimary = OnSagePrimaryLight,
    primaryContainer = SageContainerLight,
    onPrimaryContainer = OnSageContainerLight,
    secondary = ClaySecondaryLight,
    onSecondary = OnClaySecondaryLight,
    secondaryContainer = ClayContainerLight,
    onSecondaryContainer = OnClayContainerLight,
    tertiary = SlateTertiaryLight,
    onTertiary = OnSlateTertiaryLight,
    tertiaryContainer = SlateContainerLight,
    onTertiaryContainer = OnSlateTertiaryContainerLight,
    background = AlabasterBackgroundLight,
    onBackground = CharcoalInkLight,
    surface = AlabasterBackgroundLight,
    onSurface = CharcoalInkLight,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = SurfaceLowLight,
    surfaceContainer = SurfaceMedLight,
    surfaceContainerHigh = SurfaceHighLight,
    surfaceVariant = SurfaceMedLight,
    onSurfaceVariant = GraphiteVariantLight,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = ErrorLight,
    errorContainer = ErrorContainerLight
)

private val SageDarkColors = darkColorScheme(
    primary = SagePrimaryDark,
    onPrimary = OnSagePrimaryDark,
    primaryContainer = SageContainerDark,
    onPrimaryContainer = OnSageContainerDark,
    secondary = ClaySecondaryDark,
    onSecondary = OnClaySecondaryDark,
    secondaryContainer = ClayContainerDark,
    onSecondaryContainer = OnClayContainerDark,
    tertiary = SlateTertiaryDark,
    onTertiary = OnSlateTertiaryDark,
    tertiaryContainer = SlateContainerDark,
    onTertiaryContainer = OnSlateTertiaryContainerDark,
    background = ObsidianBackgroundDark,
    onBackground = OffWhiteInkDark,
    surface = ObsidianBackgroundDark,
    onSurface = OffWhiteInkDark,
    surfaceContainerLowest = Color(0xFF171B18),
    surfaceContainerLow = SurfaceLowDark,
    surfaceContainer = SurfaceMedDark,
    surfaceContainerHigh = SurfaceHighDark,
    surfaceVariant = SurfaceMedDark,
    onSurfaceVariant = GraphiteVariantDark,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
    error = ErrorDark,
    errorContainer = ErrorContainerDark
)

// 2. Gece Indigosu (Midnight Indigo & Warm Gold)
private val IndigoLightColors = lightColorScheme(
    primary = Color(0xFF283D70),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD9E2FA),
    onPrimaryContainer = Color(0xFF0E1B3B),
    secondary = Color(0xFFA66E2E),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFCE7C8),
    onSecondaryContainer = Color(0xFF3A2206),
    tertiary = Color(0xFF3E6B6B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD2ECEC),
    onTertiaryContainer = Color(0xFF0E2929),
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF151924),
    surface = Color(0xFFF7F8FC),
    onSurface = Color(0xFF151924),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFEEF1F8),
    surfaceContainer = Color(0xFFE5E9F3),
    surfaceContainerHigh = Color(0xFFDCE1EE),
    surfaceVariant = Color(0xFFE5E9F3),
    onSurfaceVariant = Color(0xFF4C5366),
    outline = Color(0xFFB7BFD1),
    outlineVariant = Color(0xFFD8DEE9)
)

private val IndigoDarkColors = darkColorScheme(
    primary = Color(0xFF9EB8F5),
    onPrimary = Color(0xFF0C1D42),
    primaryContainer = Color(0xFF1E325E),
    onPrimaryContainer = Color(0xFFDCE5FF),
    secondary = Color(0xFFE8B878),
    onSecondary = Color(0xFF422706),
    secondaryContainer = Color(0xFF5D3A10),
    onSecondaryContainer = Color(0xFFFFE6C7),
    tertiary = Color(0xFF95D1D1),
    onTertiary = Color(0xFF0A2E2E),
    tertiaryContainer = Color(0xFF1E4B4B),
    onTertiaryContainer = Color(0xFFCDEFEF),
    background = Color(0xFF0E121B),
    onBackground = Color(0xFFE9ECF5),
    surface = Color(0xFF0E121B),
    onSurface = Color(0xFFE9ECF5),
    surfaceContainerLowest = Color(0xFF131824),
    surfaceContainerLow = Color(0xFF171D2B),
    surfaceContainer = Color(0xFF1E2536),
    surfaceContainerHigh = Color(0xFF273045),
    surfaceVariant = Color(0xFF1E2536),
    onSurfaceVariant = Color(0xFFAAB3C9),
    outline = Color(0xFF454E63),
    outlineVariant = Color(0xFF2A3245)
)

// 3. Kuzey Tasi (Nordic Monochrome Luxury)
private val NordicLightColors = lightColorScheme(
    primary = Color(0xFF222526),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE2E4E4),
    onPrimaryContainer = Color(0xFF121415),
    secondary = Color(0xFF5A6B5C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDDE7DE),
    onSecondaryContainer = Color(0xFF182419),
    tertiary = Color(0xFF6B655E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEAE6E1),
    onTertiaryContainer = Color(0xFF26231F),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF161819),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF161819),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F3F3),
    surfaceContainer = Color(0xFFEAEBEB),
    surfaceContainerHigh = Color(0xFFE0E2E2),
    surfaceVariant = Color(0xFFEAEBEB),
    onSurfaceVariant = Color(0xFF575B5E),
    outline = Color(0xFFC2C6C7),
    outlineVariant = Color(0xFFDFE2E2)
)

private val NordicDarkColors = darkColorScheme(
    primary = Color(0xFFE4E6E7),
    onPrimary = Color(0xFF161819),
    primaryContainer = Color(0xFF35393B),
    onPrimaryContainer = Color(0xFFF0F2F2),
    secondary = Color(0xFFA8C2AB),
    onSecondary = Color(0xFF142617),
    secondaryContainer = Color(0xFF2F4232),
    onSecondaryContainer = Color(0xFFD9EBD9),
    tertiary = Color(0xFFC8C1B8),
    onTertiary = Color(0xFF2B2722),
    tertiaryContainer = Color(0xFF45403A),
    onTertiaryContainer = Color(0xFFEDE8E2),
    background = Color(0xFF101112),
    onBackground = Color(0xFFECEEEF),
    surface = Color(0xFF101112),
    onSurface = Color(0xFFECEEEF),
    surfaceContainerLowest = Color(0xFF151718),
    surfaceContainerLow = Color(0xFF191B1C),
    surfaceContainer = Color(0xFF212426),
    surfaceContainerHigh = Color(0xFF2B2E30),
    surfaceVariant = Color(0xFF212426),
    onSurfaceVariant = Color(0xFFADB2B5),
    outline = Color(0xFF4A4E50),
    outlineVariant = Color(0xFF2E3234)
)

// 4. Kum & Kehribar (Warm Sand & Burnished Amber)
private val AmberLightColors = lightColorScheme(
    primary = Color(0xFF8C5319),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF9DEC0),
    onPrimaryContainer = Color(0xFF311902),
    secondary = Color(0xFF53633D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDEE8CF),
    onSecondaryContainer = Color(0xFF17220B),
    tertiary = Color(0xFF7B4A4A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF4DADA),
    onTertiaryContainer = Color(0xFF331414),
    background = Color(0xFFFDF9F2),
    onBackground = Color(0xFF211B14),
    surface = Color(0xFFFDF9F2),
    onSurface = Color(0xFF211B14),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6EFE3),
    surfaceContainer = Color(0xFFEEE5D5),
    surfaceContainerHigh = Color(0xFFE6DBC7),
    surfaceVariant = Color(0xFFEEE5D5),
    onSurfaceVariant = Color(0xFF5D5345),
    outline = Color(0xFFCBBFA9),
    outlineVariant = Color(0xFFE4DAC8)
)

private val AmberDarkColors = darkColorScheme(
    primary = Color(0xFFEAB579),
    onPrimary = Color(0xFF402203),
    primaryContainer = Color(0xFF61380D),
    onPrimaryContainer = Color(0xFFFFE2C2),
    secondary = Color(0xFFB7CC9A),
    onSecondary = Color(0xFF202D11),
    secondaryContainer = Color(0xFF384725),
    onSecondaryContainer = Color(0xFFDCEBCA),
    tertiary = Color(0xFFE5AFAF),
    onTertiary = Color(0xFF3F1A1A),
    tertiaryContainer = Color(0xFF5B3030),
    onTertiaryContainer = Color(0xFFF9DEDE),
    background = Color(0xFF16130F),
    onBackground = Color(0xFFF1EAE0),
    surface = Color(0xFF16130F),
    onSurface = Color(0xFFF1EAE0),
    surfaceContainerLowest = Color(0xFF1B1712),
    surfaceContainerLow = Color(0xFF201C16),
    surfaceContainer = Color(0xFF28231C),
    surfaceContainerHigh = Color(0xFF332D24),
    surfaceVariant = Color(0xFF28231C),
    onSurfaceVariant = Color(0xFFC2B7A7),
    outline = Color(0xFF564D40),
    outlineVariant = Color(0xFF383127)
)

// 5. Lavanta & Sis (Calm Botanical Lavender Slate)
private val LavenderLightColors = lightColorScheme(
    primary = Color(0xFF58467A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6DDF8),
    onPrimaryContainer = Color(0xFF1E1138),
    secondary = Color(0xFF3D6B62),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCFEBE4),
    onSecondaryContainer = Color(0xFF0C2B25),
    tertiary = Color(0xFF8C5366),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF8DCE5),
    onTertiaryContainer = Color(0xFF381320),
    background = Color(0xFFFAF8FC),
    onBackground = Color(0xFF1B1821),
    surface = Color(0xFFFAF8FC),
    onSurface = Color(0xFF1B1821),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2EEF7),
    surfaceContainer = Color(0xFFEAE4F1),
    surfaceContainerHigh = Color(0xFFE1D9EA),
    surfaceVariant = Color(0xFFEAE4F1),
    onSurfaceVariant = Color(0xFF544E5E),
    outline = Color(0xFFC2BAD0),
    outlineVariant = Color(0xFFE0D9EA)
)

private val LavenderDarkColors = darkColorScheme(
    primary = Color(0xFFCBB8F2),
    onPrimary = Color(0xFF2B1B4A),
    primaryContainer = Color(0xFF423163),
    onPrimaryContainer = Color(0xFFEDE5FF),
    secondary = Color(0xFF97D4C7),
    onSecondary = Color(0xFF093129),
    secondaryContainer = Color(0xFF214E45),
    onSecondaryContainer = Color(0xFFCDEEE6),
    tertiary = Color(0xFFE9B3C4),
    onTertiary = Color(0xFF451929),
    tertiaryContainer = Color(0xFF633243),
    onTertiaryContainer = Color(0xFFFFDCE7),
    background = Color(0xFF131118),
    onBackground = Color(0xFFEDEAF3),
    surface = Color(0xFF131118),
    onSurface = Color(0xFFEDEAF3),
    surfaceContainerLowest = Color(0xFF18151E),
    surfaceContainerLow = Color(0xFF1D1A24),
    surfaceContainer = Color(0xFF25212E),
    surfaceContainerHigh = Color(0xFF2F2A3A),
    surfaceVariant = Color(0xFF25212E),
    onSurfaceVariant = Color(0xFFB7B0C4),
    outline = Color(0xFF4D4759),
    outlineVariant = Color(0xFF322D3D)
)

fun palettePreviewSwatches(palette: AppColorPalette): Triple<Color, Color, Color> = when (palette) {
    AppColorPalette.SAGE_EDITORIAL -> Triple(Color(0xFF2B5B4E), Color(0xFF9E5A3C), Color(0xFFF3EFE6))
    AppColorPalette.MIDNIGHT_INDIGO -> Triple(Color(0xFF283D70), Color(0xFFA66E2E), Color(0xFFEEF1F8))
    AppColorPalette.NORDIC_MONO -> Triple(Color(0xFF222526), Color(0xFF5A6B5C), Color(0xFFF2F3F3))
    AppColorPalette.WARM_AMBER -> Triple(Color(0xFF8C5319), Color(0xFF53633D), Color(0xFFF6EFE3))
    AppColorPalette.CALM_LAVENDER -> Triple(Color(0xFF58467A), Color(0xFF3D6B62), Color(0xFFF2EEF7))
}

private fun resolvePaletteScheme(palette: AppColorPalette, darkTheme: Boolean): ColorScheme = when (palette) {
    AppColorPalette.SAGE_EDITORIAL -> if (darkTheme) SageDarkColors else SageLightColors
    AppColorPalette.MIDNIGHT_INDIGO -> if (darkTheme) IndigoDarkColors else IndigoLightColors
    AppColorPalette.NORDIC_MONO -> if (darkTheme) NordicDarkColors else NordicLightColors
    AppColorPalette.WARM_AMBER -> if (darkTheme) AmberDarkColors else AmberLightColors
    AppColorPalette.CALM_LAVENDER -> if (darkTheme) LavenderDarkColors else LavenderLightColors
}

val KimlikIzShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun KimlikIzTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    colorPalette: AppColorPalette = AppColorPalette.SAGE_EDITORIAL,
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
