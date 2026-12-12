package com.example.domain.model

import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * 7 Genel Kimlik Evresi (Birikim + Tutarlilik cift sartli):
 * Evre isimleri, aciklamalari ve odulleri aynen korunur.
 */
data class IdentityStageSpec(
    val level: Int,
    val romanNumeral: String,
    val title: String,
    val subtitle: String,
    val minAccumulationDays: Int,
    val minConsistencyPercent: Int,
    val defaultReward: String
)

enum class CharacterPillarType(val label: String, val shortHint: String) {
    BODY("Beden", "Hareket, uyku, beslenme ve fiziksel enerji"),
    MIND("Zihin", "Okuma, odak, farkındalık ve zihinsel berraklık"),
    FRAME("Çerçeve", "Bırakma, dürtü kontrolü ve öz-hakimiyet"),
    STABILITY("İstikrar", "Günlük ritim ve düzen sürekliliği")
}

data class CharacterPillarScore(
    val type: CharacterPillarType,
    val percent: Int, // 0..100
    val habitCount: Int
)

/**
 * Belirli bir gunde kaydedilen Farkindalik ozet bilgisi.
 */
data class AwarenessDayBonusInfo(
    val hasEntry: Boolean = false,
    val hasUrge: Boolean = false
) {
    val bonusPoints: Int
        get() = (if (hasEntry) 4 else 0) + (if (hasUrge) 3 else 0)
}

/**
 * Tek bir aliskanligin tek bir gundeki ham puan sonucu.
 */
data class HabitDayScoreResult(
    val rawPoints: Int,
    val identityVote: Int, // 0 veya 1
    val isDone: Boolean,
    val isOverLimit: Boolean = false,
    val recoveryBonusApplied: Boolean = false,
    val progressBonusApplied: Boolean = false,
    val coachingMessage: String? = null
)

/**
 * Bir gunun normalize edilmis Kimlik Puani ozeti.
 */
data class DailyIdentityScoreRecord(
    val epochDay: Long,
    val activeHabitsCount: Int,
    val completedCount: Int,
    val rawTotal: Int,
    val normalizedBaseScore: Double, // -50.0..100.0
    val awarenessBonus: Int, // 0, 4 veya 7
    val dailyScore: Double, // -50.0..107.0
    val dailySuccessPercent: Int, // 0..100
    val positiveVotes: Int,
    val totalOpportunities: Int,
    val hasAnyLoggedAction: Boolean
)

data class StageProgressionResult(
    val currentStage: IdentityStageSpec,
    val peakStage: IdentityStageSpec,
    val accumulationDays: Double,
    val peakAccumulationDays: Double,
    val consistencyPercentExact: Double,
    val isEroding: Boolean,
    val erosionLostInPeriod: Double,
    val repairProgressDays: Int,
    val justCompletedRepair: Boolean,
    val lastRestoredAmount: Double,
    val belowStageConsistencyDays: Int
)

data class IdentityEvolutionSnapshot(
    val accumulationDays: Double,
    val peakAccumulationDays: Double,
    val consistencyPercent: Int,
    val consistencyExact: Double,
    val currentStage: IdentityStageSpec,
    val nextStage: IdentityStageSpec?,
    val peakStage: IdentityStageSpec,
    val isDemotedFromPeak: Boolean,
    val stageProgress: Float, // 0f..1f (genel ozet cubuk icin)
    val accumulationProgressToNext: Float, // 0f..1f
    val consistencyProgressToNext: Float, // 0f..1f
    val todayDailyScore: Double,
    val todayDailyScoreRounded: Int,
    val todaySuccessPercent: Int,
    val todayAwarenessBonus: Int,
    val positiveVotes28: Int,
    val totalOpportunities28: Int,
    val voteRatio28Percent: Int,
    val voteRatioMessage: String,
    val isEroding: Boolean,
    val erosionLostInPeriod: Double,
    val repairProgressDays: Int,
    val justCompletedRepair: Boolean,
    val isTodayRestDay: Boolean,
    val restDayUsedThisWeek: Boolean,
    val pillars: List<CharacterPillarScore>,
    val overallBalancePercent: Int,
    val weakestPillar: CharacterPillarScore?,
    val imbalanceHint: String?,
    val dailyRecords: List<DailyIdentityScoreRecord>
) {
    val accumulationDaysRounded: Int
        get() = accumulationDays.roundToInt()

    val accumulationProgressLabel: String
        get() = if (nextStage != null) {
            "Birikim $accumulationDaysRounded/${nextStage.minAccumulationDays} gün"
        } else {
            "Birikim $accumulationDaysRounded gün"
        }

    val consistencyProgressLabel: String
        get() = if (nextStage != null) {
            "Tutarlılık %$consistencyPercent/%${nextStage.minConsistencyPercent}"
        } else {
            "Tutarlılık %$consistencyPercent"
        }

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

    val statusBannerMessage: String?
        get() = repairMessage ?: erosionMessage
}

