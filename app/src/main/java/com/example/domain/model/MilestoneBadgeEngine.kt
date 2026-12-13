package com.example.domain.model

import com.example.data.local.HabitLogStatus
import com.example.data.repository.SmokingSavingsSummary
import kotlin.math.roundToInt

enum class MilestoneCategory(val label: String) {
    HABIT_DAYS("Alışkanlık Günleri"),
    MASTERY_TIER("Ustalık Kademeleri"),
    GAINS("Kazanımlar")
}

data class MilestoneBadgeItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: MilestoneCategory,
    val isUnlocked: Boolean,
    val progressLabel: String
)

data class MilestoneEvaluationResult(
    val allBadges: List<MilestoneBadgeItem>,
    val newlyUnlockedIds: Set<String>,
    val newlyUnlockedBadges: List<MilestoneBadgeItem>,
    val unlockedCount: Int
)

/**
 * Yalnizca HabitMasteryInfo, mevcut aliskanlik kayitlari ve SmokingSavingsSummary uzerinden
 * kilometre taslarini hesaplar. Her rozet yalnizca bir kez kazanilip UserPreferences'ta saklanir.
 */
object MilestoneBadgeEngine {

    private val dayMilestones = listOf(3, 7, 21, 66)
    private val tierMilestones = listOf(
        HabitMasteryTier.SPROUT,
        HabitMasteryTier.ROOT,
        HabitMasteryTier.TRUNK,
        HabitMasteryTier.IDENTITY
    )

