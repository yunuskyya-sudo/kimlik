package com.example.ui.components

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlin.math.max
import kotlin.math.min

/**
 * Tema renklerinden dinamik ton uretimi, WCAG 4.5:1 kontrast denetimi ve
 * "Animasyonlari azalt" + Guc Tasarrufu + Lifecycle.RESUMED hareket politikasi.
 * Sabit hex rengi kullanmaz; her zaman MaterialTheme.colorScheme uzerinden turetilir.
 */
object MotionAndColorUtils {

    /**
     * Testlerde veya sistem kontrolunde animasyonlarin acik olup olmadigini belirler.
     * - ANIMATOR_DURATION_SCALE == 0 -> false
     * - PowerManager.isPowerSaveMode == true -> false
     */
    fun isSystemAnimationAllowed(context: Context): Boolean {
        val scale = runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
        if (scale <= 0f) return false

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (powerManager?.isPowerSaveMode == true) return false

        return true
    }

    /**
     * Iki renk arasindaki WCAG 2.1 goreli parlaklik kontrast oranini (1.0 .. 21.0) hesaplar.
     * Alfa iceren on plan rengi once arka planla bilesiklenir.
     */
    fun contrastRatio(foreground: Color, background: Color): Float {
        val opaqueBg = if (background.alpha < 1f) {
            background.copy(alpha = 1f)
        } else {
            background
        }
        val effectiveFg = if (foreground.alpha < 1f) {
            compositeOver(foreground, opaqueBg)
        } else {
            foreground
        }
        val l1 = effectiveFg.luminance()
        val l2 = opaqueBg.luminance()
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    fun compositeOver(foreground: Color, background: Color): Color {
        val a = foreground.alpha.coerceIn(0f, 1f)
        return Color(
            red = foreground.red * a + background.red * (1f - a),
            green = foreground.green * a + background.green * (1f - a),
            blue = foreground.blue * a + background.blue * (1f - a),
            alpha = 1f
        )
    }

    /**
     * Iki rengi dogrusal harmanlar (alpha korunur veya 1.0'a sabitlenir).
     */
    fun blend(base: Color, tint: Color, amount: Float): Color {
        val t = amount.coerceIn(0f, 1f)
        return lerp(base, tint, t)
    }

    /**
     * Tema renginden metalik parlama (sheen) duraklari uretir (sabit hex yok).
     */
    fun metallicSheenStops(
        primary: Color,
        tertiary: Color,
        surface: Color,
        isDark: Boolean
    ): List<Color> {
        val highlight = shiftLightness(primary, if (isDark) 0.24f else 0.20f)
        val mid = lerp(primary, tertiary, 0.45f)
        return listOf(
            primary.copy(alpha = 0.72f),
            highlight.copy(alpha = 0.96f),
            mid.copy(alpha = 0.88f),
            tertiary.copy(alpha = 0.76f)
        )
    }

    /**
     * Sv.5 Kimlik karti icin yalnizca primary ve surface uzerinden 135° acik->koyu metalik yuzey duraklari uretir.
     * Sabit hex kullanmaz; kontrast her zaman ensureReadableForeground ile >= 4.5:1 korunur.
     */
    fun metallicSurfaceStops(
        primary: Color,
        tertiary: Color,
        surface: Color,
        isDark: Boolean
    ): Pair<Color, Color> {
        val lightTone = shiftLightness(primary, if (isDark) 0.14f else 0.18f)
        val deepTone = shiftLightness(lerp(primary, tertiary, 0.35f), if (isDark) -0.14f else -0.10f)
        val start = lerp(surface, lightTone, if (isDark) 0.24f else 0.16f)
        val end = lerp(surface, deepTone, if (isDark) 0.32f else 0.22f)
        return start to end
    }

    /**
     * Verilen tema renginin HSL parlakligini kaydirarak turetilmis acik/koyu ton dondurur.
     */
    fun shiftLightness(color: Color, delta: Float): Color {
        val hsl = FloatArray(3)
        val argb = android.graphics.Color.argb(
            (color.alpha * 255f).toInt().coerceIn(0, 255),
            (color.red * 255f).toInt().coerceIn(0, 255),
            (color.green * 255f).toInt().coerceIn(0, 255),
            (color.blue * 255f).toInt().coerceIn(0, 255)
        )
        androidx.core.graphics.ColorUtils.colorToHSL(argb, hsl)
        hsl[2] = (hsl[2] + delta).coerceIn(0.05f, 0.95f)
        val shifted = androidx.core.graphics.ColorUtils.HSLToColor(hsl)
        return Color(shifted).copy(alpha = color.alpha)
    }

    /**
     * Arka plan uzerinde hedef WCAG kontrast oranini (varsayilan >= 4.5:1) saglayan
     * en uygun tema rengini secer; gerekirse tema onSurface / inverseOnSurface yonune dogru ayarlar.
     */
    fun ensureReadableForeground(
        preferred: Color,
        background: Color,
        colorScheme: androidx.compose.material3.ColorScheme,
        minRatio: Float = 4.5f
    ): Color {
        val opaqueBg = background.copy(alpha = 1f)
        val candidates = listOf(
            preferred,
            colorScheme.onSurface,
            colorScheme.onPrimaryContainer,
            colorScheme.onSecondaryContainer,
            colorScheme.onPrimary,
            colorScheme.inverseOnSurface
        )
        for (c in candidates) {
            if (contrastRatio(c, opaqueBg) >= minRatio) {
                return c
            }
        }
        // En yuksek kontrasti veren uc tonu matematiksel olarak sec (L_crossover ~= 0.179, min max kontrast >= 4.58)
        val preferLightPole = contrastRatio(Color.White, opaqueBg) >= contrastRatio(Color.Black, opaqueBg)
        val purePole = if (preferLightPole) Color.White else Color.Black
        val current = preferred.copy(alpha = 1f)
        for (step in 1..12) {
            val mixed = lerp(current, purePole, step / 12f)
            if (contrastRatio(mixed, opaqueBg) >= minRatio) return mixed
        }
        return purePole
    }

    /**
     * Secili ColorScheme'in koyu tema olup olmadigini surface parlakligindan saptar.
     */
    fun isDarkScheme(colorScheme: androidx.compose.material3.ColorScheme): Boolean {
        return colorScheme.surface.luminance() < 0.35f
    }
}

/**
 * Surekli animasyonlarin calisip calismayacagini belirler:
 * - Yalnizca Lifecycle RESUMED iken true
 * - "Animasyonlari azalt" (ANIMATOR_DURATION_SCALE == 0) veya Guc Tasarrufu aciksa false
 */
@Composable
fun rememberAnimationsAllowed(overrideAllowed: Boolean? = null): Boolean {
    if (overrideAllowed != null) return overrideAllowed
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember(lifecycleOwner) {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    var systemAllowed by remember(context) {
        mutableStateOf(MotionAndColorUtils.isSystemAnimationAllowed(context))
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, _ ->
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
            if (isResumed) {
                systemAllowed = MotionAndColorUtils.isSystemAnimationAllowed(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    return isResumed && systemAllowed
}