object IdentityEvolutionEngine {

    const val MIN_NORMALIZED_DAILY_SCORE = -50.0
    const val MAX_NORMALIZED_DAILY_SCORE = 100.0
    const val AWARENESS_ENTRY_BONUS = 4
    const val AWARENESS_URGE_BONUS = 3
    const val MAX_DAILY_SCORE = 107.0

    const val CONSISTENCY_WINDOW_DAYS = 28
    const val STAGE_DEMOTION_DAYS = 7
    const val EROSION_TRIGGER_DAYS = 14
    const val EROSION_DAILY_RATE = 0.01
    const val EROSION_FLOOR_RATIO = 0.5
    const val REPAIR_TARGET_DAYS = 7

    const val MSG_BUILD_MISS = "Asla iki kez atlama: yarın 2 dakikalık versiyonu yap."
    const val MSG_QUIT_SLIP = "Tek bir kayma kimliğini silmez. Yarın korursan +5 Geri Dönüş bonusu kazanırsın."
    const val MSG_EROSION = "Birikim eriyor: -%1/gün. 7 başarılı günle onarabilirsin."
    const val MSG_REPAIR_DONE = "Onarım tamamlandı: kaybettiğin birikimin yarısını geri kazandın."

    private val TR_LOCALE = Locale.forLanguageTag("tr-TR")

    val stages: List<IdentityStageSpec> = listOf(
        IdentityStageSpec(
            level = 1,
            romanNumeral = "I",
            title = "Sürüklenen",
            subtitle = "İlk tohumları ekiyor, otomatik pilottan uyanıyorsun.",
            minAccumulationDays = 0,
            minConsistencyPercent = 0,
            defaultReward = "İlk kararlılığını kutlayacak temiz bir kahve molası"
        ),
        IdentityStageSpec(
            level = 2,
            romanNumeral = "II",
            title = "Uyanan",
            subtitle = "Kendini izlemeye başladın; 2 dakikalık adımlar ritim kuruyor.",
            minAccumulationDays = 7,
            minConsistencyPercent = 30,
            defaultReward = "Listenden seçtiğin yeni bir kitap yatırımı"
        ),
        IdentityStageSpec(
            level = 3,
            romanNumeral = "III",
            title = "Gözlemci",
            subtitle = "Dürtülerinle arana mesafe koyuyor, seçerek hareket ediyorsun.",
            minAccumulationDays = 21,
            minConsistencyPercent = 40,
            defaultReward = "Tamamen ekransız kaliteli bir dinlenme akşamı"
        ),
        IdentityStageSpec(
            level = 4,
            romanNumeral = "IV",
            title = "Çerçeve Kuran",
            subtitle = "Sözünün ağırlığı ve kendi sınırların artık hissediliyor.",
            minAccumulationDays = 45,
            minConsistencyPercent = 50,
            defaultReward = "Bedenini destekleyen kaliteli bir spor / hareket ekipmanı"
        ),
        IdentityStageSpec(
            level = 5,
            romanNumeral = "V",
            title = "Sistem Mimarı",
            subtitle = "İradeyi değil sistemi kullanıyorsun; alışkanlıklar otomatikleşti.",
            minAccumulationDays = 66,
            minConsistencyPercent = 60,
            defaultReward = "Hafta sonu doğa veya sahil kaçamağı"
        ),
        IdentityStageSpec(
            level = 6,
            romanNumeral = "VI",
            title = "Nasırlaşmış Zihin",
            subtitle = "Zor günlerde bile temel standardını koruyan disiplinli yapı.",
            minAccumulationDays = 150,
            minConsistencyPercent = 70,
            defaultReward = "Uzun süredir hedeflediğin özel bir kişisel yatırım"
        ),
        IdentityStageSpec(
            level = 7,
            romanNumeral = "VII",
            title = "Bütünleşmiş İnsan",
            subtitle = "Kimliğin ve günlük eylemlerin birbiriyle tamamen örtüşüyor.",
            minAccumulationDays = 254,
            minConsistencyPercent = 80,
            defaultReward = "Kendine layık gördüğün büyük bir deneyim ödülü"
        )
    )

    fun stageForLevel(level: Int): IdentityStageSpec =
        stages.firstOrNull { it.level == level.coerceIn(1, stages.size) } ?: stages.first()

    fun nextStageAfter(stage: IdentityStageSpec): IdentityStageSpec? =
        stages.firstOrNull { it.level == stage.level + 1 }

    fun highestQualifiedStage(accumulationDays: Double, consistencyPercent: Double): IdentityStageSpec =
        stages.lastOrNull {
            accumulationDays >= it.minAccumulationDays.toDouble() &&
                consistencyPercent >= it.minConsistencyPercent.toDouble()
        } ?: stages.first()

