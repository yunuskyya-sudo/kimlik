package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.local.GoalMetricMode
import com.example.data.local.GoalTimeframe

/**
 * Gunluk Plan gorevleri (Gunun 3 Ana Onceligi + ek kontrol listesi).
 */
@Entity(
    tableName = "daily_plan_tasks",
    indices = [Index(value = ["dateEpochDay", "isTopPriority", "sortOrder"])]
)
data class DailyPlanTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val title: String,
    val isTopPriority: Boolean = false,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Profesyonel Cevrimdisi Not Defteri (Sabitlenebilir, kategorize, aranabilir).
 */
@Entity(
    tableName = "personal_notes",
    indices = [Index(value = ["isPinned", "updatedAt"])]
)
data class PersonalNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String = "Genel",
    val isPinned: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Haftalik Pazar Degerlendirme Raporu & Gelecek Haftanin 1 Odak Cumlesi.
 */
@Entity(tableName = "weekly_reviews")
data class WeeklyReviewEntity(
    @PrimaryKey val weekStartEpochDay: Long,
    val focusSentence: String = "",
    val winNote: String = "",
    val obstacleNote: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Kurabiye Kavanozu (Cookie Jar - David Goggins / Kart 3):
 * Zorlandigin anlarda cekip kendine hatirlatacagin gercek zaferler ve astigın zorluklar.
 */
@Entity(tableName = "cookie_jar_entries")
data class CookieJarEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val detail: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Zamanli Kisisel ve Aliskanliga Bagli Hedefler (Haftalik, Aylik, 90 Gunluk, Yillik).
 */
@Entity(
    tableName = "goals",
    indices = [Index(value = ["isCompleted", "endEpochDay"])]
)
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val motivationNote: String = "",
    val timeframe: GoalTimeframe = GoalTimeframe.MONTHLY,
    val metricMode: GoalMetricMode = GoalMetricMode.MANUAL_PROGRESS,
    val linkedHabitId: Long? = null,
    val targetValue: Double = 1.0,
    val currentManualValue: Double = 0.0,
    val unit: String = "",
    val startEpochDay: Long,
    val endEpochDay: Long,
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

/**
 * Rehberli Rutin Akisi (Sabah / Aksam / Ozel Aliskanlik Istifleme Zinciri):
 * habitIdsCsv: Sirali aliskanlik ID'leri (orn. "3,7,2")
 * stepMinutesCsv: Her adim icin istege bagli dakika suresi (orn. "2,5,2")
 */
@Entity(tableName = "habit_routines")
data class HabitRoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val slot: String = "SABAH", // SABAH, AKSAM, GENEL
    val habitIdsCsv: String = "",
    val stepMinutesCsv: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    fun parsedHabitIds(): List<Long> =
        habitIdsCsv.split(",").mapNotNull { it.trim().toLongOrNull() }

    fun parsedStepMinutes(): List<Int> =
        stepMinutesCsv.split(",").mapNotNull { it.trim().toIntOrNull()?.coerceIn(1, 120) }
}

/**
 * Odul ve Basari Kutusu:
 * Evre veya kademe atlandiginda kazanilan / hedeflenen odulleri ve ani notlarini saklar.
 */
@Entity(
    tableName = "reward_vault_entries",
    indices = [Index(value = ["sourceKey"], unique = true)]
)
data class RewardVaultEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceKey: String,
    val title: String,
    val rewardText: String,
    val category: String = "EVRE", // EVRE, KADEME, KISISEL
    val isClaimed: Boolean = false,
    val claimedAt: Long? = null,
    val memoryNote: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
