package com.example.domain.model

import kotlin.math.ceil
import kotlin.math.roundToInt

enum class StageTransitionOutcome {
    NONE,
    CELEBRATE_FIRST_TIME,
    COMEBACK_BANNER
}

data class NextStageForecast(
    val nextStage: IdentityStageSpec?,
    val recent7DayAvgScore: Double,
    val estimatedDaysRemaining: Int?,
    val isOverMaxHorizon: Boolean = false,
    val habitsNeededToShortenByOneDay: Int? = null,
    val remainingUnloggedHabitsToday: Int = 0
) {
    val etaHeadline: String
        get() = when {
            nextStage == null -> "Zirve kimlik evresindesin"
            recent7DayAvgScore <= 0.0 -> "Bugün bir adımla başla"
            estimatedDaysRemaining != null -> "Tahmini $estimatedDaysRemaining gün kaldı"
            isOverMaxHorizon -> "Mevcut ritimle 60+ gün"
            else -> "Bugün bir adımla başla"
        }

    val actionableSuggestionText: String?
        get() = habitsNeededToShortenByOneDay?.let { count ->
            "Bugün $count alışkanlık daha yaparsan 1 gün kısalır"
        }
}

/**
 * Yalnizca IdentityEvolutionSnapshot ve IdentityEvolutionEngine.evaluateStageTimeline
 * ciktilarini okuyarak gelecege yonelik kalan gun tahmini, +1 gun kisaltma onerisi
 * ve evre gecis kutlama kararlarini hesaplar. Puanlama mantigina dokunmaz.
 */
object MotivationProjectionEngine {

    const val MAX_FORECAST_DAYS = 60

    fun evaluateStageTransition(
        currentStageLevel: Int,
        lastKnownStageLevel: Int,
        celebratedStageLevels: Set<Int>,
        celebrationsEnabled: Boolean
    ): StageTransitionOutcome {
        if (!celebrationsEnabled) return StageTransitionOutcome.NONE
        if (lastKnownStageLevel <= 0) {
            // Ilk kurulumda 1. evre kutlanmaz; ancak kullanici mevcut gecmisiyle
            // 2+ evredeyse ve henuz kutlanmadiysa yalnizca yeni yukselislerde gosterilir.
            return StageTransitionOutcome.NONE
        }
        if (currentStageLevel <= lastKnownStageLevel) {
            return StageTransitionOutcome.NONE
        }
        return if (currentStageLevel !in celebratedStageLevels) {
            StageTransitionOutcome.CELEBRATE_FIRST_TIME
        } else {
            StageTransitionOutcome.COMEBACK_BANNER
        }
    }

    /**
     * Son 7 gunun ortalama Gunluk Puani ile evaluateStageTimeline'i gelecege (en fazla 60 gun)
     * gun gun uzatarak bir sonraki evreye ulasilan ilk gunu hesaplar.
     */
    fun estimateDaysToNextStage(
        evolution: IdentityEvolutionSnapshot,
        remainingUnloggedHabitsToday: Int = 0,
        maxDays: Int = MAX_FORECAST_DAYS
    ): NextStageForecast {
        val nextStage = evolution.nextStage
            ?: return NextStageForecast(
                nextStage = null,
                recent7DayAvgScore = 0.0,
                estimatedDaysRemaining = null,
                remainingUnloggedHabitsToday = remainingUnloggedHabitsToday
            )

        val historyScores = evolution.dailyRecords.map { it.dailyScore }
        val completedRecords = evolution.dailyRecords.filterIndexed { idx, rec ->
            idx < evolution.dailyRecords.lastIndex || rec.hasAnyLoggedAction
        }
        val last7 = completedRecords.takeLast(7).map { it.dailyScore }
        val avg7 = if (last7.isEmpty()) 0.0 else last7.average()

        if (avg7 <= 0.0) {
            return NextStageForecast(
                nextStage = nextStage,
                recent7DayAvgScore = avg7,
                estimatedDaysRemaining = null,
                isOverMaxHorizon = false,
                habitsNeededToShortenByOneDay = null,
                remainingUnloggedHabitsToday = remainingUnloggedHabitsToday
            )
        }

        val todayHasLog = evolution.dailyRecords.lastOrNull()?.hasAnyLoggedAction == true
        val baseDays = simulateDaysToTargetStage(
            historicalDailyScores = historyScores,
            projectedDailyScore = avg7,
            targetStageLevel = nextStage.level,
            includeLastDayForFailure = todayHasLog,
            maxDays = maxDays
        )

        val shortenCount = computeHabitsNeededToShortenByOneDay(
            evolution = evolution,
            baseHistoryScores = historyScores,
            projectedDailyScore = avg7,
            targetStageLevel = nextStage.level,
            baseEstimatedDays = baseDays,
            remainingUnloggedHabitsToday = remainingUnloggedHabitsToday,
            maxDays = maxDays
        )

        return NextStageForecast(
            nextStage = nextStage,
            recent7DayAvgScore = avg7,
            estimatedDaysRemaining = baseDays,
            isOverMaxHorizon = baseDays == null,
            habitsNeededToShortenByOneDay = shortenCount,
            remainingUnloggedHabitsToday = remainingUnloggedHabitsToday
        )
    }

