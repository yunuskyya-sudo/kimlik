package com.example.domain.model

import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Aliskanlik Ustalik Kademeleri (5 Kademe):
 * Her aliskanligin kendi "Aliskanlik Birikimi" (yapilan gun sayisi) ve son donem orani vardir.
 * Kart rengi aciktan (Sv.1 Tohum) koyu ve derin tona (Sv.5 Kimlik) dogru kademeli olarak koyulasir.
 */
enum class HabitMasteryTier(
    val level: Int,
    val title: String,
    val minAccumulatedDays: Int,
    val minRatePercent: Int,
    val rateWindowDays: Int,
    val shortHint: String,
    val colorDepthFactor: Float
) {
    SEED(
        level = 1,
        title = "Tohum",
        minAccumulatedDays = 0,
        minRatePercent = 0,
        rateWindowDays = 0,
        shortHint = "0-2 yapılan gün",
        colorDepthFactor = 0.0f
    ),
    SPROUT(
        level = 2,
        title = "Filiz",
        minAccumulatedDays = 3,
        minRatePercent = 0,
        rateWindowDays = 7,
        shortHint = "3+ yapılan gün",
        colorDepthFactor = 0.28f
    ),
    ROOT(
        level = 3,
        title = "Kök",
        minAccumulatedDays = 7,
        minRatePercent = 60,
        rateWindowDays = 14,
        shortHint = "7+ gün · son 14g ≥ %60",
        colorDepthFactor = 0.56f
    ),
    TRUNK(
        level = 4,
        title = "Gövde",
        minAccumulatedDays = 21,
        minRatePercent = 70,
        rateWindowDays = 28,
        shortHint = "21+ gün · son 28g ≥ %70",
        colorDepthFactor = 0.80f
    ),
    IDENTITY(
        level = 5,
        title = "Kimlik",
        minAccumulatedDays = 66,
        minRatePercent = 85,
        rateWindowDays = 28,
        shortHint = "66+ gün · son 28g ≥ %85",
        colorDepthFactor = 1.0f
    );

    companion object {
        fun forLevel(level: Int): HabitMasteryTier =
            entries.firstOrNull { it.level == level.coerceIn(1, entries.size) } ?: SEED
    }
}

data class HabitMasteryInfo(
    val tier: HabitMasteryTier,
    val peakTier: HabitMasteryTier = tier,
    val nextTier: HabitMasteryTier? = null,
    val accumulatedDays: Double = 0.0,
    val peakAccumulatedDays: Double = accumulatedDays,
    val floorAccumulatedDays: Double = peakAccumulatedDays * 0.5,
    val recent14RatePercent: Int = 0,
    val recent28RatePercent: Int = 0,
    val activeStreakDays: Int = 0,
    val bestStreakDays: Int = activeStreakDays,
    val previousBestStreakDays: Int = 0,
    val progressToNext: Float = 0f,
    val daysToNextTier: Int = 0,
    val isEroding: Boolean = false,
    val erosionLostInPeriod: Double = 0.0,
    val repairProgressDays: Int = 0,
    val justCompletedRepair: Boolean = false,
    val lastRestoredAmount: Double = 0.0,
    val justBrokeStreak: Boolean = false
) {
    val accumulatedDaysRounded: Int
        get() = accumulatedDays.roundToInt()

    val summaryLine: String
        get() = "Şu an: ${tier.title} | Zirve: ${peakTier.title} | Birikim: $accumulatedDaysRounded gün"

    val erosionMessage: String?
        get() = if (isEroding) {
            "Birikim eriyor: -%1/gün. 7 başarılı günle onarabilirsin."
        } else {
            null
        }

    val repairMessage: String?
        get() = if (justCompletedRepair) {
            "Onarım tamamlandı: kaybettiğin birikimin yarısını geri kazandın."
        } else {
            null
        }

    val streakEncouragementMessage: String?
        get() = when {
            activeStreakDays == 0 && accumulatedDaysRounded > 0 && (justBrokeStreak || bestStreakDays > 0) ->
                "Seri sıfırlandı ama $accumulatedDaysRounded günlük emeğin duruyor. Bugün 2 dakikalık versiyonla yeniden başla."
            activeStreakDays > 0 && previousBestStreakDays > activeStreakDays ->
                "Daha önce $previousBestStreakDays gün başardın; bu ikinci denemen, ilkinden güçlüsün."
            else -> null
        }

    val primaryCoachingMessage: String?
        get() = repairMessage ?: erosionMessage ?: streakEncouragementMessage
}

