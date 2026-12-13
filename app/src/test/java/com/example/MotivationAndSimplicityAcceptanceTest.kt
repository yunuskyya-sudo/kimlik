package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.preferences.UserPreferencesStore
import com.example.domain.model.IdentityEvolutionEngine
import com.example.domain.model.MotivationProjectionEngine
import com.example.domain.model.StageTransitionOutcome
import com.example.notification.EthicalNotificationPolicy
import com.example.ui.motivation.StageCelebrationOverlay
import com.example.ui.motivation.StageShareCardGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Motivasyon ve Sadelik Katmani Kabul Testleri (a, b, c, d):
 * a) Uyanan'dan Gozlemci'ye gecen gun kutlama bir kez gorunur; uygulama yeniden acilinca tekrar gorunmez.
 * b) Son 7 gun ortalamasi 70, Birikim 12, esik 21 -> kalan gun tahmini 21'e ulasilan ilk gun olarak gosterilir.
 * c) Tum aliskanliklar isaretliyken aksam hatirlatmasi gonderilmez.
 * d) Paylasim gorselinde hicbir aliskanlik adi yer almaz.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MotivationAndSimplicityAcceptanceTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `a - Uyanan to Gozlemci celebration shows once and does not reappear after app restart`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefsStore = UserPreferencesStore(context)

        // Baslangicta kullanici Evre 2 (Uyanan) seviyesinde
        prefsStore.setLastKnownStageLevel(2)
        prefsStore.setCelebrationsEnabled(true)
        val initialPrefs = prefsStore.preferencesFlow.first()

        // Evre 2 (Uyanan) -> Evre 3 (Gozlemci) gecisi
        val firstOutcome = MotivationProjectionEngine.evaluateStageTransition(
            currentStageLevel = 3,
            lastKnownStageLevel = initialPrefs.lastKnownStageLevel,
            celebratedStageLevels = initialPrefs.celebratedStageLevels,
            celebrationsEnabled = initialPrefs.celebrationsEnabled
        )
        assertEquals(StageTransitionOutcome.CELEBRATE_FIRST_TIME, firstOutcome)

        val gozlemci = IdentityEvolutionEngine.stages.first { it.level == 3 }
        var claimed = false
        composeTestRule.setContent {
            MaterialTheme {
                StageCelebrationOverlay(
                    stage = gozlemci,
                    accumulationDays = 21,
                    customRewardText = "",
                    hapticEnabled = false,
                    onSaveCustomReward = {},
                    onShareCard = {},
                    onClaimRewardAndDismiss = { claimed = true }
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Artık Gözlemci birisin").assertIsDisplayed()
        composeTestRule.onNodeWithTag("celebration_claim_btn").performScrollTo().performClick()
        assertTrue(claimed)

        // Kutlama onaylandiginda DataStore'a kaydedilir
        prefsStore.markStageCelebrated(3)

        // Uygulama yeniden acilmis gibi yeni UserPreferencesStore / guncel tercih okunur
        val restartedPrefs = prefsStore.preferencesFlow.first()
        assertTrue(3 in restartedPrefs.celebratedStageLevels)
        assertEquals(3, restartedPrefs.lastKnownStageLevel)

        // Ayni seviyede yeniden acilista kutlama tekrar gosterilmez
        val afterRestartOutcome = MotivationProjectionEngine.evaluateStageTransition(
            currentStageLevel = 3,
            lastKnownStageLevel = restartedPrefs.lastKnownStageLevel,
            celebratedStageLevels = restartedPrefs.celebratedStageLevels,
            celebrationsEnabled = restartedPrefs.celebrationsEnabled
        )
        assertEquals(StageTransitionOutcome.NONE, afterRestartOutcome)

        // Dusup (2) tekrar Gozlemci'ye (3) yukselince tam kutlama degil sade geri donus banner'i gelir
        val comebackOutcome = MotivationProjectionEngine.evaluateStageTransition(
            currentStageLevel = 3,
            lastKnownStageLevel = 2,
            celebratedStageLevels = restartedPrefs.celebratedStageLevels,
            celebrationsEnabled = restartedPrefs.celebrationsEnabled
        )
        assertEquals(StageTransitionOutcome.COMEBACK_BANNER, comebackOutcome)
    }

    @Test
    fun `b - avg7 is 70, accumulation is 12, threshold 21 predicts exact first day reaching 21`() {
        // 12 + (0.70 * 12) = 20.4 < 21; 12 + (0.70 * 13) = 21.1 >= 21 -> ilk ulasilan gun = 13
        val estimatedDays = MotivationProjectionEngine.estimateDaysFromAccumulationAndAverage(
            currentAccumulationDays = 12.0,
            recent7DayAvgScore = 70.0,
            targetStageLevel = 3 // Gozlemci: Birikim 21, Tutarlilik %40
        )
        assertEquals(13, estimatedDays)

        // Ortalama <= 0 ise tahmin null ve kartta "Bugün bir adımla başla" gorunur
        val zeroForecast = MotivationProjectionEngine.estimateDaysToNextStage(
            evolution = IdentityEvolutionEngine.evaluate(
                habits = emptyList(),
                awarenessByDay = emptyMap(),
                restDayEpochDays = emptySet()
            )
        )
        assertEquals("Bugün bir adımla başla", zeroForecast.etaHeadline)
    }

    @Test
    fun `c - evening smart reminder is NOT sent when all habits are logged and enforces ethical guardrails`() {
        // Tum aliskanliklar isaretliyken (5/5) bildirim GONDERILMEZ
        val allLoggedDecision = EthicalNotificationPolicy.evaluateEveningSmartReminder(
            enabled = true,
            activeHabitsCount = 5,
            loggedTodayCount = 5,
            todayScore = 100.0,
            minuteOfDay = 21 * 60,
            sentTodayCount = 0
        )
        assertFalse(allLoggedDecision.shouldSend)
        assertEquals("all_logged", allLoggedDecision.skipReason)

        // 2 aliskanlik eksikken olumlu ve somut metinle gonderilir
        val twoLeftDecision = EthicalNotificationPolicy.evaluateEveningSmartReminder(
            enabled = true,
            activeHabitsCount = 5,
            loggedTodayCount = 3,
            todayScore = 70.0,
            minuteOfDay = 21 * 60,
            sentTodayCount = 1
        )
        assertTrue(twoLeftDecision.shouldSend)
        assertEquals("2 alışkanlık uzağındasın: bugün 70 puan", twoLeftDecision.body)
        assertFalse(EthicalNotificationPolicy.containsForbiddenText(twoLeftDecision.title))
        assertFalse(EthicalNotificationPolicy.containsForbiddenText(twoLeftDecision.body))

        // 23:00-07:00 sessiz saatlerde kesinlikle gonderilmez
        assertFalse(
            EthicalNotificationPolicy.evaluateEveningSmartReminder(
                enabled = true,
                activeHabitsCount = 5,
                loggedTodayCount = 2,
                todayScore = 40.0,
                minuteOfDay = 23 * 60 + 15,
                sentTodayCount = 0
            ).shouldSend
        )
        assertTrue(EthicalNotificationPolicy.isInQuietHours(2 * 60))

        // Gunde en fazla 3 bildirim limiti
        assertFalse(
            EthicalNotificationPolicy.evaluateEveningSmartReminder(
                enabled = true,
                activeHabitsCount = 5,
                loggedTodayCount = 2,
                todayScore = 40.0,
                minuteOfDay = 21 * 60,
                sentTodayCount = EthicalNotificationPolicy.MAX_DAILY_NOTIFICATIONS
            ).shouldSend
        )
    }

    @Test
    fun `d - stage share card contains only stage name, day count, and logo - zero habit names`() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val stage = IdentityEvolutionEngine.stages.first { it.level == 4 } // Cerceve Kuran
        val privateHabitNames = listOf("Sigara", "MSP", "Kitap Okuma", "Spor", "Sirkadiyen Toparlanma")

        val payload = StageShareCardGenerator.buildPayload(
            stage = stage,
            accumulationDays = 45
        )
        val renderedLines = payload.renderedTextLines()
        val combinedText = renderedLines.joinToString(" | ")

        // Evre adi ve gun sayisi icermeli
        assertTrue(combinedText.contains(stage.title))
        assertTrue(combinedText.contains("45 gün"))
        assertTrue(combinedText.contains("EVRE ${stage.romanNumeral}"))

        // Hicbir aliskanlik adi ASLA yer almamali
        privateHabitNames.forEach { habitName ->
            assertFalse(
                "Paylaşım görseli alışkanlık adı içermemeli: $habitName",
                combinedText.contains(habitName, ignoreCase = true)
            )
        }

        // Gorsel bitmap basariyla uretilir (1080x1080)
        val bitmap = StageShareCardGenerator.renderBitmap(context, payload)
        assertNotNull(bitmap)
        assertEquals(1080, bitmap.width)
        assertEquals(1080, bitmap.height)
        bitmap.recycle()
    }
}