    fun isCigaretteHabit(habit: HabitEntity): Boolean =
        habit.type == HabitType.BAD && habit.targetValue != null && habit.targetValue > 0.0

    /**
     * Bolum 2: Aliskanlik basina ham puan hesaplamasi (2a Insa, 2b Birakma, 2c Sigara, 2d Ilk gun / kayitsiz gun).
     */
    fun scoreHabitDay(
        habit: HabitEntity,
        log: HabitLogEntity?,
        previousActiveDayDone: Boolean,
        previousActiveDayOverLimit: Boolean = !previousActiveDayDone,
        previousRecordedValue: Double? = null,
        isFirstDayOfHabit: Boolean = false,
        isDayInProgress: Boolean = false
    ): HabitDayScoreResult {
        // 2d: Gun henuz bitmemisse (00:00 olmadi) ve kayit girilmemisse ceza yok (0)
        if (log == null && isDayInProgress) {
            return HabitDayScoreResult(rawPoints = 0, identityVote = 0, isDone = false)
        }

        // 2c: Sigara (sayisal limitli birakma aliskanligi)
        if (isCigaretteHabit(habit)) {
            val limit = habit.targetValue!!
            val value = log?.measuredValue
            if (value != null) {
                return when {
                    value < limit -> {
                        val recovery = !isFirstDayOfHabit && previousActiveDayOverLimit
                        val progress = !recovery && previousRecordedValue != null && value < previousRecordedValue
                        val bonus = when {
                            recovery -> 5
                            progress -> 3
                            else -> 0
                        }
                        HabitDayScoreResult(
                            rawPoints = 10 + bonus,
                            identityVote = 1,
                            isDone = true,
                            isOverLimit = false,
                            recoveryBonusApplied = recovery,
                            progressBonusApplied = progress
                        )
                    }
                    value == limit -> {
                        val progress = previousRecordedValue != null && value < previousRecordedValue
                        HabitDayScoreResult(
                            rawPoints = 6 + (if (progress) 3 else 0),
                            identityVote = 1,
                            isDone = true,
                            isOverLimit = false,
                            progressBonusApplied = progress
                        )
                    }
                    else -> {
                        // Limitin ustunde: her 5 adet asim (yukari yuvarla) icin -2, en fazla -10
                        val excess = value - limit
                        val steps = ceil(excess / 5.0).toInt().coerceAtLeast(1)
                        val penalty = if (isFirstDayOfHabit) 0 else -(steps * 2).coerceAtMost(10)
                        val progress = previousRecordedValue != null && value < previousRecordedValue
                        val bonus = if (progress) 3 else 0
                        HabitDayScoreResult(
                            rawPoints = penalty + bonus,
                            identityVote = 0,
                            isDone = false,
                            isOverLimit = true,
                            progressBonusApplied = progress,
                            coachingMessage = MSG_QUIT_SLIP
                        )
                    }
                }
            }

            // Sayisal deger girilmeden status varsa (veya gecmis gunde kayit girilmediyse)
            if (log?.status == HabitLogStatus.AVOIDED) {
                val recovery = !isFirstDayOfHabit && previousActiveDayOverLimit
                return HabitDayScoreResult(
                    rawPoints = 10 + (if (recovery) 5 else 0),
                    identityVote = 1,
                    isDone = true,
                    isOverLimit = false,
                    recoveryBonusApplied = recovery
                )
            }
            val penalty = when {
                isFirstDayOfHabit -> 0
                previousActiveDayDone -> -5
                else -> -10
            }
            return HabitDayScoreResult(
                rawPoints = penalty,
                identityVote = 0,
                isDone = false,
                isOverLimit = true,
                coachingMessage = MSG_QUIT_SLIP
            )
        }

        // 2b: Birakma aliskanliklari (sigara haric)
        if (habit.type == HabitType.BAD) {
            val isProtected = log != null && (
                log.status == HabitLogStatus.AVOIDED ||
                    log.status == HabitLogStatus.FULL ||
                    log.status == HabitLogStatus.TWO_MINUTE
                )
            if (isProtected) {
                val recovery = !isFirstDayOfHabit && !previousActiveDayDone
                return HabitDayScoreResult(
                    rawPoints = 10 + (if (recovery) 5 else 0),
                    identityVote = 1,
                    isDone = true,
                    recoveryBonusApplied = recovery
                )
            }
            val penalty = when {
                isFirstDayOfHabit -> 0
                previousActiveDayDone -> -5
                else -> -10
            }
            return HabitDayScoreResult(
                rawPoints = penalty,
                identityVote = 0,
                isDone = false,
                coachingMessage = MSG_QUIT_SLIP
            )
        }

        // 2a: Insa aliskanliklari (HabitType.GOOD)
        val target = habit.targetValue?.takeIf { it > 0.0 }
        val measured = log?.measuredValue
        val reachedFull = when {
            log == null || log.status == HabitLogStatus.SKIPPED -> false
            target != null && measured != null -> measured >= target
            else -> log.status == HabitLogStatus.FULL || log.status == HabitLogStatus.AVOIDED
        }
        if (reachedFull) {
            return HabitDayScoreResult(rawPoints = 10, identityVote = 1, isDone = true)
        }

        val reachedTwoMin = when {
            log == null || log.status == HabitLogStatus.SKIPPED -> false
            target != null && measured != null -> measured > 0.0 && measured < target
            else -> log.status == HabitLogStatus.TWO_MINUTE
        }
        if (reachedTwoMin) {
            return HabitDayScoreResult(rawPoints = 6, identityVote = 1, isDone = true)
        }

        // Hayir / 0 / gecmis gunde kayitsiz
        val penalty = when {
            isFirstDayOfHabit -> 0
            previousActiveDayDone -> 0 // Ilk kacirma: 0
            else -> -5 // Ust uste 2. gun ve sonrasi: -5
        }
        return HabitDayScoreResult(
            rawPoints = penalty,
            identityVote = 0,
            isDone = false,
            coachingMessage = MSG_BUILD_MISS
        )
    }