    /**
     * Saf test ve dogrudan projeksiyon yardimcisi:
     * Mevcut gecmis puan serisini [projectedDailyScore] ile gun gun uzatarak
     * [targetStageLevel] evresine ulasilan ilk gunu (1..maxDays) dondurur.
     */
    fun simulateDaysToTargetStage(
        historicalDailyScores: List<Double>,
        projectedDailyScore: Double,
        targetStageLevel: Int,
        includeLastDayForFailure: Boolean = true,
        maxDays: Int = MAX_FORECAST_DAYS
    ): Int? {
        if (projectedDailyScore <= 0.0) return null
        val simulated = ArrayList<Double>(historicalDailyScores.size + maxDays)
        simulated.addAll(historicalDailyScores)

        for (dayAhead in 1..maxDays) {
            simulated.add(projectedDailyScore)
            val result = IdentityEvolutionEngine.evaluateStageTimeline(
                dailyScores = simulated,
                includeLastDayForFailure = if (dayAhead == 1 && !includeLastDayForFailure) true else true
            )
            if (result.currentStage.level >= targetStageLevel) {
                return dayAhead
            }
        }
        return null
    }

    /**
     * Bilinen (Birikim, son 7 gun ortalamasi, hedef evre) parametrelerinden sentetik gecmisle
     * evaluateStageTimeline tabanli kalan gun tahmini yapar (ozellikle saf birim/kabul testleri icin).
     */
    fun estimateDaysFromAccumulationAndAverage(
        currentAccumulationDays: Double,
        recent7DayAvgScore: Double,
        targetStageLevel: Int,
        maxDays: Int = MAX_FORECAST_DAYS
    ): Int? {
        if (recent7DayAvgScore <= 0.0) return null
        val fullDays = kotlin.math.floor((currentAccumulationDays * 100.0) / recent7DayAvgScore).toInt().coerceAtLeast(0)
        val remainderScore = (currentAccumulationDays * 100.0) - (fullDays * recent7DayAvgScore)
        val seedHistory = buildList {
            repeat(fullDays) { add(recent7DayAvgScore) }
            if (remainderScore > 0.0001) add(remainderScore)
        }
        return simulateDaysToTargetStage(
            historicalDailyScores = seedHistory,
            projectedDailyScore = recent7DayAvgScore,
            targetStageLevel = targetStageLevel,
            includeLastDayForFailure = true,
            maxDays = maxDays
        )
    }

