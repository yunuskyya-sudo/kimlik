package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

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
    GLOBAL_SLATE("Safir & Arduvaz", "Global standart nötr arduvaz ve kobalt mavi"),
    CRIMSON_SLATE("Kızıl & Arduvaz", "Global standart derin yakut kırmızı ve nötr kömür"),
    MIDNIGHT_INDIGO("Gece İndigosu", "Odaklı derin indigo ve göz yormayan slate"),
    NORDIC_MONO("Kuzey Monokrom", "Yalın galeri beyazı, kömür ve nötr gri"),
    OCEAN_STEEL("Okyanus Çeliği", "Serin çelik mavi ve ferah buz grisi"),
    WARM_STONE("Sıcak Taş & Kehribar", "Yumuşak doğal taş ve dengeli kehribar"),
    EMERALD_FOREST("Zümrüt Orman", "Canlı zümrüt yeşili, adaçayı ve doğal ferahlık"),
    ROYAL_AMETHYST("Kraliyet Ametist", "Zengin ametist moru ve yumuşak lavanta ışığı"),
    SUNSET_TERRACOTTA("Gün Batımı Bakır", "Sıcak terakota turuncusu ve kum beji atmosfer"),
    AEGEAN_TURQUOISE("Ege Turkuazı", "Berrak deniz turkuazı ve ferah mint dengesi"),
    BERRY_PLUM("Böğürtlen & Gül", "Enerjik mürdüm, gül pembesi ve derin erik"),
    OBSIDIAN_GOLD("Obsidyen & Altın", "Gece antrasiti ve asil altın parıltısı");

    companion object {
        fun fromStoredName(raw: String?): AppColorPalette {
            if (raw == null) return GLOBAL_SLATE
            return when (raw) {
                "SAGE_EDITORIAL" -> GLOBAL_SLATE
                "WARM_AMBER" -> WARM_STONE
                "CALM_LAVENDER" -> MIDNIGHT_INDIGO
                else -> runCatching { valueOf(raw) }.getOrDefault(GLOBAL_SLATE)
            }
        }
    }
}

enum class HabitLayoutStyle(
    val displayName: String,
    val description: String
) {
    DIRECT_INPUT("Ad & Girdi", "Alışkanlık adı ve doğrudan anında girdi alanı"),
    QUICK_ENTRY("Hızlı Giriş", "Özet satır ve tek dokunuşla kontrol ekranı"),
    EDITORIAL_CARD("Detaylı Kart", "28 günlük zincir, kalkan ve tam bağlam"),
    COMPACT_LIST("Kompakt Liste", "Tek satırda 7 günlük iz ve hızlı işaretleme"),
    BENTO_GRID("Vitrin Izgara", "2 sütunlu modern kartlar ve seri göstergesi")
}

enum class CardDesignStyle(
    val displayName: String
) {
    SOFT_ELEVATED("Yumuşak"),
    CRISP_OUTLINED("Çerçeveli"),
    TONAL_LAYERED("Tonal")
}

enum class HabitVisualStyle(
    val displayName: String,
    val subtitle: String
) {
    TREE("Ağaç", "Tohumdan kimlik ağacına kök sal"),
    CRYSTAL("Kristal", "Ham taştan kusursuz elmasa yontul"),
    STAR("Yıldız", "Tek kıvılcımdan parlayan galaksiye"),
    SUMMIT("Zirve", "Ana kamptan güneşli zirveye tırman"),
    ARCHITECTURE("Yapı", "Temelden yükselen anıtsal yapıya");

    companion object {
        fun fromStoredName(raw: String?): HabitVisualStyle {
            if (raw.isNullOrBlank()) return TREE
            return runCatching { valueOf(raw) }.getOrDefault(TREE)
        }
    }
}

/** Bugun listesindeki kart animasyonlarinin yogunlugu. */
enum class LevelEffectsMode(
    val displayName: String,
    val subtitle: String
) {
    OFF("Sakin", "Hareket yok. Yalnızca renk ve simge."),
    SUBTLE("Dengeli", "İşaretlerken kısa bir onay animasyonu."),
    VIVID("Canlı", "Üst seviyelerde ışıltı, işaretlerken kıvılcımlar.");

    companion object {
        fun fromStoredName(raw: String?): LevelEffectsMode {
            if (raw.isNullOrBlank()) return SUBTLE
            return runCatching { valueOf(raw) }.getOrDefault(SUBTLE)
        }
    }
}

