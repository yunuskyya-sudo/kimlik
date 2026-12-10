package com.example.domain.model

import com.example.data.local.HabitType
import java.util.Locale
import kotlin.math.roundToInt

/**
 * 7 Evreli Kimlik Evrimi — Tepkisel Insandan Butunlesmis Insana.
 */
data class IdentityStageSpec(
    val level: Int,
    val romanNumeral: String,
    val title: String,
    val minPower: Int,
    val subtitle: String,
    val defaultReward: String
)

enum class CharacterPillarType(
    val label: String,
    val shortHint: String
) {
    BODY("Beden", "Spor, uyku, su ve sigara kontrolü"),
    MIND("Zihin", "Kitap, planlama, odak ve öğrenme"),
    FRAME("Çerçeve", "Farkındalık, dürtü ve ekran disiplini"),
    STABILITY("İstikrar", "Son 14 günde 2 kez üst üste kopmama")
}

data class CharacterPillarScore(
    val type: CharacterPillarType,
    val percent: Int,
    val activeCount: Int
)

enum class DecayState {
    ACTIVE_MOMENTUM,
    REST_DAY_SHIELD,
    TWO_MIN_SHIELD,
    GRACE_DAY_1,
    DECAYING
}

data class IdentityEvolutionSnapshot(
    val livePower: Int,
    val peakPower: Int,
    val historicalFoundation: Int,
    val totalDecayPenalty: Int,
    val currentStage: IdentityStageSpec,
    val nextStage: IdentityStageSpec?,
    val peakStage: IdentityStageSpec,
    val stageProgress: Float,
    val remainingToNext: Int,
    val decayState: DecayState,
    val consecutiveMissedDays: Int,
    val todayEarnedPower: Int,
    val todayDailyCap: Int,
    val todayCapReached: Boolean,
    val isTodayRestDay: Boolean,
    val restDayUsedThisWeek: Boolean,
    val retentionDaysInStage: Int,
    val retentionTargetDays: Int,
    val rewardUnlocked: Boolean,
    val pillars: List<CharacterPillarScore>,
    val overallBalancePercent: Int,
    val overloadWarning: String?,
    val imbalanceHint: String?,
    val totalVotes: Int
) {
    val isDemotedFromPeak: Boolean get() = currentStage.level < peakStage.level
}

object IdentityEvolutionEngine {

    const val DAILY_POWER_CAP = 45
    const val RETENTION_TARGET_DAYS = 7

    val stages: List<IdentityStageSpec> = listOf(
        IdentityStageSpec(
            level = 1,
            romanNumeral = "I",
            title = "Sürüklenen",
            minPower = 0,
            subtitle = "Dürtüler günü yönetiyor; ilk bilinçli kıvılcım başlıyor.",
            defaultReward = "İlk 7 günlük bilinçli ritim & küçük kutlama"
        ),
        IdentityStageSpec(
            level = 2,
            romanNumeral = "II",
            title = "Uyanan",
            minPower = 100,
            subtitle = "Tetikleyicilerini, akşam çöküşünü ve zaman kaçaklarını net gören.",
            defaultReward = "Seçtiğin 1 kaliteli kitap veya özel kahve ritüeli"
        ),
        IdentityStageSpec(
            level = 3,
            romanNumeral = "III",
            title = "Gözlemci",
            minPower = 250,
            subtitle = "Dürtü ile tepki arasına 10 saniyelik boşluk koyabilen zihin.",
            defaultReward = "Kaliteli 1 spor veya odak ekipmanı yatırımı"
        ),
        IdentityStageSpec(
            level = 4,
            romanNumeral = "IV",
            title = "Çerçeve Kuran",
            minPower = 450,
            subtitle = "Günlük bloklarını, uykusunu ve sınırlarını dış gürültüden koruyan.",
            defaultReward = "Suçluluksuz tam gün kaliteli dinlenme ve keyif günü"
        ),
        IdentityStageSpec(
            level = 5,
            romanNumeral = "V",
            title = "Sistem Mimarı",
            minPower = 700,
            subtitle = "İrade yerine çevre tasarımına ve %1 bileşik etkiye dayanan.",
            defaultReward = "Hafta sonu doğa/şehir kaçamağı veya hedeflediğin büyük alım"
        ),
        IdentityStageSpec(
            level = 6,
            romanNumeral = "VI",
            title = "Nasırlaşmış Zihin",
            minPower = 1000,
            subtitle = "Zor ve soğuk günlerde bile %40 kuralıyla devam eden dirençli karakter.",
            defaultReward = "Ustalık mühürü & hayat standardını yükselten özel yatırım"
        ),
        IdentityStageSpec(
            level = 7,
            romanNumeral = "VII",
            title = "Bütünleşmiş İnsan",
            minPower = 1400,
            subtitle = "Düşüncesi, sözü ve günlük eylemi tek çizgide birleşen krallık sahibi.",
            defaultReward = "Zirve unvanı & kalıcı öz-saygı sermayesi"
        )
    )

