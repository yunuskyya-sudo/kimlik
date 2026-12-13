package com.example.notification

import com.example.domain.model.IdentityEvolutionEngine
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

data class EveningReminderDecision(
    val shouldSend: Boolean,
    val unloggedCount: Int,
    val title: String = "",
    val body: String = "",
    val skipReason: String? = null
)

/**
 * Etik bildirim sinirlari:
 * - Gunde en fazla 3 bildirim (aliskanlik hatirlatmalari dahil)
 * - 23:00–07:00 arasi kesin sessiz
 * - Aksam akilli hatirlatma (varsayilan 21:00): yalnizca bugun isaretlenmemis aliskanlik varsa
 *   olumlu ve somut metinle gonderilir.
 * - Yasak metinler ("serini kaybedeceksin", "basarisiz oldun", geri sayim baskisi) asla kullanilmaz.
 *   Kayma sonrasi yalnizca mevcut MSG_QUIT_SLIP / MSG_BUILD_MISS metinleri kullanilir.
 */
object EthicalNotificationPolicy {
    const val MAX_DAILY_NOTIFICATIONS = 3
    const val QUIET_START_MINUTE = 23 * 60 // 23:00
    const val QUIET_END_MINUTE = 7 * 60    // 07:00
    const val DEFAULT_EVENING_SMART_MINUTE = 21 * 60 // 21:00
    const val WEEKLY_SUMMARY_MINUTE = 20 * 60        // Pazar 20:00

    val FORBIDDEN_PHRASES: List<String> = listOf(
        "serini kaybedeceksin",
        "başarısız oldun",
        "basarisiz oldun",
        "son şans",
        "geri sayım"
    )

    fun currentMinuteOfDay(nowMillis: Long = System.currentTimeMillis()): Int {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun isInQuietHours(minuteOfDay: Int): Boolean {
        val normalized = ((minuteOfDay % 1440) + 1440) % 1440
        return normalized >= QUIET_START_MINUTE || normalized < QUIET_END_MINUTE
    }

    fun canSendNotificationNow(
        minuteOfDay: Int,
        sentTodayCount: Int
    ): Boolean {
        if (isInQuietHours(minuteOfDay)) return false
        if (sentTodayCount >= MAX_DAILY_NOTIFICATIONS) return false
        return true
    }

    fun containsForbiddenText(text: String): Boolean {
        val lower = text.lowercase(Locale.forLanguageTag("tr-TR"))
        return FORBIDDEN_PHRASES.any { lower.contains(it) }
    }

    fun evaluateEveningSmartReminder(
        enabled: Boolean,
        activeHabitsCount: Int,
        loggedTodayCount: Int,
        todayScore: Double,
        minuteOfDay: Int = DEFAULT_EVENING_SMART_MINUTE,
        sentTodayCount: Int = 0
    ): EveningReminderDecision {
        if (!enabled) {
            return EveningReminderDecision(
                shouldSend = false,
                unloggedCount = (activeHabitsCount - loggedTodayCount).coerceAtLeast(0),
                skipReason = "disabled"
            )
        }
        if (activeHabitsCount <= 0) {
            return EveningReminderDecision(
                shouldSend = false,
                unloggedCount = 0,
                skipReason = "no_active_habits"
            )
        }
        val unlogged = (activeHabitsCount - loggedTodayCount).coerceAtLeast(0)
        if (unlogged == 0) {
            return EveningReminderDecision(
                shouldSend = false,
                unloggedCount = 0,
                skipReason = "all_logged"
            )
        }
        if (!canSendNotificationNow(minuteOfDay, sentTodayCount)) {
            return EveningReminderDecision(
                shouldSend = false,
                unloggedCount = unlogged,
                skipReason = if (isInQuietHours(minuteOfDay)) "quiet_hours" else "daily_cap"
            )
        }

        val scoreInt = todayScore.roundToInt().coerceAtLeast(0)
        val title = "Akşam Kontrolü"
        val body = "$unlogged alışkanlık uzağındasın: bugün $scoreInt puan"
        return EveningReminderDecision(
            shouldSend = true,
            unloggedCount = unlogged,
            title = title,
            body = body
        )
    }

    fun buildWeeklySummaryNotificationCopy(
        averageScore: Int,
        bestDayScore: Int
    ): Pair<String, String> {
        val title = "Haftalık Kimlik Özeti Hazır"
        val body = if (averageScore > 0) {
            "Bu hafta ortalama $averageScore puan (en iyi gün: $bestDayScore). Gelecek haftanın tek odağını gör."
        } else {
            "Bu haftanın puan grafiğini ve gelecek hafta için tek odak önerini incele."
        }
        return title to body
    }

    /**
     * Kayma sonrasi yalnizca mevcut suclayici olmayan mesajlari dondurur.
     */
    fun postSlipSupportMessage(isQuitHabit: Boolean): String {
        return if (isQuitHabit) {
            IdentityEvolutionEngine.MSG_QUIT_SLIP
        } else {
            IdentityEvolutionEngine.MSG_BUILD_MISS
        }
    }
}
