package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "kimlik_iz_preferences"
)

enum class ThemePreference(val displayLabel: String) {
    SYSTEM("Sistem"),
    LIGHT("Açık"),
    DARK("Koyu")
}

enum class AppColorPalette(
    val displayName: String,
    val subtitle: String
) {
    SAGE_EDITORIAL("Adaçayı & Toprak", "Sıcak kağıt, orman yeşili ve kil"),
    MIDNIGHT_INDIGO("Gece İndigosu", "Odaklı lacivert, arduvaz ve sıcak altın"),
    NORDIC_MONO("Kuzey Taşı", "Yalın galeri beyazı, kömür ve taş"),
    WARM_AMBER("Kum & Kehribar", "Günışığı keten, kehribar ve zeytin"),
    CALM_LAVENDER("Lavanta & Sis", "Dingin botanik mor ve serin arduvaz")
}

enum class HabitLayoutStyle(
    val displayName: String,
    val description: String
) {
    EDITORIAL_CARD("Detaylı Kart", "28 günlük zincir, kalkan ve tam bağlam"),
    COMPACT_LIST("Kompakt Liste", "Tek satırda sade odak ve hızlı işaretleme"),
    BENTO_GRID("Vitrin Izgara", "2 sütunlu modern kartlar ve seri göstergesi")
}

enum class CardDesignStyle(
    val displayName: String
) {
    SOFT_ELEVATED("Yumuşak"),
    CRISP_OUTLINED("Çerçeveli"),
    TONAL_LAYERED("Tonal")
}

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val colorPalette: AppColorPalette = AppColorPalette.SAGE_EDITORIAL,
    val habitLayoutStyle: HabitLayoutStyle = HabitLayoutStyle.EDITORIAL_CARD,
    val cardDesignStyle: CardDesignStyle = CardDesignStyle.SOFT_ELEVATED,
    val dynamicColorEnabled: Boolean = false,
    val screenPrivacyEnabled: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val autoBackupEnabled: Boolean = true,
    val lastBackupAtMillis: Long = 0L,
    val initialSampleHandled: Boolean = false
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val HABIT_LAYOUT_STYLE = stringPreferencesKey("habit_layout_style")
        val CARD_DESIGN_STYLE = stringPreferencesKey("card_design_style")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val SCREEN_PRIVACY = booleanPreferencesKey("screen_privacy")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val LAST_BACKUP_AT = androidx.datastore.preferences.core.longPreferencesKey("last_backup_at")
        val INITIAL_SAMPLE_HANDLED = booleanPreferencesKey("initial_sample_handled")
    }

    val preferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themePreference = runCatching {
                ThemePreference.valueOf(prefs[Keys.THEME_PREFERENCE] ?: ThemePreference.SYSTEM.name)
            }.getOrDefault(ThemePreference.SYSTEM),
            colorPalette = runCatching {
                AppColorPalette.valueOf(prefs[Keys.COLOR_PALETTE] ?: AppColorPalette.SAGE_EDITORIAL.name)
            }.getOrDefault(AppColorPalette.SAGE_EDITORIAL),
            habitLayoutStyle = runCatching {
                HabitLayoutStyle.valueOf(prefs[Keys.HABIT_LAYOUT_STYLE] ?: HabitLayoutStyle.EDITORIAL_CARD.name)
            }.getOrDefault(HabitLayoutStyle.EDITORIAL_CARD),
            cardDesignStyle = runCatching {
                CardDesignStyle.valueOf(prefs[Keys.CARD_DESIGN_STYLE] ?: CardDesignStyle.SOFT_ELEVATED.name)
            }.getOrDefault(CardDesignStyle.SOFT_ELEVATED),
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false,
            screenPrivacyEnabled = prefs[Keys.SCREEN_PRIVACY] ?: false,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
            lastBackupAtMillis = prefs[Keys.LAST_BACKUP_AT] ?: 0L,
            initialSampleHandled = prefs[Keys.INITIAL_SAMPLE_HANDLED] ?: false
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setThemePreference(theme: ThemePreference) {
        context.userPreferencesDataStore.edit { it[Keys.THEME_PREFERENCE] = theme.name }
    }

    suspend fun setColorPalette(palette: AppColorPalette) {
        context.userPreferencesDataStore.edit {
            it[Keys.COLOR_PALETTE] = palette.name
            // Ozel palet secilince Dynamic Color kapatilir ki secilen tema aninda gorunsun
            it[Keys.DYNAMIC_COLOR] = false
        }
    }

    suspend fun setHabitLayoutStyle(layout: HabitLayoutStyle) {
        context.userPreferencesDataStore.edit { it[Keys.HABIT_LAYOUT_STYLE] = layout.name }
    }

    suspend fun setCardDesignStyle(style: CardDesignStyle) {
        context.userPreferencesDataStore.edit { it[Keys.CARD_DESIGN_STYLE] = style.name }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setScreenPrivacyEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.SCREEN_PRIVACY] = enabled }
    }

    suspend fun setHapticFeedbackEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.HAPTIC_FEEDBACK] = enabled }
    }

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.AUTO_BACKUP_ENABLED] = enabled }
    }

    suspend fun setLastBackupAtMillis(timestampMillis: Long) {
        context.userPreferencesDataStore.edit { it[Keys.LAST_BACKUP_AT] = timestampMillis }
    }

    suspend fun setInitialSampleHandled(handled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.INITIAL_SAMPLE_HANDLED] = handled }
    }

    suspend fun restoreVisualAndPrivacyPreferences(
        themePreference: ThemePreference,
        colorPalette: AppColorPalette,
        habitLayoutStyle: HabitLayoutStyle,
        cardDesignStyle: CardDesignStyle,
        dynamicColorEnabled: Boolean,
        screenPrivacyEnabled: Boolean,
        hapticFeedbackEnabled: Boolean
    ) {
        context.userPreferencesDataStore.edit {
            it[Keys.THEME_PREFERENCE] = themePreference.name
            it[Keys.COLOR_PALETTE] = colorPalette.name
            it[Keys.HABIT_LAYOUT_STYLE] = habitLayoutStyle.name
            it[Keys.CARD_DESIGN_STYLE] = cardDesignStyle.name
            it[Keys.DYNAMIC_COLOR] = dynamicColorEnabled
            it[Keys.SCREEN_PRIVACY] = screenPrivacyEnabled
            it[Keys.HAPTIC_FEEDBACK] = hapticFeedbackEnabled
            it[Keys.ONBOARDING_COMPLETED] = true
            it[Keys.INITIAL_SAMPLE_HANDLED] = true
        }
    }
}