    fun stageForPower(power: Int): IdentityStageSpec =
        stages.lastOrNull { power >= it.minPower } ?: stages.first()

    fun nextStageAfter(stage: IdentityStageSpec): IdentityStageSpec? =
        stages.firstOrNull { it.level == stage.level + 1 }

    fun evaluate(
        habits: List<HabitDashboardItem>,
        totalVotes: Int,
        awarenessEntryEpochDays: Set<Long>,
        restDayEpochDays: Set<Long>,
        todayEpochDay: Long = LocalDayHelper.todayEpochDay()
    ): IdentityEvolutionSnapshot {
        // 1. Tarihsel temel sermaye (gecmis emegi korur ama 820 ustu canli istikrar gerektirir)
        val historicalFoundation = (totalVotes * 1.45).roundToInt().coerceIn(0, 820)

        // 2. Son 28 gunluk gunluk simule edilen canli guc + ustel asinma (Exponential Decay)
        val windowStart = todayEpochDay - 27L
        val fullDoneByDay = mutableMapOf<Long, Int>()
        val twoMinByDay = mutableMapOf<Long, Int>()

        habits.forEach { item ->
            item.chainCells.forEach { cell ->
                when (cell.state) {
                    ChainCellState.COMPLETED_FULL,
                    ChainCellState.AVOIDED -> fullDoneByDay[cell.epochDay] = (fullDoneByDay[cell.epochDay] ?: 0) + 1
                    ChainCellState.COMPLETED_TWO_MIN -> twoMinByDay[cell.epochDay] = (twoMinByDay[cell.epochDay] ?: 0) + 1
                    else -> Unit
                }
            }
        }

        var runningPower = historicalFoundation.toDouble()
        var peakPower = runningPower
        var consecutiveMissed = 0
        var totalDecayLoss = 0.0
        var todayEarned = 0
        var todayHadTwoMinOnly = false

        // Son 7 gundeki gun sonu guc degerlerini kalicilik (retention) kilidi icin sakla
        val last7DayPowers = mutableListOf<Int>()

        for (day in windowStart..todayEpochDay) {
            val fullCount = fullDoneByDay[day] ?: 0
            val twoMinCount = twoMinByDay[day] ?: 0
            val awarenessBonus = if (day in awarenessEntryEpochDays) 6 else 0
            val isRestDay = day in restDayEpochDays
            val hasAnyAction = (fullCount + twoMinCount) > 0 || awarenessBonus > 0

            if (isRestDay) {
                // Bilincli Sarj Gunu: Asinma yok, seri kopmaz
                consecutiveMissed = 0
                if (hasAnyAction) {
                    val gain = computeCappedDailyGain(fullCount, twoMinCount, awarenessBonus)
                    runningPower += gain
                    if (day == todayEpochDay) todayEarned = gain
                }
            } else if (hasAnyAction) {
                val wasReturningFromDip = consecutiveMissed >= 2
                consecutiveMissed = 0
                val rawGain = computeCappedDailyGain(fullCount, twoMinCount, awarenessBonus)
                // Geri donus ivmesi: kopustan sonra donen kullaniciya +%20 toparlanma bonusu
                val gain = if (wasReturningFromDip) {
                    (rawGain * 1.2).roundToInt().coerceAtMost(DAILY_POWER_CAP)
                } else {
                    rawGain
                }
                runningPower += gain
                if (day == todayEpochDay) {
                    todayEarned = gain
                    todayHadTwoMinOnly = (fullCount == 0 && twoMinCount > 0)
                }
            } else if (day < todayEpochDay && habits.isNotEmpty()) {
                // Gecmis bos gun: 1. gun tolerans kalkani, 2+ gunde ustel asinma
                consecutiveMissed += 1
                val decayRate = when (consecutiveMissed) {
                    1 -> 0.015 // 1. gun: "Asla Iki Kez Atlama" hafif uyari (-%1.5)
                    2 -> 0.05  // 2. gun: -%5
                    3 -> 0.08  // 3. gun: -%8
                    else -> 0.11 // 4+ gun: -%11/gun
                }
                val loss = (runningPower * decayRate).coerceAtLeast(if (consecutiveMissed == 1) 2.0 else 8.0)
                val clampedLoss = loss.coerceAtMost(runningPower)
                runningPower = (runningPower - clampedLoss).coerceAtLeast(0.0)
                totalDecayLoss += clampedLoss
            }

            if (runningPower > peakPower) {
                peakPower = runningPower
            }
            if (day >= todayEpochDay - 6L) {
                last7DayPowers.add(runningPower.roundToInt())
            }
        }

        val livePowerInt = runningPower.roundToInt().coerceAtLeast(0)
        val peakPowerInt = peakPower.roundToInt().coerceAtLeast(livePowerInt)
        val currentStage = stageForPower(livePowerInt)
        val nextStage = nextStageAfter(currentStage)
        val peakStage = stageForPower(peakPowerInt)

        val stageProgress = if (nextStage == null) {
            1f
        } else {
            val span = (nextStage.minPower - currentStage.minPower).coerceAtLeast(1)
            ((livePowerInt - currentStage.minPower).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        }
        val remainingToNext = if (nextStage != null) (nextStage.minPower - livePowerInt).coerceAtLeast(0) else 0

        val isTodayRestDay = todayEpochDay in restDayEpochDays
        val todayDow = LocalDayHelper.dayOfWeekIndexFromEpochDay(todayEpochDay)
        val weekStart = todayEpochDay - todayDow.toLong()
        val restDayUsedThisWeek = restDayEpochDays.any { it in weekStart..(weekStart + 6L) }

        val decayState = when {
            isTodayRestDay -> DecayState.REST_DAY_SHIELD
            todayHadTwoMinOnly -> DecayState.TWO_MIN_SHIELD
            todayEarned > 0 -> DecayState.ACTIVE_MOMENTUM
            consecutiveMissed >= 2 -> DecayState.DECAYING
            consecutiveMissed == 1 -> DecayState.GRACE_DAY_1
            else -> DecayState.ACTIVE_MOMENTUM
        }

        // 3. 7 Gun Kalicilik Kilidi: Son 7 gunde bu evrenin taban gucunu kac gun korudu?
        val retentionDays = last7DayPowers.count { it >= currentStage.minPower }
        val rewardUnlocked = currentStage.level >= 2 && retentionDays >= RETENTION_TARGET_DAYS

        // 4. 4 Sutunlu Karakter Dengesi (Son 14 gun bazli)
        val pillars = computeFourPillars(
            habits = habits,
            awarenessEntryEpochDays = awarenessEntryEpochDays,
            restDayEpochDays = restDayEpochDays,
            todayEpochDay = todayEpochDay
        )
        val overallBalance = pillars.map { it.percent }.average().roundToInt().coerceIn(0, 100)

        // 5. Anti-Takinti / Asiri Yuklenme ve Denge Uyarilari
        val overloadWarning = if (habits.size >= 8) {
            "Yüksek yük (${habits.size} aktif alışkanlık): Günlük puan tavanı ilk 5 çekirdek adımda dolar; aşırı takip yerine ana 3–5 alışkanlığı koru."
        } else null

        val activePillars = pillars.filter { it.type != CharacterPillarType.STABILITY && it.activeCount > 0 }
        val strongest = activePillars.maxByOrNull { it.percent }
        val weakest = activePillars.minByOrNull { it.percent }
        val imbalanceHint = if (strongest != null && weakest != null && strongest.type != weakest.type && (strongest.percent - weakest.percent) >= 38) {
            "${strongest.type.label} (%${strongest.percent}) çok güçlü; denge için bu hafta ${weakest.type.label} (%${weakest.percent}) sütununa 2 dk'lık hafif bir adım ekle."
        } else null

        return IdentityEvolutionSnapshot(
            livePower = livePowerInt,
            peakPower = peakPowerInt,
            historicalFoundation = historicalFoundation,
            totalDecayPenalty = totalDecayLoss.roundToInt(),
            currentStage = currentStage,
            nextStage = nextStage,
            peakStage = peakStage,
            stageProgress = stageProgress,
            remainingToNext = remainingToNext,
            decayState = decayState,
            consecutiveMissedDays = consecutiveMissed,
            todayEarnedPower = todayEarned,
            todayDailyCap = DAILY_POWER_CAP,
            todayCapReached = todayEarned >= DAILY_POWER_CAP,
            isTodayRestDay = isTodayRestDay,
            restDayUsedThisWeek = restDayUsedThisWeek,
            retentionDaysInStage = retentionDays,
            retentionTargetDays = RETENTION_TARGET_DAYS,
            rewardUnlocked = rewardUnlocked,
            pillars = pillars,
            overallBalancePercent = overallBalance,
            overloadWarning = overloadWarning,
            imbalanceHint = imbalanceHint,
            totalVotes = totalVotes
        )
    }

    /**
     * Azalan Verim (Diminishing Returns) + Gunluk Tavan:
     * Ilk 3 tam aliskanlik tam puan (+10), 4-5. aliskanliklar (+6), 6+ (+2) — tavan 45.
     * Amac: 20 kolay madde ekleyip yapay puan kasmayi ve takintiyi onlemek.
     */
    private fun computeCappedDailyGain(fullCount: Int, twoMinCount: Int, awarenessBonus: Int): Int {
        var points = 0
        for (i in 1..fullCount) {
            points += when {
                i <= 3 -> 10
                i <= 5 -> 6
                else -> 2
            }
        }
        val effectiveTwoMin = twoMinCount.coerceAtMost(3)
        points += effectiveTwoMin * 5
        points += awarenessBonus
        return points.coerceAtMost(DAILY_POWER_CAP)
    }

    private fun computeFourPillars(
        habits: List<HabitDashboardItem>,
        awarenessEntryEpochDays: Set<Long>,
        restDayEpochDays: Set<Long>,
        todayEpochDay: Long
    ): List<CharacterPillarScore> {
        val last14Start = todayEpochDay - 13L

        val bodyHabits = mutableListOf<HabitDashboardItem>()
        val mindHabits = mutableListOf<HabitDashboardItem>()
        val frameHabits = mutableListOf<HabitDashboardItem>()

        habits.forEach { item ->
            when (classifyHabitPillar(item)) {
                CharacterPillarType.BODY -> bodyHabits.add(item)
                CharacterPillarType.MIND -> mindHabits.add(item)
                CharacterPillarType.FRAME -> frameHabits.add(item)
                CharacterPillarType.STABILITY -> mindHabits.add(item)
            }
        }

        fun pillarPercent(group: List<HabitDashboardItem>): Int {
            if (group.isEmpty()) return 0
            val rates = group.map { item ->
                val cells14 = item.chainCells.filter { it.epochDay in last14Start..todayEpochDay }
                val doneWeight = cells14.sumOf { cell ->
                    when (cell.state) {
                        ChainCellState.COMPLETED_FULL,
                        ChainCellState.AVOIDED -> 1.0
                        ChainCellState.COMPLETED_TWO_MIN -> 0.65
                        else -> 0.0
                    }
                }
                val expected14 = (item.habit.frequencyPerWeek.coerceIn(1, 7) * 2.0).coerceAtLeast(2.0)
                ((doneWeight / expected14) * 100.0).coerceIn(0.0, 100.0)
            }
            return rates.average().roundToInt().coerceIn(0, 100)
        }

        val bodyPct = pillarPercent(bodyHabits)
        val mindPct = pillarPercent(mindHabits)

        // Cerceve sutunu: Cerceve aliskanliklari + son 14 gundeki Farkindalik kayitlari
        val recentAwarenessDays = awarenessEntryEpochDays.count { it in last14Start..todayEpochDay }
        val awarenessScore = ((recentAwarenessDays / 5.0) * 100.0).roundToInt().coerceIn(0, 100)
        val frameBasePct = pillarPercent(frameHabits)
        val framePct = when {
            frameHabits.isNotEmpty() && recentAwarenessDays > 0 -> ((frameBasePct * 0.65) + (awarenessScore * 0.35)).roundToInt()
            frameHabits.isNotEmpty() -> frameBasePct
            else -> awarenessScore
        }.coerceIn(0, 100)

        // Istikrar sutunu: Son 14 gunde 2 gun ust uste tamamen kopmama + aktif gun orani
        var activeDays14 = 0
        var doubleMissCount = 0
        var prevMissed = false
        for (day in last14Start..todayEpochDay) {
            val anyDone = habits.any { item ->
                item.chainCells.any {
                    it.epochDay == day && (
                        it.state == ChainCellState.COMPLETED_FULL ||
                            it.state == ChainCellState.AVOIDED ||
                            it.state == ChainCellState.COMPLETED_TWO_MIN
                        )
                }
            } || (day in awarenessEntryEpochDays) || (day in restDayEpochDays)

            if (anyDone) {
                activeDays14 += 1
                prevMissed = false
            } else if (day < todayEpochDay) {
                if (prevMissed) doubleMissCount += 1
                prevMissed = true
            }
        }
        val rawActivePct = ((activeDays14.toDouble() / 14.0) * 100.0).roundToInt()
        val stabilityPct = (rawActivePct - (doubleMissCount * 10)).coerceIn(0, 100)

        return listOf(
            CharacterPillarScore(CharacterPillarType.BODY, bodyPct, bodyHabits.size),
            CharacterPillarScore(CharacterPillarType.MIND, mindPct, mindHabits.size),
            CharacterPillarScore(CharacterPillarType.FRAME, framePct, frameHabits.size + if (recentAwarenessDays > 0) 1 else 0),
            CharacterPillarScore(CharacterPillarType.STABILITY, stabilityPct, habits.size)
        )
    }

    private fun classifyHabitPillar(item: HabitDashboardItem): CharacterPillarType {
        val text = "${item.habit.title} ${item.identity?.title.orEmpty()}".lowercase(Locale("tr", "TR"))
        val icon = item.habit.iconKey.lowercase(Locale.US)

        return when {
            icon in setOf("fitness", "walk", "sleep", "water", "heart", "smoke_free") ||
                text.contains("spor") || text.contains("yürüy") || text.contains("koş") ||
                text.contains("uyku") || text.contains("yat") || text.contains("sigara") ||
                text.contains("su ") || text.contains("su iç") || text.contains("antrenman") ||
                text.contains("duş") || text.contains("beslen") -> CharacterPillarType.BODY

            item.habit.type == HabitType.BAD ||
                icon in setOf("mind", "shield", "phone_off", "timer") ||
                text.contains("meditasyon") || text.contains("nefes") || text.contains("farkındalık") ||
                text.contains("ekran") || text.contains("telefon") || text.contains("sosyal") ||
                text.contains("oyun") || text.contains("dürtü") || text.contains("pmo") ||
                text.contains("rahip") -> CharacterPillarType.FRAME

            else -> CharacterPillarType.MIND
        }
    }
}
