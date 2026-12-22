package com.example

import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.domain.model.AwarenessDayBonusInfo
import com.example.domain.model.HabitMasteryEngine
import com.example.domain.model.IdentityEvolutionEngine
import com.example.domain.model.LocalDayHelper
import java.util.Locale

/**
 * Puanlama motorlarinin bugunku davranisini sabitleyen, tamamen belirlenimci senaryolar.
 * Ciktilari src/test/resources/golden/scoring.txt ile satir satir karsilastirilir.
 */
object ScoringGoldenScenarios {

    private const val START = 20_000L

    /** Kotlin surumunden bagimsiz, sabit sayi ureteci. */
    private class Lcg(private var state: Long) {
        fun percent(): Int {
            state = (state * 1_103_515_245L + 12_345L) and 0x7fffffffL
            return ((state shr 8) % 100L).toInt()
        }
    }

    private fun habit(
        id: Long,
        type: HabitType,
        target: Double? = null,
        mask: Int = HabitEntity.ALL_DAYS_MASK,
        startOffset: Long = 0L,
        pause: LongRange? = null
    ) = HabitEntity(
        id = id,
        title = "H$id",
        type = type,
        targetValue = target,
        activeDaysMask = mask,
        createdAt = LocalDayHelper.epochDayToNoonMillis(START + startOffset),
        pauseStartEpochDay = pause?.first?.plus(START),
        pauseEndEpochDay = pause?.last?.plus(START)
    )

    private val habits = listOf(
        habit(1, HabitType.GOOD),
        habit(2, HabitType.GOOD, target = 30.0),
        habit(3, HabitType.BAD),
        habit(4, HabitType.BAD, target = 15.0),
        habit(5, HabitType.GOOD, mask = HabitEntity.WEEKDAYS_MASK, startOffset = 40),
        habit(6, HabitType.GOOD, startOffset = 10, pause = 100L..120L)
    )

    /** [rate] gun numarasina gore yapma olasiligi (0..100). */
    private fun logs(habit: HabitEntity, days: Int, seed: Long, rate: (Int) -> Int): List<HabitLogEntity> {
        val rnd = Lcg(seed)
        return (0 until days).mapNotNull { d ->
            val roll = rnd.percent()
            val shape = rnd.percent()
            val done = roll < rate(d)
            // Kacirilan gunlerin bir kismi "Hayir", bir kismi kayitsiz gecer
            if (!done && shape < 40) return@mapNotNull null
            val status = when {
                !done -> HabitLogStatus.SKIPPED
                habit.type == HabitType.BAD -> HabitLogStatus.AVOIDED
                shape < 25 -> HabitLogStatus.TWO_MINUTE
                else -> HabitLogStatus.FULL
            }
            val measured = habit.targetValue?.takeIf { shape % 5 != 0 }?.let { target ->
                when {
                    habit.type == HabitType.BAD && done -> (shape % (target.toInt() + 1)).toDouble()
                    habit.type == HabitType.BAD -> target + 1 + shape % 30
                    !done -> 0.0
                    status == HabitLogStatus.TWO_MINUTE -> target / 2
                    else -> target + shape % 10
                }
            }
            HabitLogEntity(
                habitId = habit.id,
                dateEpochDay = START + d,
                status = status,
                measuredValue = measured,
                completedAt = 0L
            )
        }
    }

    private val profiles: List<Pair<String, (Int) -> Int>> = listOf(
        "duzenli" to { _ -> 92 },
        "orta" to { _ -> 62 },
        "dusuk" to { _ -> 25 },
        "birakip-donen" to { d -> if (d in 90..150) 3 else 90 },
        "yavas-yukselen" to { d -> (20 + d / 3).coerceAtMost(98) }
    )

    private fun f(v: Double) = String.format(Locale.US, "%.6f", v)

    fun render(): List<String> = buildList {
        for ((name, rate) in profiles) {
            for (days in listOf(1, 3, 7, 14, 28, 66, 120, 200, 365)) {
                val today = START + days - 1
                val logsById = habits.associate { h -> h.id to logs(h, days, seed = 97L * h.id + name.length, rate = rate) }
                for (h in habits) {
                    val m = HabitMasteryEngine.evaluateHistory(h, logsById.getValue(h.id), today)
                    add(
                        "ustalik|$name|$days|h${h.id}|${m.tier}|${m.peakTier}|${f(m.accumulatedDays)}|" +
                            "${f(m.peakAccumulatedDays)}|${m.recent14RatePercent}|${m.recent28RatePercent}|" +
                            "${m.activeStreakDays}|${m.bestStreakDays}|${m.previousBestStreakDays}|" +
                            "${f(m.progressToNext.toDouble())}|${m.daysToNextTier}|${m.isEroding}|" +
                            "${f(m.erosionLostInPeriod)}|${m.repairProgressDays}|${m.justCompletedRepair}|${m.justBrokeStreak}"
                    )
                }
                val awareness = (0 until days step 6).associate { d ->
                    (START + d) to AwarenessDayBonusInfo(hasEntry = true, hasUrge = d % 4 == 0)
                }
                val e = IdentityEvolutionEngine.evaluateFromRawLogs(
                    habits = habits,
                    logsByHabitId = logsById,
                    awarenessByDay = awareness,
                    todayEpochDay = today
                )
                add(
                    "kimlik|$name|$days|${e.currentStage.level}|${e.peakStage.level}|${f(e.accumulationDays)}|" +
                        "${f(e.peakAccumulationDays)}|${f(e.consistencyExact)}|${f(e.todayDailyScore)}|" +
                        "${e.todaySuccessPercent}|${e.positiveVotes28}/${e.totalOpportunities28}|" +
                        "${f(e.stageProgress.toDouble())}|${e.isEroding}|${f(e.erosionLostInPeriod)}|" +
                        "${e.repairProgressDays}|${f(e.dailyRecords.sumOf { it.dailyScore })}|" +
                        "${e.dailyRecords.sumOf { it.rawTotal }}"
                )
            }
        }
    }
}