object HabitMasteryEngine {

    const val EROSION_TRIGGER_DAYS = 14
    const val EROSION_DAILY_RATE = 0.01
    const val EROSION_FLOOR_RATIO = 0.5
    const val REPAIR_TARGET_DAYS = 7
    const val TIER_DEMOTION_DAYS = 7

    /**
     * Bir aliskanligin belirli bir gundeki kaydinin "yapilan gun" (Aliskanlik Birikimi & seri)
     * sayilip sayilmayacagini belirler:
     * - Insa: Evet (FULL), 2 dakikalik adim (TWO_MINUTE), veya sayisal > 0
     * - Birakma (sigara haric): Korundu (AVOIDED)
     * - Sigara (sayisal limitli BAD): limit alti ve tam limit (<= targetValue) dahil
     */
    fun isDoneOnDay(habit: HabitEntity, log: HabitLogEntity?): Boolean {
        if (log == null) return false
        val target = habit.targetValue?.takeIf { it > 0.0 }
        return when (habit.type) {
            HabitType.BAD -> {
                if (target != null && log.measuredValue != null) {
                    log.measuredValue <= target
                } else {
                    log.status == HabitLogStatus.AVOIDED ||
                        log.status == HabitLogStatus.FULL ||
                        log.status == HabitLogStatus.TWO_MINUTE
                }
            }
            HabitType.GOOD -> {
                if (target != null && log.measuredValue != null) {
                    log.measuredValue > 0.0
                } else {
                    log.status == HabitLogStatus.FULL ||
                        log.status == HabitLogStatus.TWO_MINUTE ||
                        log.status == HabitLogStatus.AVOIDED
                }
            }
        }
    }

    /**
     * Aliskanligin etkin baslangic gunu:
     * Olusturulma tarihi ile mevcut en eski kayit tarihinden daha erken olani kullanir
     * (boylece iceri aktarilan gecmis kayitlar korunur, yeni eklenen aliskanlik ise gecmise etki etmez).
     */
    fun effectiveStartEpochDay(habit: HabitEntity, logs: List<HabitLogEntity>): Long {
        val createdDay = LocalDayHelper.todayEpochDay(habit.createdAt)
        val earliestLog = logs.minOfOrNull { it.dateEpochDay }
        return if (earliestLog != null) minOf(createdDay, earliestLog) else createdDay
    }

