package com.example.domain.model

import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitStackEntity
import com.example.data.local.entity.HabitStageEntity
import com.example.data.local.entity.IdentityEntity
import java.util.Calendar
import java.util.TimeZone

/**
 * minSdk 24 uyumlu yerel gun hesaplayicisi (java.time desugaring gerektirmez).
 */
object LocalDayHelper {
    fun todayEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val tz = TimeZone.getDefault()
        val localMillis = nowMillis + tz.getOffset(nowMillis)
        return Math.floorDiv(localMillis, 86_400_000L)
    }

    fun formatMinuteOfDay(minuteOfDay: Int): String {
        val clamped = ((minuteOfDay % 1440) + 1440) % 1440
        val h = clamped / 60
        val m = clamped % 60
        return "%02d:%02d".format(h, m)
    }

    fun currentDayOfWeekBit(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        // Calendar.MONDAY = 2 .. SUNDAY = 1 -> Bit 0=Pzt .. Bit 6=Paz
        val zeroBased = when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
        return 1 shl zeroBased
    }
}

enum class GoldilocksSuggestion {
    NONE,
    LEVEL_UP_4_PERCENT, // Ust uste kolayca tamamlandi -> +%4 zorluk artisi oner
    STEP_DOWN_TWO_MIN   // Ust uste aksatildi -> 2 dakikalik safhaya donus oner
}

enum class ChainCellState {
    EMPTY,
    COMPLETED_FULL,
    COMPLETED_TWO_MIN,
    AVOIDED,
    RECOVERY_PROTECTED // Asla Iki Kez Atlama kalkani ile korunan tek kacirilmis gun
}

data class ChainDayCell(
    val epochDay: Long,
    val state: ChainCellState,
    val isToday: Boolean
)

data class HabitDashboardItem(
    val habit: HabitEntity,
    val identity: IdentityEntity?,
    val stack: HabitStackEntity?,
    val stages: List<HabitStageEntity>,
    val todayStatus: HabitLogStatus?,
    val activeStreakDays: Int,
    val isInRecoveryMode: Boolean, // Dun kacirildi ama onceki gun yapildi: "Asla Iki Kez Atlama" aktif!
    val goldilocksSuggestion: GoldilocksSuggestion,
    val chainCells: List<ChainDayCell>, // Son 28 gun GitHub tarzi zincir
    val totalAvoidanceDays: Int
)

data class EmotionIntensityBadge(
    val emotionId: Long,
    val name: String,
    val intensity: Int
)

data class AwarenessEntrySummary(
    val id: Long,
    val createdAt: Long,
    val activityLabel: String,
    val emotions: List<EmotionIntensityBadge>,
    val emotionNote: String,
    val thoughtLabel: String,
    val thoughtCategoryName: String?,
    val thoughtNote: String,
    val linkedHabitTitle: String?,
    val linkedIdentityTitle: String?,
    val isUrgeTriggered: Boolean
)

data class HabitLogExportRow(
    val dateEpochDay: Long,
    val completedAt: Long,
    val habitTitle: String,
    val habitType: HabitType,
    val identityTitle: String,
    val status: HabitLogStatus,
    val votesEarned: Int,
    val twoMinuteVersion: String
)

data class CreateHabitDraft(
    val identityId: Long?,
    val type: HabitType,
    val title: String,
    val cueTimeMinute: Int?,
    val cueLocation: String,
    val anchorHabitText: String,
    val triggerEnvironmentNote: String,
    val temptationBundle: String,
    val motivationRitual: String,
    val avoidanceBenefitLabel: String,
    val twoMinuteVersion: String,
    val stage1Text: String,
    val stage2Text: String,
    val stage3Text: String,
    val commitmentNote: String,
    val microRewardText: String,
    val contractPartnerName: String,
    val contractConsequence: String,
    val enableReminder: Boolean
)
