package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.preferences.CardDesignStyle
import com.example.domain.model.AwarenessDayBonusInfo
import com.example.domain.model.HabitMasteryEngine
import com.example.domain.model.HabitMasteryTier
import com.example.domain.model.IdentityEvolutionEngine
import com.example.domain.model.LocalDayHelper
import com.example.ui.today.IdentityRankHeroCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Yeni Kimlik Gucu, 7 Evre ve 5 Aliskanlik Ustalik Kademesi sistemi icin
 * 11 zorunlu kabul testi + durum degisikligi yeniden hesaplama + UI dogrulamasi.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class IdentityAndMasteryScoringAcceptanceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun buildHabit(
        id: Long,
        title: String,
        createdEpochDay: Long,
        targetValue: Double? = null,
        targetUnit: String = ""
    ) = HabitEntity(
        id = id,
        title = title,
        type = HabitType.GOOD,
        targetValue = targetValue,
        targetUnit = targetUnit,
        createdAt = LocalDayHelper.epochDayToNoonMillis(createdEpochDay)
    )

    private fun quitHabit(
        id: Long,
        title: String,
        createdEpochDay: Long,
        targetValue: Double? = null,
        targetUnit: String = "",
        iconKey: String = ""
    ) = HabitEntity(
        id = id,
        title = title,
        type = HabitType.BAD,
        targetValue = targetValue,
        targetUnit = targetUnit,
        iconKey = iconKey,
        createdAt = LocalDayHelper.epochDayToNoonMillis(createdEpochDay)
    )

    private fun log(
        habitId: Long,
        day: Long,
        status: HabitLogStatus,
        measuredValue: Double? = null
    ) = HabitLogEntity(
        habitId = habitId,
        dateEpochDay = day,
        status = status,
        measuredValue = measuredValue,
        votesEarned = if (status == HabitLogStatus.SKIPPED) 0 else 1
    )

    // 1. Kitap: Pzt Evet, Sal Hayir, Car Hayir -> ham +10, 0, -5
    @Test
    fun `test 01 build habit Kitap Mon Yes Tue No Wed No gives raw +10, 0, -5`() {
        val start = 20_000L
        val kitap = buildHabit(id = 1L, title = "Kitap", createdEpochDay = start)

        val mon = IdentityEvolutionEngine.scoreHabitDay(
            habit = kitap,
            log = log(1L, start, HabitLogStatus.FULL),
            previousActiveDayDone = true,
            isFirstDayOfHabit = true
        )
        val tue = IdentityEvolutionEngine.scoreHabitDay(
            habit = kitap,
            log = log(1L, start + 1, HabitLogStatus.SKIPPED),
            previousActiveDayDone = mon.isDone,
            isFirstDayOfHabit = false
        )
        val wed = IdentityEvolutionEngine.scoreHabitDay(
            habit = kitap,
            log = log(1L, start + 2, HabitLogStatus.SKIPPED),
            previousActiveDayDone = tue.isDone,
            isFirstDayOfHabit = false
        )

        assertEquals(10, mon.rawPoints)
        assertEquals(1, mon.identityVote)
        assertEquals(0, tue.rawPoints)
        assertEquals(0, tue.identityVote)
        assertEquals(-5, wed.rawPoints)
        assertEquals(IdentityEvolutionEngine.MSG_BUILD_MISS, wed.coachingMessage)
    }

    // 2. MSP: Pzt Korundu, Sal Bozuldu, Car Bozuldu, Per Korundu -> ham +10, -5, -10, +15
    @Test
    fun `test 02 quit habit MSP Mon Protected Tue Broken Wed Broken Thu Protected gives +10, -5, -10, +15`() {
        val start = 20_000L
        val msp = quitHabit(id = 2L, title = "MSP", createdEpochDay = start)

        val mon = IdentityEvolutionEngine.scoreHabitDay(
            habit = msp,
            log = log(2L, start, HabitLogStatus.AVOIDED),
            previousActiveDayDone = true,
            isFirstDayOfHabit = true
        )
        val tue = IdentityEvolutionEngine.scoreHabitDay(
            habit = msp,
            log = log(2L, start + 1, HabitLogStatus.SKIPPED),
            previousActiveDayDone = mon.isDone,
            isFirstDayOfHabit = false
        )
        val wed = IdentityEvolutionEngine.scoreHabitDay(
            habit = msp,
            log = log(2L, start + 2, HabitLogStatus.SKIPPED),
            previousActiveDayDone = tue.isDone,
            isFirstDayOfHabit = false
        )
        val thu = IdentityEvolutionEngine.scoreHabitDay(
            habit = msp,
            log = log(2L, start + 3, HabitLogStatus.AVOIDED),
            previousActiveDayDone = wed.isDone,
            isFirstDayOfHabit = false
        )

        assertEquals(10, mon.rawPoints)
        assertEquals(-5, tue.rawPoints)
        assertEquals(IdentityEvolutionEngine.MSG_QUIT_SLIP, tue.coachingMessage)
        assertEquals(-10, wed.rawPoints)
        assertEquals(15, thu.rawPoints)
        assertTrue(thu.recoveryBonusApplied)
    }

    // 3. Sigara limit 20: dun 27, bugun 24 -> asim 4 -> -2, daha az +3 -> ham +1
    @Test
    fun `test 03 cigarette limit 20 yesterday 27 today 24 gives excess -2 plus progress +3 equals +1`() {
        val start = 20_000L
        val sigara = quitHabit(
            id = 3L,
            title = "Sigara",
            createdEpochDay = start,
            targetValue = 20.0,
            targetUnit = "adet",
            iconKey = "smoke_free"
        )

        val day1 = IdentityEvolutionEngine.scoreHabitDay(
            habit = sigara,
            log = log(3L, start + 1, HabitLogStatus.SKIPPED, measuredValue = 27.0),
            previousActiveDayDone = true,
            previousActiveDayOverLimit = false,
            previousRecordedValue = null,
            isFirstDayOfHabit = false
        )
        assertEquals(-4, day1.rawPoints) // 27 - 20 = 7 -> ceil(7/5)=2 -> -4

        val day2 = IdentityEvolutionEngine.scoreHabitDay(
            habit = sigara,
            log = log(3L, start + 2, HabitLogStatus.SKIPPED, measuredValue = 24.0),
            previousActiveDayDone = day1.isDone,
            previousActiveDayOverLimit = day1.isOverLimit,
            previousRecordedValue = 27.0,
            isFirstDayOfHabit = false
        )
        assertEquals(1, day2.rawPoints) // excess 4 -> -2, lower than 27 -> +3 => +1
        assertTrue(day2.progressBonusApplied)
    }

    // 4. Sigara limit 20: dun 24, bugun 18 -> +10 + Geri Donus +5 -> ham +15
    @Test
    fun `test 04 cigarette limit 20 yesterday 24 today 18 gives +10 plus recovery +5 equals +15`() {
        val start = 20_000L
        val sigara = quitHabit(
            id = 3L,
            title = "Sigara",
            createdEpochDay = start,
            targetValue = 20.0,
            targetUnit = "adet",
            iconKey = "smoke_free"
        )

        val todayRes = IdentityEvolutionEngine.scoreHabitDay(
            habit = sigara,
            log = log(3L, start + 2, HabitLogStatus.AVOIDED, measuredValue = 18.0),
            previousActiveDayDone = false,
            previousActiveDayOverLimit = true,
            previousRecordedValue = 24.0,
            isFirstDayOfHabit = false
        )

        assertEquals(15, todayRes.rawPoints)
        assertEquals(1, todayRes.identityVote)
        assertTrue(todayRes.recoveryBonusApplied)
    }

    // 5. 10 aktif aliskanlik: 7 Evet (+70), 2 ilk kacirma (0), 1 MSP ilk kayma (-5) -> Ham 65 -> Gunluk Puan 65; Farkindalik kaydi var -> 69
    @Test
    fun `test 05 ten active habits 7 yes 2 first miss 1 MSP first slip gives 65 and 69 with awareness`() {
        val yesterday = 20_000L
        val today = 20_001L
        val buildHabits = (1L..9L).map { buildHabit(id = it, title = "Alışkanlık $it", createdEpochDay = yesterday) }
        val msp = quitHabit(id = 10L, title = "MSP", createdEpochDay = yesterday)
        val allHabits = buildHabits + msp

        // Dun hepsi yapildi/korundu ki bugun ilk kacirma & ilk kayma olsun
        val logsByHabit = buildMap<Long, List<HabitLogEntity>> {
            for (h in buildHabits.take(7)) {
                put(h.id, listOf(log(h.id, yesterday, HabitLogStatus.FULL), log(h.id, today, HabitLogStatus.FULL)))
            }
            for (h in buildHabits.drop(7)) {
                put(h.id, listOf(log(h.id, yesterday, HabitLogStatus.FULL), log(h.id, today, HabitLogStatus.SKIPPED)))
            }
            put(msp.id, listOf(log(msp.id, yesterday, HabitLogStatus.AVOIDED), log(msp.id, today, HabitLogStatus.SKIPPED)))
        }

        val withoutAwareness = IdentityEvolutionEngine.evaluateFromRawLogs(
            habits = allHabits,
            logsByHabitId = logsByHabit,
            awarenessByDay = emptyMap(),
            todayEpochDay = today
        )
        assertEquals(65.0, withoutAwareness.todayDailyScore, 0.001)
        assertEquals(70, withoutAwareness.todaySuccessPercent)

        val withAwareness = IdentityEvolutionEngine.evaluateFromRawLogs(
            habits = allHabits,
            logsByHabitId = logsByHabit,
            awarenessByDay = mapOf(today to AwarenessDayBonusInfo(hasEntry = true, hasUrge = false)),
            todayEpochDay = today
        )
        assertEquals(69.0, withAwareness.todayDailyScore, 0.001)

        // Durtu kategorili farkindalik kaydi ek +3 daha verir (65 + 4 + 3 = 72)
        val withUrgeAwareness = IdentityEvolutionEngine.evaluateFromRawLogs(
            habits = allHabits,
            logsByHabitId = logsByHabit,
            awarenessByDay = mapOf(today to AwarenessDayBonusInfo(hasEntry = true, hasUrge = true)),
            todayEpochDay = today
        )
        assertEquals(72.0, withUrgeAwareness.todayDailyScore, 0.001)
    }

    // 6. 5 aliskanligin hepsi yapildi -> 100; 15 aliskanligin hepsi yapildi -> yine 100
    @Test
    fun `test 06 all 5 habits done equals 100 and all 15 habits done also equals 100`() {
        val today = 20_010L
        val five = (1L..5L).map { buildHabit(id = it, title = "H$it", createdEpochDay = today) }
        val fifteen = (1L..15L).map { buildHabit(id = it, title = "H$it", createdEpochDay = today) }

        val snap5 = IdentityEvolutionEngine.evaluateFromRawLogs(
            habits = five,
            logsByHabitId = five.associate { it.id to listOf(log(it.id, today, HabitLogStatus.FULL)) },
            todayEpochDay = today
        )
        val snap15 = IdentityEvolutionEngine.evaluateFromRawLogs(
            habits = fifteen,
            logsByHabitId = fifteen.associate { it.id to listOf(log(it.id, today, HabitLogStatus.FULL)) },
            todayEpochDay = today
        )

        assertEquals(100.0, snap5.todayDailyScore, 0.001)
        assertEquals(100.0, snap15.todayDailyScore, 0.001)
        assertEquals(100, snap5.todaySuccessPercent)
        assertEquals(100, snap15.todaySuccessPercent)
    }

    // 7. Kotu bir gunde Gunluk Puan -50'nin altina inmez
    @Test
    fun `test 07 worst possible day clamps Daily Score at -50`() {
        val start = 20_000L
        val badHabits = (1L..4L).map { quitHabit(id = it, title = "Bırakma $it", createdEpochDay = start) }
        val logsByHabit = badHabits.associate { h ->
            h.id to listOf(
                log(h.id, start, HabitLogStatus.SKIPPED),
                log(h.id, start + 1, HabitLogStatus.SKIPPED),
                log(h.id, start + 2, HabitLogStatus.SKIPPED)
            )
        }

        val snap = IdentityEvolutionEngine.evaluateFromRawLogs(
            habits = badHabits,
            logsByHabitId = logsByHabit,
            todayEpochDay = start + 2
        )
        // Raw = 4 * (-10) = -40 -> (-40 / 40) * 100 = -100 -> clamped to -50
        assertEquals(-50.0, snap.todayDailyScore, 0.001)
    }

    // 8. Bugun eklenen yeni aliskanlik bugun yapilmazsa ceza almaz ve dunku Gunluk Puan degismez
    @Test
    fun `test 08 habit added today and not done gets zero penalty and does not alter yesterday Daily Score`() {
        val yesterday = 20_020L
        val today = 20_021L
        val existingHabit = buildHabit(id = 1L, title = "Kitap", createdEpochDay = yesterday)
        val brandNewQuitHabit = quitHabit(id = 2L, title = "Şeker", createdEpochDay = today)

        val beforeAdding = IdentityEvolutionEngine.evaluateFromRawLogs(
            habits = listOf(existingHabit),
            logsByHabitId = mapOf(
                1L to listOf(
                    log(1L, yesterday, HabitLogStatus.FULL),
                    log(1L, today, HabitLogStatus.FULL)
                )
            ),
            todayEpochDay = today
        )

        val afterAdding = IdentityEvolutionEngine.evaluateFromRawLogs(
            habits = listOf(existingHabit, brandNewQuitHabit),
            logsByHabitId = mapOf(
                1L to listOf(
                    log(1L, yesterday, HabitLogStatus.FULL),
                    log(1L, today, HabitLogStatus.FULL)
                ),
                // Yeni aliskanlik bugun yapilmadi (kayitsiz veya SKIPPED) -> ceza yok (0)
                2L to listOf(log(2L, today, HabitLogStatus.SKIPPED))
            ),
            todayEpochDay = today
        )

        val yesterdayBefore = beforeAdding.dailyRecords.first { it.epochDay == yesterday }.dailyScore
        val yesterdayAfter = afterAdding.dailyRecords.first { it.epochDay == yesterday }.dailyScore
        assertEquals(100.0, yesterdayBefore, 0.001)
        assertEquals(yesterdayBefore, yesterdayAfter, 0.001)

        // Bugun: existing (+10) + brandNew (0, ceza yok) = +10 / (2 * 10) * 100 = 50.0 (ceza olsa 25 olurdu)
        assertEquals(50.0, afterAdding.todayDailyScore, 0.001)
    }

    // 9. Evre: Birikim 50, Tutarlilik %45 -> Evre III (IV icin Tutarlilik %50 gerekli); Tutarlilik 7 gun %40'in altinda kalirsa -> Evre II
    @Test
    fun `test 09 stage III with accumulation 50 and consistency 45 drops to stage II after 7 days below 40 percent`() {
        // 50 gunluk pozitif birikim + son 28 gun ortalamasi %45 olacak gunluk puan serisi olustur:
        // 112 gun boyunca her gun 45.0 puan -> Birikim = 112 * 0.45 = 50.4 gun, Tutarlilik her gun %45.0 (Evre IV %50 sartini asla gecmez)
        val initialDays = List(112) { 45.0 }
        val atStage3 = IdentityEvolutionEngine.evaluateStageTimeline(initialDays)

        assertTrue(atStage3.accumulationDays >= 50.0)
        assertEquals(45.0, atStage3.consistencyPercentExact, 0.01)
        assertEquals(3, atStage3.currentStage.level) // Evre III Gozlemci (IV icin %50 gerekli)
        assertEquals("Gözlemci", atStage3.currentStage.title)

        // Simdi tutarliligi %40'in altina dusur ve 7 gun ust uste %40'in altinda tut:
        // Onceki 28 gun 45.0 idi. 4 gun 0.0 ekleyince ortalama: (24*45)/28 = 38.57% (< 40% gun #1!)
        // Yani toplam 10 gun 0.0 eklersek: gun 4..10 = tam 7 gun ust uste %40'in altinda kalir!
        val withSixDaysBelow = IdentityEvolutionEngine.evaluateStageTimeline(initialDays + List(9) { 0.0 })
        assertEquals(3, withSixDaysBelow.currentStage.level) // 6. gun hala Evre III

        val withSevenDaysBelow = IdentityEvolutionEngine.evaluateStageTimeline(initialDays + List(10) { 0.0 })
        assertEquals(2, withSevenDaysBelow.currentStage.level) // 7. gun Evre II Uyanan'a duser!
        assertEquals("Uyanan", withSevenDaysBelow.currentStage.title)
        assertEquals(3, withSevenDaysBelow.peakStage.level) // Zirve kayitli kalir
    }

    // 10. Kademe: 40 yapilan gun, son 28 gunun %75'i -> Govde; 2 gun ust uste kacirma -> seri 0, kademe hala Govde (oran sarti saglaniyorsa)
    @Test
    fun `test 10 mastery 40 done days with 75 percent in last 28 stays Trunk even after 2 consecutive misses break streak`() {
        val start = 20_000L
        val habit = buildHabit(id = 11L, title = "Spor", createdEpochDay = start)
        // Toplam 47 gunluk tarih:
        // Gun 0..18 (19 gun): hepsi yapildi (19 yapilan gun)
        // Gun 19..46 (son 28 gun): 21 gun yapildi + 7 gun kacirildi (%75!), son 2 gun (45 ve 46) ust uste kacirma!
        // Toplam yapilan gun = 19 + 21 = 40 gun!
        val logs = mutableListOf<HabitLogEntity>()
        for (d in 0L..18L) {
            logs.add(log(11L, start + d, HabitLogStatus.FULL))
        }
        // Son 28 gun: offset 19..46 -> 5 daginik kacirma + son 2 gun (45, 46) ardisik kacirma = 7 kacirma, 21 yapilan (%75)
        val missedOffsets = setOf(20L, 24L, 28L, 32L, 36L, 45L, 46L)
        for (d in 19L..46L) {
            val status = if (d in missedOffsets) HabitLogStatus.SKIPPED else HabitLogStatus.FULL
            logs.add(log(11L, start + d, status))
        }

        val mastery = HabitMasteryEngine.evaluateHistory(
            habit = habit,
            logs = logs,
            todayEpochDay = start + 46L
        )

        assertEquals(40, mastery.accumulatedDaysRounded)
        assertEquals(75, mastery.recent28RatePercent)
        assertEquals(0, mastery.activeStreakDays) // 2 gun ust uste kacirma seriyi sifirlar
        assertEquals(HabitMasteryTier.TRUNK, mastery.tier) // Govde korunur!
        assertEquals("Gövde", mastery.tier.title)
        assertTrue(mastery.streakEncouragementMessage?.contains("Seri sıfırlandı ama 40 günlük emeğin duruyor") == true)
    }

    // 11. Sigara: 30 gun limit alti (Birikim 30) -> 60 gun limit ustu -> ilk 14 gun sabit, sonra gunde %1 erir ve 15'in altina inmez;
    // kademe her 7 gunde bir duserek Tohum'a iner -> ardindan 7 limit alti gun -> erime durur, kaybin yarisi geri eklenir
    @Test
    fun `test 11 cigarette 30 under limit then 60 over limit erodes after day 14 floors at 15 drops to Seed then 7 under limit repairs half`() {
        val start = 20_000L
        val sigara = quitHabit(
            id = 12L,
            title = "Sigara",
            createdEpochDay = start,
            targetValue = 20.0,
            targetUnit = "adet",
            iconKey = "smoke_free"
        )

        val logs = mutableListOf<HabitLogEntity>()
        // Gun 0..29 (30 gun): limit alti (15 adet)
        for (d in 0L..29L) {
            logs.add(log(12L, start + d, HabitLogStatus.AVOIDED, measuredValue = 15.0))
        }
        val day30 = HabitMasteryEngine.evaluateHistory(sigara, logs, todayEpochDay = start + 29L)
        assertEquals(30.0, day30.accumulatedDays, 0.001)
        assertEquals(HabitMasteryTier.TRUNK, day30.tier)

        // Gun 30..89 (60 gun): limit ustu (25 adet)
        for (d in 30L..89L) {
            logs.add(log(12L, start + d, HabitLogStatus.SKIPPED, measuredValue = 25.0))
        }

        // Ilk 14 limit ustu gun sonunda (Gun 43): birikim hala sabit 30.0!
        val after14Bad = HabitMasteryEngine.evaluateHistory(sigara, logs, todayEpochDay = start + 43L)
        assertEquals(30.0, after14Bad.accumulatedDays, 0.001)
        assertFalse(after14Bad.isEroding)

        // 15. limit ustu gun (Gun 44): erime baslar (-%1/gun -> 29.7)
        val after15Bad = HabitMasteryEngine.evaluateHistory(sigara, logs, todayEpochDay = start + 44L)
        assertTrue(after15Bad.isEroding)
        assertEquals(29.7, after15Bad.accumulatedDays, 0.001)
        assertEquals(IdentityEvolutionEngine.MSG_EROSION, after15Bad.erosionMessage)

        // 60. limit ustu gun (Gun 89): birikim erimis ama 15.0 tabaninin altina inmemis; kademe Tohum'a inmis
        val after60Bad = HabitMasteryEngine.evaluateHistory(sigara, logs, todayEpochDay = start + 89L)
        assertTrue(after60Bad.isEroding)
        assertTrue(after60Bad.accumulatedDays < 30.0)
        assertTrue(after60Bad.accumulatedDays >= 15.0)
        assertEquals(HabitMasteryTier.SEED, after60Bad.tier)
        assertEquals(HabitMasteryTier.TRUNK, after60Bad.peakTier)

        // Cok uzun sure (150 gun) limit ustu kalsa bile 15.0 tabaninin altina ASLA inmez
        val extendedLogs = logs.toMutableList()
        for (d in 90L..179L) {
            extendedLogs.add(log(12L, start + d, HabitLogStatus.SKIPPED, measuredValue = 25.0))
        }
        val floorCheck = HabitMasteryEngine.evaluateHistory(sigara, extendedLogs, todayEpochDay = start + 179L)
        assertEquals(15.0, floorCheck.accumulatedDays, 0.001)

        // 60 kotu gunun ardindan 7 limit alti gun (Gun 90..96): erime durur ve kaybin %50'si geri eklenir!
        val lostBeforeRepair = after60Bad.erosionLostInPeriod
        assertTrue(lostBeforeRepair > 0.0)

        for (d in 90L..96L) {
            logs.add(log(12L, start + d, HabitLogStatus.AVOIDED, measuredValue = 16.0))
        }
        val afterRepair = HabitMasteryEngine.evaluateHistory(sigara, logs, todayEpochDay = start + 96L)
        assertFalse(afterRepair.isEroding)
        assertTrue(afterRepair.justCompletedRepair)
        assertEquals(lostBeforeRepair * 0.5, afterRepair.lastRestoredAmount, 0.001)
        assertEquals(after60Bad.accumulatedDays + 7.0 + (lostBeforeRepair * 0.5), afterRepair.accumulatedDays, 0.01)
        assertEquals(IdentityEvolutionEngine.MSG_REPAIR_DONE, afterRepair.repairMessage)
    }

    // Bolum 8: Durum degisikligi ve bastan deterministik yeniden hesaplama (cift odul/ceza yok)
    @Test
    fun `section 8 changing a past log recalculates all downstream recovery bonuses cleanly without drift`() {
        val start = 20_000L
        val msp = quitHabit(id = 20L, title = "MSP", createdEpochDay = start)

        // Senaryo A: Gun 0 Korundu (+10), Gun 1 Bozuldu (-5), Gun 2 Korundu (+15 geri donus -> 100)
        val snapBroken = IdentityEvolutionEngine.evaluateFromRawLogs(
            habits = listOf(msp),
            logsByHabitId = mapOf(
                20L to listOf(
                    log(20L, start, HabitLogStatus.AVOIDED),
                    log(20L, start + 1, HabitLogStatus.SKIPPED),
                    log(20L, start + 2, HabitLogStatus.AVOIDED)
                )
            ),
            todayEpochDay = start + 2
        )
        assertEquals(-50.0, snapBroken.dailyRecords[1].dailyScore, 0.001)
        assertEquals(15, snapBroken.dailyRecords[2].rawTotal)

        // Kullanici Gun 1'i Bozuldu -> Korundu olarak duzeltirse: Gun 2'nin +5 geri donus bonusu otomatik kalkar (+10 olur)
        val snapFixed = IdentityEvolutionEngine.evaluateFromRawLogs(
            habits = listOf(msp),
            logsByHabitId = mapOf(
                20L to listOf(
                    log(20L, start, HabitLogStatus.AVOIDED),
                    log(20L, start + 1, HabitLogStatus.AVOIDED),
                    log(20L, start + 2, HabitLogStatus.AVOIDED)
                )
            ),
            todayEpochDay = start + 2
        )
        assertEquals(100.0, snapFixed.dailyRecords[1].dailyScore, 0.001)
        assertEquals(10, snapFixed.dailyRecords[2].rawTotal)
    }

    // UI Dogrulamasi: Kimlik Gucu kartinda Birikim ve Tutarlilik ayri ilerleme cubuklari & Kimlik Oy Orani gorunur
    @Test
    fun `IdentityRankHeroCard renders separate Birikim and Tutarlilik progress bars and vote ratio`() {
        val start = 20_000L
        val habit = buildHabit(id = 1L, title = "Kitap Oku", createdEpochDay = start)
        val logs = (0L..9L).map { d ->
            log(1L, start + d, if (d % 4L == 3L) HabitLogStatus.SKIPPED else HabitLogStatus.FULL)
        }
        val evolution = IdentityEvolutionEngine.evaluateFromRawLogs(
            habits = listOf(habit),
            logsByHabitId = mapOf(1L to logs),
            todayEpochDay = start + 9L
        )

        composeTestRule.setContent {
            MaterialTheme {
                IdentityRankHeroCard(
                    evolution = evolution,
                    completedToday = 1,
                    totalHabits = 1,
                    bestActiveStreak = 4,
                    monkModeStartEpochDay = 0L,
                    customNextReward = "",
                    cardStyle = CardDesignStyle.SOFT_ELEVATED,
                    isExpanded = true,
                    onToggleExpanded = {},
                    onOpenRoadmap = {}
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("rank_birikim_progress").assertIsDisplayed()
        composeTestRule.onNodeWithTag("rank_tutarlilik_progress").assertIsDisplayed()
        composeTestRule.onNodeWithTag("rank_vote_ratio_text").assertIsDisplayed()
        composeTestRule.onNodeWithText(evolution.accumulationProgressLabel).assertIsDisplayed()
        composeTestRule.onNodeWithText(evolution.consistencyProgressLabel).assertIsDisplayed()
        composeTestRule.onNodeWithText(evolution.voteRatioMessage).assertIsDisplayed()
    }
}