    /**
     * Aliskanligin tum gecmis kayitlari uzerinden gun-gun deterministik simulasyon:
     * Kademe yukselmesi, 7 gunde bir dusme, seri (Asla Iki Kez Atlama kalkani),
     * 14 gun sonrasi %1/gun birikim erimesi (%50 taban) ve 7 basarili gunle %50 onarim.
     */
    fun evaluateHistory(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        todayEpochDay: Long = LocalDayHelper.todayEpochDay()
    ): HabitMasteryInfo {
        val startDay = effectiveStartEpochDay(habit, logs)
        if (startDay > todayEpochDay) {
            return buildFinalInfo(
                tier = HabitMasteryTier.SEED,
                peakTier = HabitMasteryTier.SEED,
                accumulatedDays = 0.0,
                peakAccumulatedDays = 0.0,
                recent14Rate = 0,
                recent28Rate = 0,
                activeStreak = 0,
                bestStreak = 0,
                previousBestStreak = 0,
                isEroding = false,
                erosionLostInPeriod = 0.0,
                repairProgressDays = 0,
                justCompletedRepair = false,
                lastRestoredAmount = 0.0,
                justBrokeStreak = false
            )
        }

        val logByDay = logs.associateBy { it.dateEpochDay }
        val evaluatedOutcomes = ArrayList<Boolean>()

        var currentTier = HabitMasteryTier.SEED
        var peakTier = HabitMasteryTier.SEED
        var accumulatedDays = 0.0
        var peakAccumulatedDays = 0.0

        var activeStreak = 0
        var bestStreak = 0
        var previousBestStreak = 0
        var consecutiveMisses = 0
        var justBrokeStreak = false

        var tierFailDays = 0
        var erosionFailDays = 0
        var isEroding = false
        var erosionLostInPeriod = 0.0
        var repairSuccessStreak = 0
        var justCompletedRepair = false
        var lastRestoredAmount = 0.0

        for (day in startDay..todayEpochDay) {
            val log = logByDay[day]
            val isScheduled = habit.isScheduledOnEpochDay(day)
            if (!isScheduled && log == null) {
                continue
            }

            // Bugun henuz bitmedi (00:00 olmadi) ve kayit girilmediyse bugunu kacirma sayma
            if (day == todayEpochDay && log == null) {
                continue
            }

            val done = isDoneOnDay(habit, log)
            evaluatedOutcomes.add(done)

            // 1. Seri (Asla Iki Kez Atlama kalkani: 1 bos gun seriyi kirmaz, 2 ardisik gun kirar)
            if (done) {
                activeStreak++
                consecutiveMisses = 0
                justBrokeStreak = false
                if (activeStreak > bestStreak) {
                    bestStreak = activeStreak
                }
            } else {
                consecutiveMisses++
                if (consecutiveMisses >= 2) {
                    if (activeStreak > 0) {
                        previousBestStreak = maxOf(previousBestStreak, activeStreak)
                        justBrokeStreak = true
                    }
                    activeStreak = 0
                }
            }

            // 2. Birikim artisi & Onarim kontrolu
            if (done) {
                accumulatedDays += 1.0
                if (accumulatedDays > peakAccumulatedDays) {
                    peakAccumulatedDays = accumulatedDays
                }
                justCompletedRepair = false
                lastRestoredAmount = 0.0

                if (isEroding) {
                    repairSuccessStreak++
                    if (repairSuccessStreak >= REPAIR_TARGET_DAYS) {
                        val restored = erosionLostInPeriod * 0.5
                        accumulatedDays += restored
                        if (accumulatedDays > peakAccumulatedDays) {
                            peakAccumulatedDays = accumulatedDays
                        }
                        isEroding = false
                        erosionLostInPeriod = 0.0
                        erosionFailDays = 0
                        repairSuccessStreak = 0
                        justCompletedRepair = true
                        lastRestoredAmount = restored
                    }
                }
            } else {
                justCompletedRepair = false
                lastRestoredAmount = 0.0
                repairSuccessStreak = 0
            }

            // 3. Son donem oranlari (7, 14, 28 gun)
            val rate7 = computeWindowRate(evaluatedOutcomes, 7)
            val rate14 = computeWindowRate(evaluatedOutcomes, 14)
            val rate28 = computeWindowRate(evaluatedOutcomes, 28)

            // 4. Kademe yukselmesi (sartlar saglandigi an acilir)
            val qualifiedTier = highestQualifiedTier(
                accumulatedDays = accumulatedDays,
                rate7 = rate7,
                rate14 = rate14,
                rate28 = rate28,
                doneToday = done
            )
            if (qualifiedTier.level > currentTier.level) {
                currentTier = qualifiedTier
                if (currentTier.level > peakTier.level) {
                    peakTier = currentTier
                }
                tierFailDays = 0
            }

            // 5. Kademe korunumu & her 7 gunde en fazla 1 basamak dusme
            val meetsCurrentTier = meetsTierRequirement(
                tier = currentTier,
                accumulatedDays = accumulatedDays,
                rate7 = rate7,
                rate14 = rate14,
                rate28 = rate28
            )
            if (currentTier != HabitMasteryTier.SEED) {
                if (!meetsCurrentTier) {
                    tierFailDays++
                    if (tierFailDays >= TIER_DEMOTION_DAYS) {
                        currentTier = HabitMasteryTier.forLevel(currentTier.level - 1)
                        tierFailDays = 0
                    }
                } else {
                    tierFailDays = 0
                }
            }

            // 6. Aliskanlik Birikimi Erimesi:
            // 14 gun ust uste kademe oran sartini saglamazsa (veya 14 gun ust uste yapilmazsa),
            // 15. gunden itibaren gunde %1 erir; taban = zirve birikimin %50'si.
            val failsConditionToday = !done || (currentTier.minRatePercent > 0 && !meetsCurrentTier)
            if (!isEroding) {
                if (failsConditionToday && peakAccumulatedDays > 0.0) {
                    erosionFailDays++
                    if (erosionFailDays > EROSION_TRIGGER_DAYS) {
                        isEroding = true
                    }
                } else {
                    erosionFailDays = 0
                }
            }

            if (isEroding && !done && peakAccumulatedDays > 0.0) {
                val floor = peakAccumulatedDays * EROSION_FLOOR_RATIO
                val before = accumulatedDays
                val after = (accumulatedDays * (1.0 - EROSION_DAILY_RATE)).coerceAtLeast(floor)
                erosionLostInPeriod += (before - after)
                accumulatedDays = after
            }
        }

        val finalRate14 = computeWindowRate(evaluatedOutcomes, 14)
        val finalRate28 = computeWindowRate(evaluatedOutcomes, 28)

        return buildFinalInfo(
            tier = currentTier,
            peakTier = peakTier,
            accumulatedDays = accumulatedDays,
            peakAccumulatedDays = peakAccumulatedDays,
            recent14Rate = finalRate14,
            recent28Rate = finalRate28,
            activeStreak = activeStreak,
            bestStreak = bestStreak,
            previousBestStreak = previousBestStreak,
            isEroding = isEroding,
            erosionLostInPeriod = erosionLostInPeriod,
            repairProgressDays = repairSuccessStreak,
            justCompletedRepair = justCompletedRepair,
            lastRestoredAmount = lastRestoredAmount,
            justBrokeStreak = justBrokeStreak
        )
    }