    /**
     * Bolum 3: Gunluk Puan (normalize) ve gunun basari yuzdesi.
     */
    fun computeNormalizedDailyScore(
        rawTotal: Int,
        activeHabitsCount: Int,
        awarenessInfo: AwarenessDayBonusInfo = AwarenessDayBonusInfo()
    ): Double {
        val normalizedBase = if (activeHabitsCount > 0) {
            ((rawTotal.toDouble() / (activeHabitsCount * 10.0)) * 100.0)
                .coerceIn(MIN_NORMALIZED_DAILY_SCORE, MAX_NORMALIZED_DAILY_SCORE)
        } else {
            0.0
        }
        return (normalizedBase + awarenessInfo.bonusPoints.toDouble()).coerceAtMost(MAX_DAILY_SCORE)
    }

    /**
     * Bolum 4, 5 ve 7 (Genel duzey): Gunluk puan serisi uzerinden Birikim, Tutarlilik,
     * Evre yukselmesi, 7 gunde bir dusme, 14 gun sonrasi %1/gun erime (%50 taban) ve 7 gunluk %50 onarim.
     */
    fun evaluateStageTimeline(
        dailyScores: List<Double>,
        includeLastDayForFailure: Boolean = true
    ): StageProgressionResult {
        if (dailyScores.isEmpty()) {
            val firstStage = stages.first()
            return StageProgressionResult(
                currentStage = firstStage,
                peakStage = firstStage,
                accumulationDays = 0.0,
                peakAccumulationDays = 0.0,
                consistencyPercentExact = 0.0,
                isEroding = false,
                erosionLostInPeriod = 0.0,
                repairProgressDays = 0,
                justCompletedRepair = false,
                lastRestoredAmount = 0.0,
                belowStageConsistencyDays = 0
            )
        }

        var currentStage = stages.first()
        var peakStage = stages.first()
        var accumulationDays = 0.0
        var peakAccumulationDays = 0.0
        var belowStageConsistencyDays = 0
        var erosionFailDays = 0
        var isEroding = false
        var erosionLostInPeriod = 0.0
        var repairSuccessStreak = 0
        var justCompletedRepair = false
        var lastRestoredAmount = 0.0
        var lastConsistency = 0.0

        val windowScores = ArrayList<Double>(dailyScores.size)

        dailyScores.forEachIndexed { index, score ->
            val isLastDay = index == dailyScores.lastIndex
            val evaluateFailureToday = !isLastDay || includeLastDayForFailure

            // 1. Birikim: sadece pozitif Gunluk Puan / 100 eklenir; negatif gun azaltmaz
            if (score > 0.0) {
                accumulationDays += score / 100.0
                if (accumulationDays > peakAccumulationDays) {
                    peakAccumulationDays = accumulationDays
                }
            }

            // 2. Son 28 gunun Gunluk Puan ortalamasi (0'in altinda 0 gosterilir)
            if (evaluateFailureToday || windowScores.isEmpty()) {
                windowScores.add(score)
            }
            val slice = if (windowScores.size <= CONSISTENCY_WINDOW_DAYS) {
                windowScores
            } else {
                windowScores.subList(windowScores.size - CONSISTENCY_WINDOW_DAYS, windowScores.size)
            }
            val consistency = if (slice.isEmpty()) 0.0 else slice.average().coerceAtLeast(0.0)
            lastConsistency = consistency

            // 3. Onarim takibi (erime basladiktan sonra 7 gun ust uste Tutarlilik sartinin ustunde Gunluk Puan)
            justCompletedRepair = false
            lastRestoredAmount = 0.0
            val repairThreshold = currentStage.minConsistencyPercent.coerceAtLeast(30).toDouble()
            if (isEroding) {
                if (score >= repairThreshold) {
                    repairSuccessStreak++
                    if (repairSuccessStreak >= REPAIR_TARGET_DAYS) {
                        val restored = erosionLostInPeriod * 0.5
                        accumulationDays += restored
                        if (accumulationDays > peakAccumulationDays) {
                            peakAccumulationDays = accumulationDays
                        }
                        isEroding = false
                        erosionLostInPeriod = 0.0
                        erosionFailDays = 0
                        repairSuccessStreak = 0
                        justCompletedRepair = true
                        lastRestoredAmount = restored
                    }
                } else if (evaluateFailureToday) {
                    repairSuccessStreak = 0
                }
            }

            // 4. Evre yukselmesi: iki sart birlikte saglandigi an evre acilir
            val qualified = highestQualifiedStage(accumulationDays, consistency)
            if (qualified.level > currentStage.level) {
                currentStage = qualified
                if (currentStage.level > peakStage.level) {
                    peakStage = currentStage
                }
                belowStageConsistencyDays = 0
            }

            // 5. Evre dusmesi & genel erime (gun henuz bitmediyse ve kayit yoksa bugunu ceza sayma)
            if (evaluateFailureToday) {
                val belowThreshold = currentStage.minConsistencyPercent > 0 &&
                    consistency < currentStage.minConsistencyPercent.toDouble()

                if (belowThreshold) {
                    belowStageConsistencyDays++
                    if (belowStageConsistencyDays >= STAGE_DEMOTION_DAYS && currentStage.level > 1) {
                        currentStage = stageForLevel(currentStage.level - 1)
                        belowStageConsistencyDays = 0
                    }
                } else {
                    belowStageConsistencyDays = 0
                }

                if (!isEroding) {
                    if (belowThreshold && peakAccumulationDays > 0.0) {
                        erosionFailDays++
                        if (erosionFailDays > EROSION_TRIGGER_DAYS) {
                            isEroding = true
                        }
                    } else {
                        erosionFailDays = 0
                    }
                }

                if (isEroding && score < repairThreshold && peakAccumulationDays > 0.0) {
                    val floor = peakAccumulationDays * EROSION_FLOOR_RATIO
                    val before = accumulationDays
                    val after = (accumulationDays * (1.0 - EROSION_DAILY_RATE)).coerceAtLeast(floor)
                    erosionLostInPeriod += (before - after)
                    accumulationDays = after
                }
            }
        }

        return StageProgressionResult(
            currentStage = currentStage,
            peakStage = peakStage,
            accumulationDays = accumulationDays,
            peakAccumulationDays = peakAccumulationDays,
            consistencyPercentExact = lastConsistency,
            isEroding = isEroding,
            erosionLostInPeriod = erosionLostInPeriod,
            repairProgressDays = repairSuccessStreak,
            justCompletedRepair = justCompletedRepair,
            lastRestoredAmount = lastRestoredAmount,
            belowStageConsistencyDays = belowStageConsistencyDays
        )
    }