    fun evaluate(
        habits: List<HabitDashboardItem>,
        smokingSavings: SmokingSavingsSummary?,
        alreadyEarnedIds: Set<String>
    ): MilestoneEvaluationResult {
        val badges = mutableListOf<MilestoneBadgeItem>()

        // 1. Aliskanlik bazinda 3 / 7 / 21 / 66 yapilan gun
        habits.forEach { item ->
            val doneDays = item.mastery.accumulatedDays.roundToInt().coerceAtLeast(
                item.allLogs.count {
                    it.status == HabitLogStatus.FULL ||
                        it.status == HabitLogStatus.TWO_MINUTE ||
                        it.status == HabitLogStatus.AVOIDED
                }
            )
            dayMilestones.forEach { targetDays ->
                val id = "habit_${item.habit.id}_days_$targetDays"
                val unlocked = doneDays >= targetDays || id in alreadyEarnedIds
                badges.add(
                    MilestoneBadgeItem(
                        id = id,
                        title = "${item.habit.title} • $targetDays Gün",
                        subtitle = "$targetDays yapılan gün kilometre taşı",
                        category = MilestoneCategory.HABIT_DAYS,
                        isUnlocked = unlocked,
                        progressLabel = "${doneDays.coerceAtMost(targetDays)}/$targetDays gün"
                    )
                )
            }
        }

        // 2. Kademe atlama (Filiz, Kok, Govde, Kimlik)
        val bestTierLevel = habits.maxOfOrNull { maxOf(it.mastery.tier.level, it.mastery.peakTier.level) } ?: 1
        tierMilestones.forEach { tier ->
            val id = "tier_${tier.name.lowercase()}"
            val unlocked = bestTierLevel >= tier.level || id in alreadyEarnedIds
            val matchedHabit = habits.firstOrNull {
                it.mastery.tier.level >= tier.level || it.mastery.peakTier.level >= tier.level
            }
            badges.add(
                MilestoneBadgeItem(
                    id = id,
                    title = "Sv.${tier.level} ${tier.title}",
                    subtitle = matchedHabit?.let { "${it.habit.title} bu kademeye ulaştı" }
                        ?: "${tier.minAccumulatedDays}+ gün ile açılan ustalık kademesi",
                    category = MilestoneCategory.MASTERY_TIER,
                    isUnlocked = unlocked,
                    progressLabel = if (unlocked) "Açıldı" else "${tier.minAccumulatedDays} gün"
                )
            )
        }

        // 3. Kazanimlar: ilk paket, 1.000 TL, 5.000 TL, 24 saat, 100 saat
        val packsAvoided = smokingSavings?.let {
            it.totalCigarettesAvoided.toDouble() / it.cigarettesPerPack.coerceAtLeast(1).toDouble()
        } ?: 0.0
        val moneySavedTl = smokingSavings?.totalMoneySavedTl ?: 0.0
        val totalMinutesReclaimed = computeReclaimedMinutes(habits, smokingSavings)
        val hoursReclaimed = totalMinutesReclaimed / 60.0

        val gainSpecs = listOf(
            Triple("gain_first_pack", "İlk Paket", Triple("1 paket sigaradan uzak duruldu", packsAvoided >= 1.0, "${LocalDayHelper.formatDecimalCompact(packsAvoided.coerceAtMost(1.0))}/1 paket")),
            Triple("gain_1000_tl", "1.000 TL Kazanım", Triple("Biriken tasarruf 1.000 TL eşiğine ulaştı", moneySavedTl >= 1000.0, "${moneySavedTl.roundToInt().coerceAtMost(1000)}/1.000 TL")),
            Triple("gain_5000_tl", "5.000 TL Kazanım", Triple("Biriken tasarruf 5.000 TL eşiğine ulaştı", moneySavedTl >= 5000.0, "${moneySavedTl.roundToInt().coerceAtMost(5000)}/5.000 TL")),
            Triple("gain_24_hours", "24 Saat Kazanım", Triple("Toplam 24 saat kendine geri kazandırıldı", hoursReclaimed >= 24.0, "${hoursReclaimed.roundToInt().coerceAtMost(24)}/24 saat")),
            Triple("gain_100_hours", "100 Saat Kazanım", Triple("Toplam 100 saat kendine geri kazandırıldı", hoursReclaimed >= 100.0, "${hoursReclaimed.roundToInt().coerceAtMost(100)}/100 saat"))
        )

        gainSpecs.forEach { (id, title, details) ->
            val (subtitle, reached, progress) = details
            val unlocked = reached || id in alreadyEarnedIds
            badges.add(
                MilestoneBadgeItem(
                    id = id,
                    title = title,
                    subtitle = subtitle,
                    category = MilestoneCategory.GAINS,
                    isUnlocked = unlocked,
                    progressLabel = if (unlocked) "Kazanıldı" else progress
                )
            )
        }

        val unlockedNow = badges.filter { it.isUnlocked }
        val newlyUnlocked = unlockedNow.filter { it.id !in alreadyEarnedIds }
        return MilestoneEvaluationResult(
            allBadges = badges,
            newlyUnlockedIds = newlyUnlocked.map { it.id }.toSet(),
            newlyUnlockedBadges = newlyUnlocked,
            unlockedCount = unlockedNow.size
        )
    }

    private fun computeReclaimedMinutes(
        habits: List<HabitDashboardItem>,
        smokingSavings: SmokingSavingsSummary?
    ): Double {
        // Sigara icin icilmeyen her dal ~6 dk zaman kazanimi
        val smokingMinutes = (smokingSavings?.totalCigarettesAvoided ?: 0) * 6.0
        // Dakika/saat biriminde takip edilen iyi aliskanliklardan biriken odak suresi
        var habitMinutes = 0.0
        habits.forEach { item ->
            val unit = item.habit.targetUnit.lowercase(java.util.Locale.forLanguageTag("tr-TR"))
            val isMinuteUnit = unit.contains("dk") || unit.contains("dakika")
            val isHourUnit = unit.contains("saat")
            if (isMinuteUnit || isHourUnit) {
                item.allLogs.forEach { log ->
                    val v = log.measuredValue ?: 0.0
                    if (v > 0.0) {
                        habitMinutes += if (isHourUnit) v * 60.0 else v
                    }
                }
            }
        }
        return smokingMinutes + habitMinutes
    }
}