    /**
     * Hizli / test amacli anlik degerlendirme (yalnizca birikim ve oran biliniyorsa).
     */
    fun evaluateSnapshot(
        accumulatedDays: Double,
        recent14RatePercent: Int = 100,
        recent28RatePercent: Int = 100,
        activeStreakDays: Int = accumulatedDays.roundToInt()
    ): HabitMasteryInfo {
        val tier = highestQualifiedTier(
            accumulatedDays = accumulatedDays,
            rate7 = recent14RatePercent,
            rate14 = recent14RatePercent,
            rate28 = recent28RatePercent,
            doneToday = activeStreakDays > 0
        )
        return buildFinalInfo(
            tier = tier,
            peakTier = tier,
            accumulatedDays = accumulatedDays,
            peakAccumulatedDays = accumulatedDays,
            recent14Rate = recent14RatePercent,
            recent28Rate = recent28RatePercent,
            activeStreak = activeStreakDays,
            bestStreak = activeStreakDays,
            previousBestStreak = 0,
            isEroding = false,
            erosionLostInPeriod = 0.0,
            repairProgressDays = 0,
            justCompletedRepair = false,
            lastRestoredAmount = 0.0,
            justBrokeStreak = false
        )
    }

    private fun computeWindowRate(outcomes: List<Boolean>, windowSize: Int): Int {
        if (outcomes.isEmpty() || windowSize <= 0) return 0
        val slice = if (outcomes.size <= windowSize) outcomes else outcomes.subList(outcomes.size - windowSize, outcomes.size)
        val doneCount = slice.count { it }
        return ((doneCount.toDouble() / slice.size.toDouble()) * 100.0).roundToInt().coerceIn(0, 100)
    }