    /**
     * Tum gecmis kayitlari uzerinden bastan deterministik hesaplama (Bolum 8).
     * Hicbir kaydi silmez veya degistirmez; yalnizca mevcut kayitlardan puanlari, birikimi,
     * tutarliligi, 7 Evreyi ve 4 Karakter Sutununu hesaplar.
     */
    fun evaluate(
        habits: List<HabitDashboardItem>,
        awarenessByDay: Map<Long, AwarenessDayBonusInfo> = emptyMap(),
        restDayEpochDays: Set<Long> = emptySet(),
        todayEpochDay: Long = LocalDayHelper.todayEpochDay()
    ): IdentityEvolutionSnapshot {
        val rawHabits = habits.map { it.habit }
        val logsByHabitId = habits.associate { it.habit.id to it.allLogs }
        return evaluateFromRawLogs(
            habits = rawHabits,
            logsByHabitId = logsByHabitId,
            dashboardItemsForPillars = habits,
            awarenessByDay = awarenessByDay,
            restDayEpochDays = restDayEpochDays,
            todayEpochDay = todayEpochDay
        )
    }

    /**
     * Ham HabitEntity + HabitLogEntity listeleriyle dogrudan tam gecmis hesaplamasi.
     * Unit/Kabul testleri ve repository entegrasyonu icin tek gercek kaynak.
     */
    fun evaluateFromRawLogs(
        habits: List<HabitEntity>,
        logsByHabitId: Map<Long, List<HabitLogEntity>>,
        dashboardItemsForPillars: List<HabitDashboardItem> = emptyList(),
        awarenessByDay: Map<Long, AwarenessDayBonusInfo> = emptyMap(),
        restDayEpochDays: Set<Long> = emptySet(),
        todayEpochDay: Long = LocalDayHelper.todayEpochDay()
    ): IdentityEvolutionSnapshot {
        val todayDow = LocalDayHelper.dayOfWeekIndexFromEpochDay(todayEpochDay)
        val weekStart = todayEpochDay - todayDow.toLong()
        val isTodayRestDay = restDayEpochDays.contains(todayEpochDay)
        val restDayUsedThisWeek = restDayEpochDays.any { it in weekStart..(weekStart + 6L) }

        val startDayByHabitId = habits.associate { habit ->
            habit.id to HabitMasteryEngine.effectiveStartEpochDay(habit, logsByHabitId[habit.id].orEmpty())
        }
        val logsByHabitAndDay = habits.associate { habit ->
            habit.id to logsByHabitId[habit.id].orEmpty().associateBy { it.dateEpochDay }
        }

        val earliestHabitDay = startDayByHabitId.values.minOrNull()
        val earliestAwarenessDay = awarenessByDay.keys.minOrNull()
        val firstDay = listOfNotNull(earliestHabitDay, earliestAwarenessDay)
            .minOrNull()
            ?.coerceAtMost(todayEpochDay)

        val dailyRecords = ArrayList<DailyIdentityScoreRecord>()

        if (firstDay != null && habits.isNotEmpty()) {
            // Her aliskanlik icin bir onceki aktif gun durumu & son kayitli sayisal deger
            val prevDoneByHabit = HashMap<Long, Boolean>()
            val prevOverLimitByHabit = HashMap<Long, Boolean>()
            val prevRecordedValByHabit = HashMap<Long, Double>()

            for (day in firstDay..todayEpochDay) {
                val activeHabitsToday = habits.filter { habit ->
                    val startDay = startDayByHabitId[habit.id] ?: todayEpochDay
                    if (day < startDay) return@filter false
                    val hasLog = logsByHabitAndDay[habit.id]?.containsKey(day) == true
                    habit.isScheduledOnEpochDay(day) || hasLog
                }

                if (activeHabitsToday.isEmpty()) continue

                val isDayInProgress = day == todayEpochDay
                var rawTotal = 0
                var completedCount = 0
                var positiveVotes = 0
                var hasAnyLogToday = false

                for (habit in activeHabitsToday) {
                    val startDay = startDayByHabitId[habit.id] ?: day
                    val log = logsByHabitAndDay[habit.id]?.get(day)
                    if (log != null) hasAnyLogToday = true

                    val isFirstDay = day == startDay
                    val prevDone = prevDoneByHabit[habit.id] ?: true
                    val prevOverLimit = prevOverLimitByHabit[habit.id] ?: false
                    val prevRecorded = prevRecordedValByHabit[habit.id]

                    val result = scoreHabitDay(
                        habit = habit,
                        log = log,
                        previousActiveDayDone = prevDone,
                        previousActiveDayOverLimit = prevOverLimit,
                        previousRecordedValue = prevRecorded,
                        isFirstDayOfHabit = isFirstDay,
                        isDayInProgress = isDayInProgress
                    )

                    rawTotal += result.rawPoints
                    if (result.isDone) completedCount++
                    positiveVotes += result.identityVote

                    // Gun tamamlandiysa veya bugun kayit girildiyse onceki gun durumunu guncelle
                    if (!isDayInProgress || log != null) {
                        prevDoneByHabit[habit.id] = result.isDone
                        prevOverLimitByHabit[habit.id] = result.isOverLimit
                        if (log?.measuredValue != null) {
                            prevRecordedValByHabit[habit.id] = log.measuredValue
                        }
                    }
                }

                val awarenessInfo = awarenessByDay[day] ?: AwarenessDayBonusInfo()
                if (awarenessInfo.hasEntry) hasAnyLogToday = true

                val normalizedBase = ((rawTotal.toDouble() / (activeHabitsToday.size * 10.0)) * 100.0)
                    .coerceIn(MIN_NORMALIZED_DAILY_SCORE, MAX_NORMALIZED_DAILY_SCORE)
                val dailyScore = (normalizedBase + awarenessInfo.bonusPoints.toDouble())
                    .coerceAtMost(MAX_DAILY_SCORE)
                val successPercent = ((completedCount.toDouble() / activeHabitsToday.size.toDouble()) * 100.0)
                    .roundToInt()
                    .coerceIn(0, 100)

                dailyRecords.add(
                    DailyIdentityScoreRecord(
                        epochDay = day,
                        activeHabitsCount = activeHabitsToday.size,
                        completedCount = completedCount,
                        rawTotal = rawTotal,
                        normalizedBaseScore = normalizedBase,
                        awarenessBonus = awarenessInfo.bonusPoints,
                        dailyScore = dailyScore,
                        dailySuccessPercent = successPercent,
                        positiveVotes = positiveVotes,
                        totalOpportunities = activeHabitsToday.size,
                        hasAnyLoggedAction = hasAnyLogToday
                    )
                )
            }
        }

        val todayRecord = dailyRecords.lastOrNull { it.epochDay == todayEpochDay }
        val includeTodayForFailure = todayRecord?.hasAnyLoggedAction == true || dailyRecords.size <= 1

        val progression = evaluateStageTimeline(
            dailyScores = dailyRecords.map { it.dailyScore },
            includeLastDayForFailure = includeTodayForFailure
        )

        // Son 28 gundeki kimlik oy orani (pozitif oy / toplam firsat)
        val recent28Records = dailyRecords.takeLast(CONSISTENCY_WINDOW_DAYS)
        val positiveVotes28 = recent28Records.sumOf { it.positiveVotes }
        val totalOpportunities28 = recent28Records.sumOf { it.totalOpportunities }
        val voteRatio28Percent = if (totalOpportunities28 > 0) {
            ((positiveVotes28.toDouble() / totalOpportunities28.toDouble()) * 100.0)
                .roundToInt()
                .coerceIn(0, 100)
        } else {
            0
        }
        val voteRatioMessage = when {
            totalOpportunities28 == 0 -> "İlk alışkanlık oyunla kimliğini oylamaya başla."
            voteRatio28Percent >= 50 -> "%$voteRatio28Percent: kimliğin oyların çoğunluğunu kazanıyor"
            else -> "%$voteRatio28Percent: bugün atacağın her adım çoğunluğu lehine çevirir"
        }

        val currentStage = progression.currentStage
        val nextStage = nextStageAfter(currentStage)
        val consistencyRounded = progression.consistencyPercentExact.roundToInt().coerceIn(0, 107)

        val accProgressToNext = if (nextStage == null || nextStage.minAccumulationDays <= 0) {
            1f
        } else {
            (progression.accumulationDays / nextStage.minAccumulationDays.toDouble())
                .toFloat()
                .coerceIn(0f, 1f)
        }
        val consProgressToNext = if (nextStage == null || nextStage.minConsistencyPercent <= 0) {
            1f
        } else {
            (progression.consistencyPercentExact / nextStage.minConsistencyPercent.toDouble())
                .toFloat()
                .coerceIn(0f, 1f)
        }
        val combinedStageProgress = if (nextStage == null) {
            1f
        } else {
            ((accProgressToNext + consProgressToNext) / 2f).coerceIn(0f, 1f)
        }

        val awarenessEntryDays = awarenessByDay.filterValues { it.hasEntry }.keys
        val pillars = computeFourPillars(dashboardItemsForPillars, awarenessEntryDays, todayEpochDay)
        val overallBalance = if (pillars.isEmpty()) 0 else pillars.map { it.percent }.average().roundToInt()
        val weakestPillar = pillars.minByOrNull { it.percent }
        val strongestPillar = pillars.maxByOrNull { it.percent }
        val imbalanceHint = if (
            weakestPillar != null &&
            strongestPillar != null &&
            strongestPillar.percent - weakestPillar.percent >= 28 &&
            strongestPillar.percent >= 45
        ) {
            "${strongestPillar.type.label} güçlü (%${strongestPillar.percent}), ancak ${weakestPillar.type.label} sütunu geride (%${weakestPillar.percent}). Bugün ${weakestPillar.type.label.lowercase(TR_LOCALE)} için 2 dakikalık bir adım ekle."
        } else {
            null
        }

        return IdentityEvolutionSnapshot(
            accumulationDays = progression.accumulationDays,
            peakAccumulationDays = progression.peakAccumulationDays,
            consistencyPercent = consistencyRounded,
            consistencyExact = progression.consistencyPercentExact,
            currentStage = currentStage,
            nextStage = nextStage,
            peakStage = progression.peakStage,
            isDemotedFromPeak = progression.peakStage.level > currentStage.level,
            stageProgress = combinedStageProgress,
            accumulationProgressToNext = accProgressToNext,
            consistencyProgressToNext = consProgressToNext,
            todayDailyScore = todayRecord?.dailyScore ?: 0.0,
            todayDailyScoreRounded = (todayRecord?.dailyScore ?: 0.0).roundToInt(),
            todaySuccessPercent = todayRecord?.dailySuccessPercent ?: 0,
            todayAwarenessBonus = todayRecord?.awarenessBonus ?: 0,
            positiveVotes28 = positiveVotes28,
            totalOpportunities28 = totalOpportunities28,
            voteRatio28Percent = voteRatio28Percent,
            voteRatioMessage = voteRatioMessage,
            isEroding = progression.isEroding,
            erosionLostInPeriod = progression.erosionLostInPeriod,
            repairProgressDays = progression.repairProgressDays,
            justCompletedRepair = progression.justCompletedRepair,
            isTodayRestDay = isTodayRestDay,
            restDayUsedThisWeek = restDayUsedThisWeek,
            pillars = pillars,
            overallBalancePercent = overallBalance,
            weakestPillar = weakestPillar,
            imbalanceHint = imbalanceHint,
            dailyRecords = dailyRecords
        )
    }