/** Bugun ekranindaki alisanlik kartinin gorunumu. */
enum class TodayCardStyle(
    val displayName: String,
    val subtitle: String
) {
    COMPACT("Sade", "Tek satır; en hızlı işaretleme, en az yer."),
    DETAILED("Detaylı", "2 dakikalık adım, seri, 28 gün ve sonraki seviye."),
    LEVEL("Seviye odaklı", "Solda seviye sütunu, bir sonraki seviyeye ilerleme çubuğu."),
    CHAIN("Zinciri kırma", "Son 14 günün zinciri ve seri; zinciri kırmamaya odaklan.");

    companion object {
        fun fromStoredName(raw: String?): TodayCardStyle {
            if (raw.isNullOrBlank()) return COMPACT
            return runCatching { valueOf(raw) }.getOrDefault(COMPACT)
        }
    }
}

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val colorPalette: AppColorPalette = AppColorPalette.GLOBAL_SLATE,
    val habitLayoutStyle: HabitLayoutStyle = HabitLayoutStyle.DIRECT_INPUT,
    val cardDesignStyle: CardDesignStyle = CardDesignStyle.SOFT_ELEVATED,
    val habitVisualStyle: HabitVisualStyle = HabitVisualStyle.TREE,
    val levelEffects: LevelEffectsMode = LevelEffectsMode.SUBTLE,
    val todayCardStyle: TodayCardStyle = TodayCardStyle.COMPACT,
    val rankCardExpanded: Boolean = false,
    val dynamicColorEnabled: Boolean = false,
    val screenPrivacyEnabled: Boolean = false,
    val hapticFeedbackEnabled: Boolean = true,
    val autoBackupEnabled: Boolean = true,
    val lastBackupAtMillis: Long = 0L,
    val initialSampleHandled: Boolean = false,
    val handbookNotesSeeded: Boolean = false,
    val sampleGoalsSeeded: Boolean = false,
    val sampleHabitsAutoSeededV2: Boolean = false,
    val protocolContentSeededV1: Boolean = false,
    val cigarettePackPriceTl: Double = 85.0,
    val cigarettesPerPack: Int = 20,
    val smokingBaselinePerDay: Int = 20,
    val monkModeStartEpochDay: Long = 0L,
    val dailyBlocksEpochDay: Long = 0L,
    val dailyBlocksMask: Int = 0,
    val nextRankRewardText: String = "",
    val restDayEpochDays: Set<Long> = emptySet(),
    val transition1730Enabled: Boolean = false,
    val transition2230Enabled: Boolean = false,
    val loginEnabled: Boolean = false,
    val loginUsername: String = "",
    val loginPasswordHash: String = "",
    val lockPinHash: String = "",
    val isLegacyPasswordLock: Boolean = false,
    val legacyLockPromptDismissed: Boolean = false,
    val isLoggedIn: Boolean = true,
    val biometricUnlockEnabled: Boolean = false,
    val advancedFeaturesEnabled: Boolean = false,
    val notifiedRootHabitIds: Set<Long> = emptySet(),
    val overSevenSuggestionDismissed: Boolean = false,
    val personalManifesto: String = "",
    val habitSortOrderIds: List<Long> = emptyList(),
    val persistentRepeatNotificationsEnabled: Boolean = true,
    val notificationRepeatIntervalMinutes: Int = 5,
    val celebratedStageLevels: Set<Int> = emptySet(),
    val lastKnownStageLevel: Int = 0,
    val earnedMilestoneIds: Set<String> = emptySet(),
    val lastFullDayBadgeEpochDay: Long = 0L,
    val celebrationsEnabled: Boolean = true,
    val weeklySummaryEnabled: Boolean = true,
    val smartEveningReminderEnabled: Boolean = true,
    val smartEveningReminderMinute: Int = 21 * 60,
    val dailyNotifCountEpochDay: Long = 0L,
    val dailyNotifSentCount: Int = 0,
    val defaultSnoozeMinutes: Int = 30,
    val displayName: String = "",
    val profilePhotoPath: String? = null,
    val celebratedHabitMasteryKeys: Set<String> = emptySet()
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val HABIT_LAYOUT_STYLE = stringPreferencesKey("habit_layout_style")
        val CARD_DESIGN_STYLE = stringPreferencesKey("card_design_style")
        val HABIT_VISUAL_STYLE = stringPreferencesKey("habit_visual_style")
        val LEVEL_EFFECTS = stringPreferencesKey("level_effects")
        val TODAY_CARD_STYLE = stringPreferencesKey("today_card_style")
        val RANK_CARD_EXPANDED = booleanPreferencesKey("rank_card_expanded")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val SCREEN_PRIVACY = booleanPreferencesKey("screen_privacy")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val AUTO_BACKUP_ENABLED = booleanPreferencesKey("auto_backup_enabled")
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val INITIAL_SAMPLE_HANDLED = booleanPreferencesKey("initial_sample_handled")
        val HANDBOOK_NOTES_SEEDED = booleanPreferencesKey("handbook_notes_seeded")
        val SAMPLE_GOALS_SEEDED = booleanPreferencesKey("sample_goals_seeded")
        val SAMPLE_HABITS_AUTO_SEEDED_V2 = booleanPreferencesKey("sample_habits_auto_seeded_v2")
        val PROTOCOL_CONTENT_SEEDED_V1 = booleanPreferencesKey("protocol_content_seeded_v1")
        val CIGARETTE_PACK_PRICE_TL = doublePreferencesKey("cigarette_pack_price_tl")
        val CIGARETTES_PER_PACK = intPreferencesKey("cigarettes_per_pack")
        val SMOKING_BASELINE_PER_DAY = intPreferencesKey("smoking_baseline_per_day")
        val MONK_MODE_START_EPOCH_DAY = longPreferencesKey("monk_mode_start_epoch_day")
        val DAILY_BLOCKS_EPOCH_DAY = longPreferencesKey("daily_blocks_epoch_day")
        val DAILY_BLOCKS_MASK = intPreferencesKey("daily_blocks_mask")
        val NEXT_RANK_REWARD_TEXT = stringPreferencesKey("next_rank_reward_text")
        val REST_DAY_EPOCH_DAYS = stringPreferencesKey("rest_day_epoch_days")
        val TRANSITION_1730_ENABLED = booleanPreferencesKey("transition_1730_enabled")
        val TRANSITION_2230_ENABLED = booleanPreferencesKey("transition_2230_enabled")
        val LOGIN_ENABLED = booleanPreferencesKey("login_enabled")
        val LOGIN_USERNAME = stringPreferencesKey("login_username")
        val LOGIN_PASSWORD_HASH = stringPreferencesKey("login_password_hash")
        val LOCK_PIN_HASH = stringPreferencesKey("lock_pin_hash")
        val LEGACY_LOCK_PROMPT_DISMISSED = booleanPreferencesKey("legacy_lock_prompt_dismissed")
        val LOGIN_ACCOUNT_CLEARED = booleanPreferencesKey("login_account_cleared")
        val IS_LOGGED_IN = booleanPreferencesKey("is_logged_in")
        val BIOMETRIC_UNLOCK_ENABLED = booleanPreferencesKey("biometric_unlock_enabled")
        val ADVANCED_FEATURES_ENABLED = booleanPreferencesKey("advanced_features_enabled")
        val NOTIFIED_ROOT_HABIT_IDS = stringPreferencesKey("notified_root_habit_ids")
        val OVER_SEVEN_SUGGESTION_DISMISSED = booleanPreferencesKey("over_seven_suggestion_dismissed")
        val PERSONAL_MANIFESTO = stringPreferencesKey("personal_manifesto")
        val HABIT_SORT_ORDER_IDS = stringPreferencesKey("habit_sort_order_ids")
        val PERSISTENT_REPEAT_NOTIFICATIONS = booleanPreferencesKey("persistent_repeat_notifications")
        val NOTIFICATION_REPEAT_INTERVAL_MIN = intPreferencesKey("notification_repeat_interval_min")
        val CELEBRATED_STAGE_LEVELS = stringPreferencesKey("celebrated_stage_levels")
        val LAST_KNOWN_STAGE_LEVEL = intPreferencesKey("last_known_stage_level")
        val EARNED_MILESTONE_IDS = stringPreferencesKey("earned_milestone_ids")
        val LAST_FULL_DAY_BADGE_EPOCH_DAY = longPreferencesKey("last_full_day_badge_epoch_day")
        val CELEBRATIONS_ENABLED = booleanPreferencesKey("celebrations_enabled")
        val WEEKLY_SUMMARY_ENABLED = booleanPreferencesKey("weekly_summary_enabled")
        val SMART_EVENING_REMINDER_ENABLED = booleanPreferencesKey("smart_evening_reminder_enabled")
        val SMART_EVENING_REMINDER_MINUTE = intPreferencesKey("smart_evening_reminder_minute")
        val DAILY_NOTIF_COUNT_EPOCH_DAY = longPreferencesKey("daily_notif_count_epoch_day")
        val DAILY_NOTIF_SENT_COUNT = intPreferencesKey("daily_notif_sent_count")
        val DEFAULT_SNOOZE_MINUTES = intPreferencesKey("default_snooze_minutes")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val PROFILE_PHOTO_PATH = stringPreferencesKey("profile_photo_path")
        val CELEBRATED_HABIT_MASTERY_KEYS = stringPreferencesKey("celebrated_habit_mastery_keys")
    }

    val preferencesFlow: Flow<UserPreferences> = context.userPreferencesDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
        UserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            themePreference = runCatching {
                ThemePreference.valueOf(prefs[Keys.THEME_PREFERENCE] ?: ThemePreference.SYSTEM.name)
            }.getOrDefault(ThemePreference.SYSTEM),
            colorPalette = AppColorPalette.fromStoredName(prefs[Keys.COLOR_PALETTE]),
            habitLayoutStyle = runCatching {
                HabitLayoutStyle.valueOf(prefs[Keys.HABIT_LAYOUT_STYLE] ?: HabitLayoutStyle.DIRECT_INPUT.name)
            }.getOrDefault(HabitLayoutStyle.DIRECT_INPUT),
            cardDesignStyle = runCatching {
                CardDesignStyle.valueOf(prefs[Keys.CARD_DESIGN_STYLE] ?: CardDesignStyle.SOFT_ELEVATED.name)
            }.getOrDefault(CardDesignStyle.SOFT_ELEVATED),
            habitVisualStyle = HabitVisualStyle.fromStoredName(prefs[Keys.HABIT_VISUAL_STYLE]),
            levelEffects = LevelEffectsMode.fromStoredName(prefs[Keys.LEVEL_EFFECTS]),
            todayCardStyle = TodayCardStyle.fromStoredName(prefs[Keys.TODAY_CARD_STYLE]),
            rankCardExpanded = prefs[Keys.RANK_CARD_EXPANDED] ?: false,
            dynamicColorEnabled = prefs[Keys.DYNAMIC_COLOR] ?: false,
            screenPrivacyEnabled = prefs[Keys.SCREEN_PRIVACY] ?: false,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            autoBackupEnabled = prefs[Keys.AUTO_BACKUP_ENABLED] ?: true,
            lastBackupAtMillis = prefs[Keys.LAST_BACKUP_AT] ?: 0L,
            initialSampleHandled = prefs[Keys.INITIAL_SAMPLE_HANDLED] ?: false,
            handbookNotesSeeded = prefs[Keys.HANDBOOK_NOTES_SEEDED] ?: false,
            sampleGoalsSeeded = prefs[Keys.SAMPLE_GOALS_SEEDED] ?: false,
            sampleHabitsAutoSeededV2 = prefs[Keys.SAMPLE_HABITS_AUTO_SEEDED_V2] ?: false,
            protocolContentSeededV1 = prefs[Keys.PROTOCOL_CONTENT_SEEDED_V1] ?: false,
            cigarettePackPriceTl = prefs[Keys.CIGARETTE_PACK_PRICE_TL] ?: 85.0,
            cigarettesPerPack = prefs[Keys.CIGARETTES_PER_PACK] ?: 20,
            smokingBaselinePerDay = prefs[Keys.SMOKING_BASELINE_PER_DAY] ?: 20,
            monkModeStartEpochDay = prefs[Keys.MONK_MODE_START_EPOCH_DAY] ?: 0L,
            dailyBlocksEpochDay = prefs[Keys.DAILY_BLOCKS_EPOCH_DAY] ?: 0L,
            dailyBlocksMask = prefs[Keys.DAILY_BLOCKS_MASK] ?: 0,
            nextRankRewardText = prefs[Keys.NEXT_RANK_REWARD_TEXT] ?: "",
            restDayEpochDays = (prefs[Keys.REST_DAY_EPOCH_DAYS] ?: "")
                .split(",")
                .mapNotNull { it.trim().toLongOrNull() }
                .toSet(),
            transition1730Enabled = prefs[Keys.TRANSITION_1730_ENABLED] ?: false,
            transition2230Enabled = prefs[Keys.TRANSITION_2230_ENABLED] ?: false,
            loginEnabled = run {
                val explicit = prefs[Keys.LOGIN_ENABLED]
                val hasPin = !prefs[Keys.LOCK_PIN_HASH].isNullOrBlank()
                val hasLegacyPass = !prefs[Keys.LOGIN_PASSWORD_HASH].isNullOrBlank()
                val bio = prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] ?: false
                when {
                    explicit != null -> explicit
                    hasPin || bio || (hasLegacyPass && prefs[Keys.LOGIN_ACCOUNT_CLEARED] != true) -> true
                    else -> false
                }
            },
            loginUsername = prefs[Keys.LOGIN_USERNAME] ?: "",
            loginPasswordHash = prefs[Keys.LOGIN_PASSWORD_HASH] ?: "",
            lockPinHash = prefs[Keys.LOCK_PIN_HASH] ?: "",
            isLegacyPasswordLock = run {
                val legacyPass = !prefs[Keys.LOGIN_PASSWORD_HASH].isNullOrBlank()
                val hasPin = !prefs[Keys.LOCK_PIN_HASH].isNullOrBlank()
                val bio = prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] ?: false
                val explicitEnabled = prefs[Keys.LOGIN_ENABLED] ?: (legacyPass && prefs[Keys.LOGIN_ACCOUNT_CLEARED] != true)
                explicitEnabled && legacyPass && !hasPin && !bio
            },
            legacyLockPromptDismissed = prefs[Keys.LEGACY_LOCK_PROMPT_DISMISSED] ?: false,
            isLoggedIn = run {
                val hasPin = !prefs[Keys.LOCK_PIN_HASH].isNullOrBlank()
                val hasLegacyPass = !prefs[Keys.LOGIN_PASSWORD_HASH].isNullOrBlank()
                val bio = prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] ?: false
                val lockEnabled = prefs[Keys.LOGIN_ENABLED]
                    ?: (hasPin || bio || (hasLegacyPass && prefs[Keys.LOGIN_ACCOUNT_CLEARED] != true))
                if (!lockEnabled) true else (prefs[Keys.IS_LOGGED_IN] ?: false)
            },
            biometricUnlockEnabled = prefs[Keys.BIOMETRIC_UNLOCK_ENABLED] ?: false,
            advancedFeaturesEnabled = prefs[Keys.ADVANCED_FEATURES_ENABLED] ?: false,
            notifiedRootHabitIds = (prefs[Keys.NOTIFIED_ROOT_HABIT_IDS] ?: "")
                .split(",")
                .mapNotNull { it.trim().toLongOrNull() }
                .toSet(),
            overSevenSuggestionDismissed = prefs[Keys.OVER_SEVEN_SUGGESTION_DISMISSED] ?: false,
            personalManifesto = prefs[Keys.PERSONAL_MANIFESTO] ?: "",
            habitSortOrderIds = (prefs[Keys.HABIT_SORT_ORDER_IDS] ?: "")
                .split(",")
                .mapNotNull { it.trim().toLongOrNull() },
            persistentRepeatNotificationsEnabled = prefs[Keys.PERSISTENT_REPEAT_NOTIFICATIONS] ?: true,
            notificationRepeatIntervalMinutes = (prefs[Keys.NOTIFICATION_REPEAT_INTERVAL_MIN] ?: 5).coerceIn(1, 30),
            celebratedStageLevels = (prefs[Keys.CELEBRATED_STAGE_LEVELS] ?: "")
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toSet(),
            lastKnownStageLevel = prefs[Keys.LAST_KNOWN_STAGE_LEVEL] ?: 0,
            earnedMilestoneIds = (prefs[Keys.EARNED_MILESTONE_IDS] ?: "")
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet(),
            lastFullDayBadgeEpochDay = prefs[Keys.LAST_FULL_DAY_BADGE_EPOCH_DAY] ?: 0L,
            celebrationsEnabled = prefs[Keys.CELEBRATIONS_ENABLED] ?: true,
            weeklySummaryEnabled = prefs[Keys.WEEKLY_SUMMARY_ENABLED] ?: true,
            smartEveningReminderEnabled = prefs[Keys.SMART_EVENING_REMINDER_ENABLED] ?: true,
            smartEveningReminderMinute = (prefs[Keys.SMART_EVENING_REMINDER_MINUTE] ?: (21 * 60)).coerceIn(7 * 60, 22 * 60 + 59),
            dailyNotifCountEpochDay = prefs[Keys.DAILY_NOTIF_COUNT_EPOCH_DAY] ?: 0L,
            dailyNotifSentCount = prefs[Keys.DAILY_NOTIF_SENT_COUNT] ?: 0,
            defaultSnoozeMinutes = (prefs[Keys.DEFAULT_SNOOZE_MINUTES] ?: 30).coerceIn(5, 180),
            displayName = prefs[Keys.DISPLAY_NAME] ?: "",
            profilePhotoPath = prefs[Keys.PROFILE_PHOTO_PATH]?.takeIf { it.isNotBlank() },
            celebratedHabitMasteryKeys = (prefs[Keys.CELEBRATED_HABIT_MASTERY_KEYS] ?: "")
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toSet()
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
            it[Keys.DYNAMIC_COLOR] = false
        }
    }

    suspend fun setHabitLayoutStyle(layout: HabitLayoutStyle) {
        context.userPreferencesDataStore.edit { it[Keys.HABIT_LAYOUT_STYLE] = layout.name }
    }

    suspend fun setCardDesignStyle(style: CardDesignStyle) {
        context.userPreferencesDataStore.edit { it[Keys.CARD_DESIGN_STYLE] = style.name }
    }

    suspend fun setTodayCardStyle(style: TodayCardStyle) {
        context.userPreferencesDataStore.edit { it[Keys.TODAY_CARD_STYLE] = style.name }
    }

    suspend fun setLevelEffects(mode: LevelEffectsMode) {
        context.userPreferencesDataStore.edit { it[Keys.LEVEL_EFFECTS] = mode.name }
    }

    suspend fun setHabitVisualStyle(style: HabitVisualStyle) {
        context.userPreferencesDataStore.edit { it[Keys.HABIT_VISUAL_STYLE] = style.name }
    }

    suspend fun setRankCardExpanded(expanded: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.RANK_CARD_EXPANDED] = expanded }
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

    suspend fun setHandbookNotesSeeded(seeded: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.HANDBOOK_NOTES_SEEDED] = seeded }
    }

    suspend fun setSampleGoalsSeeded(seeded: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.SAMPLE_GOALS_SEEDED] = seeded }
    }

    suspend fun setSampleHabitsAutoSeededV2(seeded: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.SAMPLE_HABITS_AUTO_SEEDED_V2] = seeded }
    }

    suspend fun setProtocolContentSeededV1(seeded: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.PROTOCOL_CONTENT_SEEDED_V1] = seeded }
    }

    suspend fun setSmokingSavingsConfig(
        packPriceTl: Double,
        cigarettesPerPack: Int,
        baselinePerDay: Int
    ) {
        context.userPreferencesDataStore.edit {
            it[Keys.CIGARETTE_PACK_PRICE_TL] = packPriceTl.coerceIn(10.0, 1000.0)
            it[Keys.CIGARETTES_PER_PACK] = cigarettesPerPack.coerceIn(5, 40)
            it[Keys.SMOKING_BASELINE_PER_DAY] = baselinePerDay.coerceIn(1, 60)
        }
    }

    suspend fun setMonkModeStartEpochDay(epochDay: Long) {
        context.userPreferencesDataStore.edit {
            it[Keys.MONK_MODE_START_EPOCH_DAY] = epochDay
        }
    }

    suspend fun toggleDailyBlock(todayEpochDay: Long, blockBitIndex: Int) {
        context.userPreferencesDataStore.edit { prefs ->
            val storedDay = prefs[Keys.DAILY_BLOCKS_EPOCH_DAY] ?: 0L
            val currentMask = if (storedDay == todayEpochDay) (prefs[Keys.DAILY_BLOCKS_MASK] ?: 0) else 0
            val bit = 1 shl blockBitIndex
            prefs[Keys.DAILY_BLOCKS_EPOCH_DAY] = todayEpochDay
            prefs[Keys.DAILY_BLOCKS_MASK] = currentMask xor bit
        }
    }

    suspend fun setNextRankRewardText(text: String) {
        context.userPreferencesDataStore.edit {
            it[Keys.NEXT_RANK_REWARD_TEXT] = text.trim()
        }
    }

    suspend fun toggleRestDay(todayEpochDay: Long, weekStartEpochDay: Long): Boolean {
        var markedToday = false
        context.userPreferencesDataStore.edit { prefs ->
            val cutoff = todayEpochDay - 35L
            val existing = (prefs[Keys.REST_DAY_EPOCH_DAYS] ?: "")
                .split(",")
                .mapNotNull { it.trim().toLongOrNull() }
                .filter { it >= cutoff }
                .toMutableSet()

            if (todayEpochDay in existing) {
                existing.remove(todayEpochDay)
                markedToday = false
            } else {
                // Haftada 1 hak: bu haftada baska bir gun isaretli degilse bugunu ekle
                val alreadyUsedThisWeek = existing.any { it in weekStartEpochDay..(weekStartEpochDay + 6L) }
                if (!alreadyUsedThisWeek) {
                    existing.add(todayEpochDay)
                    markedToday = true
                }
            }
            prefs[Keys.REST_DAY_EPOCH_DAYS] = existing.sorted().joinToString(",")
        }
        return markedToday
    }

    suspend fun setTransition1730Enabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.TRANSITION_1730_ENABLED] = enabled }
    }

    suspend fun setTransition2230Enabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.TRANSITION_2230_ENABLED] = enabled }
    }

    suspend fun setAdvancedFeaturesEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.ADVANCED_FEATURES_ENABLED] = enabled }
    }

    suspend fun setupPinLock(pin: String) {
        val cleanPin = pin.trim()
        require(cleanPin.length in 4..6 && cleanPin.all { it.isDigit() }) {
            "PIN 4 ile 6 haneli rakamlardan oluşmalıdır."
        }
        val hash = hashPassword("pin_lock", cleanPin)
        context.userPreferencesDataStore.edit {
            it[Keys.LOCK_PIN_HASH] = hash
            it[Keys.LOGIN_ENABLED] = true
            it[Keys.LOGIN_USERNAME] = ""
            it[Keys.LOGIN_PASSWORD_HASH] = ""
            it[Keys.LOGIN_ACCOUNT_CLEARED] = false
            it[Keys.IS_LOGGED_IN] = true
        }
    }

    suspend fun enableBiometricLockOnly() {
        context.userPreferencesDataStore.edit {
            it[Keys.LOGIN_ENABLED] = true
            it[Keys.BIOMETRIC_UNLOCK_ENABLED] = true
            it[Keys.LOGIN_ACCOUNT_CLEARED] = false
            it[Keys.IS_LOGGED_IN] = true
        }
    }

    suspend fun setupLoginAccount(username: String, password: String) {
        val cleanUser = username.trim()
        val hash = hashPassword(cleanUser, password)
        context.userPreferencesDataStore.edit {
            it[Keys.LOGIN_USERNAME] = cleanUser
            it[Keys.LOGIN_PASSWORD_HASH] = hash
            it[Keys.LOGIN_ENABLED] = true
            it[Keys.LOGIN_ACCOUNT_CLEARED] = false
            it[Keys.IS_LOGGED_IN] = true
        }
    }

    suspend fun setLoggedIn(loggedIn: Boolean) {
        context.userPreferencesDataStore.edit {
            it[Keys.IS_LOGGED_IN] = loggedIn
        }
    }

    suspend fun updateLoginPassword(username: String, newPassword: String) {
        val cleanUser = username.trim()
        val hash = hashPassword(cleanUser, newPassword)
        context.userPreferencesDataStore.edit {
            it[Keys.LOGIN_USERNAME] = cleanUser
            it[Keys.LOGIN_PASSWORD_HASH] = hash
            it[Keys.LOGIN_ENABLED] = true
            it[Keys.LOGIN_ACCOUNT_CLEARED] = false
            it[Keys.IS_LOGGED_IN] = true
        }
    }

    suspend fun disableLoginAccount() {
        context.userPreferencesDataStore.edit {
            it[Keys.LOGIN_ENABLED] = false
            it[Keys.LOGIN_USERNAME] = ""
            it[Keys.LOGIN_PASSWORD_HASH] = ""
            it[Keys.LOCK_PIN_HASH] = ""
            it[Keys.LOGIN_ACCOUNT_CLEARED] = true
            it[Keys.IS_LOGGED_IN] = true
            it[Keys.BIOMETRIC_UNLOCK_ENABLED] = false
            it[Keys.LEGACY_LOCK_PROMPT_DISMISSED] = true
        }
    }

    suspend fun dismissLegacyLockPrompt() {
        context.userPreferencesDataStore.edit {
            it[Keys.LEGACY_LOCK_PROMPT_DISMISSED] = true
        }
    }

    suspend fun markRootHabitNotified(habitId: Long) {
        context.userPreferencesDataStore.edit { prefs ->
            val current = (prefs[Keys.NOTIFIED_ROOT_HABIT_IDS] ?: "")
                .split(",")
                .mapNotNull { it.trim().toLongOrNull() }
                .toMutableSet()
            current.add(habitId)
            prefs[Keys.NOTIFIED_ROOT_HABIT_IDS] = current.sorted().joinToString(",")
        }
    }

    suspend fun dismissOverSevenSuggestion() {
        context.userPreferencesDataStore.edit {
            it[Keys.OVER_SEVEN_SUGGESTION_DISMISSED] = true
        }
    }

    suspend fun setBiometricUnlockEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit {
            it[Keys.BIOMETRIC_UNLOCK_ENABLED] = enabled
        }
    }

    suspend fun setPersonalManifesto(text: String) {
        context.userPreferencesDataStore.edit {
            it[Keys.PERSONAL_MANIFESTO] = text.trim().take(400)
        }
    }

    suspend fun setHabitSortOrderIds(orderedIds: List<Long>) {
        context.userPreferencesDataStore.edit {
            it[Keys.HABIT_SORT_ORDER_IDS] = orderedIds.distinct().joinToString(",")
        }
    }

    suspend fun setPersistentRepeatNotificationsEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit {
            it[Keys.PERSISTENT_REPEAT_NOTIFICATIONS] = enabled
        }
    }

    suspend fun setNotificationRepeatIntervalMinutes(minutes: Int) {
        context.userPreferencesDataStore.edit {
            it[Keys.NOTIFICATION_REPEAT_INTERVAL_MIN] = minutes.coerceIn(1, 30)
        }
    }

    suspend fun markStageCelebrated(level: Int) {
        context.userPreferencesDataStore.edit { prefs ->
            val current = (prefs[Keys.CELEBRATED_STAGE_LEVELS] ?: "")
                .split(",")
                .mapNotNull { it.trim().toIntOrNull() }
                .toMutableSet()
            current.add(level)
            prefs[Keys.CELEBRATED_STAGE_LEVELS] = current.sorted().joinToString(",")
            val prevLast = prefs[Keys.LAST_KNOWN_STAGE_LEVEL] ?: 0
            if (level > prevLast) {
                prefs[Keys.LAST_KNOWN_STAGE_LEVEL] = level
            }
        }
    }

    suspend fun setLastKnownStageLevel(level: Int) {
        context.userPreferencesDataStore.edit {
            it[Keys.LAST_KNOWN_STAGE_LEVEL] = level.coerceAtLeast(1)
        }
    }

    suspend fun recordEarnedMilestones(ids: Set<String>) {
        if (ids.isEmpty()) return
        context.userPreferencesDataStore.edit { prefs ->
            val current = (prefs[Keys.EARNED_MILESTONE_IDS] ?: "")
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            current.addAll(ids)
            prefs[Keys.EARNED_MILESTONE_IDS] = current.sorted().joinToString("|")
        }
    }

    suspend fun setLastFullDayBadgeEpochDay(epochDay: Long) {
        context.userPreferencesDataStore.edit {
            it[Keys.LAST_FULL_DAY_BADGE_EPOCH_DAY] = epochDay
        }
    }

    suspend fun setCelebrationsEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.CELEBRATIONS_ENABLED] = enabled }
    }

    suspend fun setWeeklySummaryEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.WEEKLY_SUMMARY_ENABLED] = enabled }
    }

    suspend fun setSmartEveningReminderEnabled(enabled: Boolean) {
        context.userPreferencesDataStore.edit { it[Keys.SMART_EVENING_REMINDER_ENABLED] = enabled }
    }

    suspend fun setSmartEveningReminderMinute(minuteOfDay: Int) {
        context.userPreferencesDataStore.edit {
            it[Keys.SMART_EVENING_REMINDER_MINUTE] = minuteOfDay.coerceIn(7 * 60, 22 * 60 + 59)
        }
    }

    suspend fun setDefaultSnoozeMinutes(minutes: Int) {
        context.userPreferencesDataStore.edit {
            it[Keys.DEFAULT_SNOOZE_MINUTES] = minutes.coerceIn(5, 180)
        }
    }

    suspend fun setDisplayName(name: String) {
        context.userPreferencesDataStore.edit {
            it[Keys.DISPLAY_NAME] = name.trim().take(40)
        }
    }

    suspend fun setProfilePhotoPath(path: String?) {
        context.userPreferencesDataStore.edit {
            if (path.isNullOrBlank()) {
                it.remove(Keys.PROFILE_PHOTO_PATH)
            } else {
                it[Keys.PROFILE_PHOTO_PATH] = path
            }
        }
    }

    suspend fun markHabitMasteryCelebrated(habitId: Long, tierLevel: Int) {
        val key = "${habitId}_$tierLevel"
        context.userPreferencesDataStore.edit { prefs ->
            val current = (prefs[Keys.CELEBRATED_HABIT_MASTERY_KEYS] ?: "")
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toMutableSet()
            current.add(key)
            prefs[Keys.CELEBRATED_HABIT_MASTERY_KEYS] = current.sorted().joinToString("|")
        }
    }

    /**
     * Etik bildirim limiti: gunde en fazla [maxPerDay] (varsayilan 3) bildirim izni verir.
     */
    suspend fun tryConsumeDailyNotificationSlot(
        todayEpochDay: Long,
        maxPerDay: Int = 3
    ): Boolean {
        var allowed = false
        context.userPreferencesDataStore.edit { prefs ->
            val storedDay = prefs[Keys.DAILY_NOTIF_COUNT_EPOCH_DAY] ?: 0L
            val currentCount = if (storedDay == todayEpochDay) {
                prefs[Keys.DAILY_NOTIF_SENT_COUNT] ?: 0
            } else {
                0
            }
            if (currentCount < maxPerDay) {
                prefs[Keys.DAILY_NOTIF_COUNT_EPOCH_DAY] = todayEpochDay
                prefs[Keys.DAILY_NOTIF_SENT_COUNT] = currentCount + 1
                allowed = true
            }
        }
        return allowed
    }

    companion object {
        private const val PBKDF2_PREFIX = "pbkdf2_v2"
        private const val PBKDF2_ITERATIONS = 120_000

        fun verifyPin(pin: String, storedHash: String): Boolean {
            if (storedHash.isBlank()) return false
            return verifyPassword("pin_lock", pin.trim(), storedHash)
        }

        fun hashPassword(username: String, password: String): String {
            val normalizedUser = username.trim().lowercase()
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val derived = pbkdf2HmacSha256(
                passwordBytes = "$normalizedUser:$password".toByteArray(Charsets.UTF_8),
                salt = salt,
                iterations = PBKDF2_ITERATIONS
            )
            return "$PBKDF2_PREFIX:$PBKDF2_ITERATIONS:${salt.toHex()}:${derived.toHex()}"
        }

        fun verifyPassword(username: String, password: String, storedHash: String): Boolean {
            if (storedHash.isBlank()) return false
            val normalizedUser = username.trim().lowercase()
            if (storedHash.startsWith("$PBKDF2_PREFIX:")) {
                val parts = storedHash.split(":")
                if (parts.size != 4) return false
                val iterations = parts[1].toIntOrNull() ?: return false
                if (iterations < 10_000 || iterations > 500_000) return false
                val salt = parts[2].hexToBytesOrNull() ?: return false
                val expected = parts[3].hexToBytesOrNull() ?: return false
                val actual = pbkdf2HmacSha256(
                    passwordBytes = "$normalizedUser:$password".toByteArray(Charsets.UTF_8),
                    salt = salt,
                    iterations = iterations
                )
                return MessageDigest.isEqual(actual, expected)
            }
            // Legacy SHA-256 uyumlulugu (sabit zamanli karsilastirma)
            val digest = MessageDigest.getInstance("SHA-256")
            val actualHex = digest
                .digest("kimlik_iz_auth_v1:$normalizedUser:$password".toByteArray(Charsets.UTF_8))
                .toHex()
            return MessageDigest.isEqual(
                actualHex.toByteArray(Charsets.UTF_8),
                storedHash.toByteArray(Charsets.UTF_8)
            )
        }

        private fun pbkdf2HmacSha256(
            passwordBytes: ByteArray,
            salt: ByteArray,
            iterations: Int
        ): ByteArray {
            val mac = Mac.getInstance("HmacSHA256")
            mac.init(SecretKeySpec(passwordBytes, "HmacSHA256"))
            val saltAndBlock = ByteArray(salt.size + 4)
            System.arraycopy(salt, 0, saltAndBlock, 0, salt.size)
            saltAndBlock[salt.size + 3] = 1
            var u = mac.doFinal(saltAndBlock)
            val out = u.copyOf()
            for (i in 2..iterations) {
                u = mac.doFinal(u)
                for (j in out.indices) {
                    out[j] = (out[j].toInt() xor u[j].toInt()).toByte()
                }
            }
            return out
        }

        private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

        private fun String.hexToBytesOrNull(): ByteArray? {
            if (length % 2 != 0) return null
            return runCatching {
                ByteArray(length / 2) { idx ->
                    substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
                }
            }.getOrNull()
        }
    }

    suspend fun restoreVisualAndPrivacyPreferences(
        themePreference: ThemePreference,
        colorPalette: AppColorPalette,
        habitLayoutStyle: HabitLayoutStyle,
        cardDesignStyle: CardDesignStyle,
        dynamicColorEnabled: Boolean,
        screenPrivacyEnabled: Boolean,
        hapticFeedbackEnabled: Boolean,
        habitVisualStyle: HabitVisualStyle = HabitVisualStyle.TREE
    ) {
        context.userPreferencesDataStore.edit {
            it[Keys.THEME_PREFERENCE] = themePreference.name
            it[Keys.COLOR_PALETTE] = colorPalette.name
            it[Keys.HABIT_LAYOUT_STYLE] = habitLayoutStyle.name
            it[Keys.CARD_DESIGN_STYLE] = cardDesignStyle.name
            it[Keys.HABIT_VISUAL_STYLE] = habitVisualStyle.name
            it[Keys.DYNAMIC_COLOR] = dynamicColorEnabled
            it[Keys.SCREEN_PRIVACY] = screenPrivacyEnabled
            it[Keys.HAPTIC_FEEDBACK] = hapticFeedbackEnabled
            it[Keys.ONBOARDING_COMPLETED] = true
            it[Keys.INITIAL_SAMPLE_HANDLED] = true
        }
    }
}