    private fun highestQualifiedTier(
        accumulatedDays: Double,
        rate7: Int,
        rate14: Int,
        rate28: Int,
        doneToday: Boolean
    ): HabitMasteryTier = when {
        accumulatedDays >= HabitMasteryTier.IDENTITY.minAccumulatedDays &&
            rate28 >= HabitMasteryTier.IDENTITY.minRatePercent -> HabitMasteryTier.IDENTITY
        accumulatedDays >= HabitMasteryTier.TRUNK.minAccumulatedDays &&
            rate28 >= HabitMasteryTier.TRUNK.minRatePercent -> HabitMasteryTier.TRUNK
        accumulatedDays >= HabitMasteryTier.ROOT.minAccumulatedDays &&
            rate14 >= HabitMasteryTier.ROOT.minRatePercent -> HabitMasteryTier.ROOT
        accumulatedDays >= HabitMasteryTier.SPROUT.minAccumulatedDays &&
            (doneToday || rate7 > 0) -> HabitMasteryTier.SPROUT
        else -> HabitMasteryTier.SEED
    }

    private fun meetsTierRequirement(
        tier: HabitMasteryTier,
        accumulatedDays: Double,
        rate7: Int,
        rate14: Int,
        rate28: Int
    ): Boolean = when (tier) {
        HabitMasteryTier.SEED -> true
        HabitMasteryTier.SPROUT -> accumulatedDays >= tier.minAccumulatedDays && rate7 > 0
        HabitMasteryTier.ROOT -> accumulatedDays >= tier.minAccumulatedDays && rate14 >= tier.minRatePercent
        HabitMasteryTier.TRUNK -> accumulatedDays >= tier.minAccumulatedDays && rate28 >= tier.minRatePercent
        HabitMasteryTier.IDENTITY -> accumulatedDays >= tier.minAccumulatedDays && rate28 >= tier.minRatePercent
    }

    private fun buildFinalInfo(
        tier: HabitMasteryTier,
        peakTier: HabitMasteryTier,
        accumulatedDays: Double,
        peakAccumulatedDays: Double,
        recent14Rate: Int,
        recent28Rate: Int,
        activeStreak: Int,
        bestStreak: Int,
        previousBestStreak: Int,
        isEroding: Boolean,
        erosionLostInPeriod: Double,
        repairProgressDays: Int,
        justCompletedRepair: Boolean,
        lastRestoredAmount: Double,
        justBrokeStreak: Boolean
    ): HabitMasteryInfo {
        val allTiers = HabitMasteryTier.entries
        val nextTier = allTiers.firstOrNull { it.level == tier.level + 1 }
        val progress = if (nextTier == null) {
            1f
        } else {
            val span = (nextTier.minAccumulatedDays - tier.minAccumulatedDays).coerceAtLeast(1)
            val daysProg = ((accumulatedDays - tier.minAccumulatedDays) / span.toDouble()).toFloat().coerceIn(0f, 1f)
            if (nextTier.minRatePercent > 0) {
                val relevantRate = if (nextTier.rateWindowDays <= 14) recent14Rate else recent28Rate
                val rateProg = (relevantRate.toFloat() / nextTier.minRatePercent.toFloat()).coerceIn(0f, 1f)
                ((daysProg + rateProg) / 2f).coerceIn(0f, 1f)
            } else {
                daysProg
            }
        }
        val daysRemaining = nextTier?.let {
            ceil((it.minAccumulatedDays - accumulatedDays).coerceAtLeast(0.0)).toInt()
        } ?: 0

        return HabitMasteryInfo(
            tier = tier,
            peakTier = peakTier,
            nextTier = nextTier,
            accumulatedDays = accumulatedDays,
            peakAccumulatedDays = peakAccumulatedDays,
            floorAccumulatedDays = peakAccumulatedDays * EROSION_FLOOR_RATIO,
            recent14RatePercent = recent14Rate,
            recent28RatePercent = recent28Rate,
            activeStreakDays = activeStreak,
            bestStreakDays = bestStreak,
            previousBestStreakDays = previousBestStreak,
            progressToNext = progress,
            daysToNextTier = daysRemaining,
            isEroding = isEroding,
            erosionLostInPeriod = erosionLostInPeriod,
            repairProgressDays = repairProgressDays,
            justCompletedRepair = justCompletedRepair,
            lastRestoredAmount = lastRestoredAmount,
            justBrokeStreak = justBrokeStreak
        )
    }
}