    /**
     * 4 Karakter Sutunu (Beden, Zihin, Cerceve, Istikrar) — aynen korunur.
     */
    private fun computeFourPillars(
        habits: List<HabitDashboardItem>,
        awarenessEntryEpochDays: Set<Long>,
        todayEpochDay: Long
    ): List<CharacterPillarScore> {
        val windowDays = (0L..13L).map { todayEpochDay - it }

        fun doneCountIn14(item: HabitDashboardItem): Int {
            val map = item.chainCells.associateBy { it.epochDay }
            return windowDays.count { day ->
                val s = map[day]?.state
                s == ChainCellState.COMPLETED_FULL ||
                    s == ChainCellState.COMPLETED_TWO_MIN ||
                    s == ChainCellState.AVOIDED
            }
        }

        val bodyHabits = habits.filter { classifyPillar(it) == CharacterPillarType.BODY }
        val mindHabits = habits.filter { classifyPillar(it) == CharacterPillarType.MIND }
        val frameHabits = habits.filter { classifyPillar(it) == CharacterPillarType.FRAME }

        fun averagePercentFor(list: List<HabitDashboardItem>): Int {
            if (list.isEmpty()) return 0
            val avg = list.map { (doneCountIn14(it) / 14.0) * 100.0 }.average()
            return avg.roundToInt().coerceIn(0, 100)
        }

        val bodyPercent = averagePercentFor(bodyHabits)
        val awarenessRecent14 = windowDays.count { awarenessEntryEpochDays.contains(it) }
        val mindHabitPct = averagePercentFor(mindHabits)
        val awarenessPct = ((awarenessRecent14 / 7.0) * 100.0).roundToInt().coerceIn(0, 100)
        val mindPercent = when {
            mindHabits.isNotEmpty() && awarenessRecent14 > 0 ->
                ((mindHabitPct * 0.72) + (awarenessPct * 0.28)).roundToInt().coerceIn(0, 100)
            mindHabits.isNotEmpty() -> mindHabitPct
            else -> awarenessPct
        }
        val framePercent = averagePercentFor(frameHabits)

        val activeDaysIn14 = windowDays.count { day ->
            habits.any { item ->
                val s = item.chainCells.firstOrNull { it.epochDay == day }?.state
                s == ChainCellState.COMPLETED_FULL ||
                    s == ChainCellState.COMPLETED_TWO_MIN ||
                    s == ChainCellState.AVOIDED
            } || awarenessEntryEpochDays.contains(day)
        }
        val stabilityPercent = ((activeDaysIn14 / 14.0) * 100.0).roundToInt().coerceIn(0, 100)

        return listOf(
            CharacterPillarScore(CharacterPillarType.BODY, bodyPercent, bodyHabits.size),
            CharacterPillarScore(CharacterPillarType.MIND, mindPercent, mindHabits.size),
            CharacterPillarScore(CharacterPillarType.FRAME, framePercent, frameHabits.size),
            CharacterPillarScore(CharacterPillarType.STABILITY, stabilityPercent, habits.size)
        )
    }