    private fun computeHabitsNeededToShortenByOneDay(
        evolution: IdentityEvolutionSnapshot,
        baseHistoryScores: List<Double>,
        projectedDailyScore: Double,
        targetStageLevel: Int,
        baseEstimatedDays: Int?,
        remainingUnloggedHabitsToday: Int,
        maxDays: Int
    ): Int? {
        if (remainingUnloggedHabitsToday <= 0) return null
        val todayRecord = evolution.dailyRecords.lastOrNull() ?: return null
        val activeCount = todayRecord.activeHabitsCount
        if (activeCount <= 0) return null

        val baselineCompare = baseEstimatedDays ?: (maxDays + 1)

        for (extraHabits in 1..remainingUnloggedHabitsToday) {
            val boostedRaw = todayRecord.rawTotal + (extraHabits * 10)
            val boostedNormalized = ((boostedRaw.toDouble() / (activeCount * 10.0)) * 100.0)
                .coerceIn(
                    IdentityEvolutionEngine.MIN_NORMALIZED_DAILY_SCORE,
                    IdentityEvolutionEngine.MAX_NORMALIZED_DAILY_SCORE
                )
            val boostedTodayScore = (boostedNormalized + todayRecord.awarenessBonus.toDouble())
                .coerceAtMost(IdentityEvolutionEngine.MAX_DAILY_SCORE)

            val modifiedHistory = if (baseHistoryScores.isNotEmpty()) {
                baseHistoryScores.dropLast(1) + boostedTodayScore
            } else {
                listOf(boostedTodayScore)
            }
            val newDays = simulateDaysToTargetStage(
                historicalDailyScores = modifiedHistory,
                projectedDailyScore = projectedDailyScore,
                targetStageLevel = targetStageLevel,
                includeLastDayForFailure = true,
                maxDays = maxDays
            )
            if (newDays != null && newDays < baselineCompare) {
                return extraHabits
            }
        }
        return null
    }
}

data class WeeklySummaryData(
    val last7Days: List<DailyIdentityScoreRecord>,
    val averageScore: Int,
    val bestDay: DailyIdentityScoreRecord?,
    val totalVotesThisWeek: Int,
    val totalCompletionsThisWeek: Int,
    val weakestPillar: CharacterPillarScore?,
    val nextWeekSuggestion: String
)

object WeeklySummaryBuilder {
    fun build(evolution: IdentityEvolutionSnapshot): WeeklySummaryData {
        val last7 = evolution.dailyRecords.takeLast(7)
        val avg = if (last7.isEmpty()) 0 else last7.map { it.dailyScore }.average().roundToInt().coerceAtLeast(0)
        val best = last7.maxByOrNull { it.dailyScore }
        val votes = last7.sumOf { it.positiveVotes }
        val completions = last7.sumOf { it.completedCount }
        val weakest = evolution.pillars.minByOrNull { it.percent }
        val suggestion = when (weakest?.type) {
            CharacterPillarType.BODY ->
                "Gelecek hafta tek odak: Beden sütununu (%${weakest.percent}) güçlendirmek için güne 2 dakikalık fiziksel bir adımla başla."
            CharacterPillarType.MIND ->
                "Gelecek hafta tek odak: Zihin sütununu (%${weakest.percent}) beslemek için her gün en az bir kısa okuma veya farkındalık kaydı bırak."
            CharacterPillarType.FRAME ->
                "Gelecek hafta tek odak: Çerçeve sütununu (%${weakest.percent}) korumak için akşam zor anlarda 10 saniye durup tek sınırını koru."
            CharacterPillarType.STABILITY ->
                "Gelecek hafta tek odak: İstikrar sütununu (%${weakest.percent}) büyütmek için asla iki gün üst üste atlamadan 2 dakikalık adımı koru."
            null ->
                "Gelecek hafta tek odak: Her gün tek bir küçük adımla kimliğine oy ver."
        }
        return WeeklySummaryData(
            last7Days = last7,
            averageScore = avg,
            bestDay = best,
            totalVotesThisWeek = votes,
            totalCompletionsThisWeek = completions,
            weakestPillar = weakest,
            nextWeekSuggestion = suggestion
        )
    }
}