    private fun classifyPillar(item: HabitDashboardItem): CharacterPillarType {
        if (item.habit.type == HabitType.BAD) return CharacterPillarType.FRAME
        val text = buildString {
            append(item.habit.title)
            append(' ')
            append(item.habit.iconKey)
            append(' ')
            append(item.identity?.title.orEmpty())
        }.lowercase(TR_LOCALE)

        val bodyKeywords = listOf(
            "spor", "yürü", "yuru", "koşu", "kosu", "su ", "suy", "uyku", "yat", "uyan",
            "diş", "dis", "fırça", "firca", "beslen", "egzersiz", "fitness", "salon", "duş", "dus",
            "sağlık", "saglik", "beden", "sirkadiyen"
        )
        if (bodyKeywords.any { text.contains(it) }) return CharacterPillarType.BODY

        val mindKeywords = listOf(
            "kitap", "oku", "yaz", "günlük", "gunluk", "medit", "nefes", "odak", "çalış", "calis",
            "öğren", "ogren", "dil", "kod", "ders", "farkında", "farkinda", "zihin", "düşün", "dusun",
            "şükür", "sukur", "plan"
        )
        if (mindKeywords.any { text.contains(it) }) return CharacterPillarType.MIND

        return CharacterPillarType.STABILITY
    }
}
