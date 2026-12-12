package com.example.data.local

import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.domain.model.LocalDayHelper
import java.util.Locale

/**
 * Hedefler sekmesi icin gercekci, 4 zaman dilimini (Haftalik, Aylik, 90 Gunluk, Yillik)
 * hem aliskanliga bagli otomatik takipli hem de serbest hedeflerle gosteren ornek veri yukleyici.
 */
object SampleGoalsSeeder {

    suspend fun seedIfNeeded(database: KimlikIzDatabase): Int {
        val planDao = database.planAndReviewDao()
        if (planDao.getAllGoalsOnce().isNotEmpty()) return 0

        val activeHabits = database.habitDao().getAllHabitsOnce().filter { !it.isArchived }
        val today = LocalDayHelper.todayEpochDay()
        val now = System.currentTimeMillis()
        val tr = Locale.forLanguageTag("tr-TR")

        fun findHabit(type: HabitType? = null, vararg keywords: String): HabitEntity? {
            return activeHabits.firstOrNull { habit ->
                val typeMatches = type == null || habit.type == type
                val lower = habit.title.lowercase(tr)
                typeMatches && keywords.any { kw -> lower.contains(kw) }
            }
        }

        val gameHabit = findHabit(HabitType.BAD, "oyun", "game", "ekran", "sosyal")
            ?: activeHabits.firstOrNull { it.type == HabitType.BAD && it.targetValue == null }
        val smokeHabit = findHabit(HabitType.BAD, "sigara", "nikotin", "tütün")
            ?: activeHabits.firstOrNull { it.type == HabitType.BAD && it.targetValue != null && it.id != gameHabit?.id }
        val bookHabit = findHabit(HabitType.GOOD, "kitap", "oku")
        val sportHabit = findHabit(HabitType.GOOD, "spor", "yürüyüş", "koş", "egzersiz", "antrenman", "şınav")
            ?: activeHabits.firstOrNull { it.type == HabitType.GOOD && it.id != bookHabit?.id }

        val sampleGoals = buildList {
            // 1. Aylık — Alışkanlıktan kurtulma (Bırakma / Temiz Gün)
            if (gameHabit != null) {
                add(
                    GoalEntity(
                        title = "Bu ay ${gameHabit.title.lowercase(tr)} alışkanlığından kurtul",
                        motivationNote = "Akşam enerjimi ekrana değil, kendi gelişimime ve zihnime ayırıyorum.",
                        timeframe = GoalTimeframe.MONTHLY,
                        metricMode = GoalMetricMode.QUIT_CLEAN_DAYS,
                        linkedHabitId = gameHabit.id,
                        targetValue = 30.0,
                        unit = "temiz gün",
                        startEpochDay = today - 7L,
                        endEpochDay = today + 22L,
                        createdAt = now - 6 * 60_000L,
                        updatedAt = now - 6 * 60_000L
                    )
                )
            } else {
                add(
                    GoalEntity(
                        title = "Bu ay oyun alışkanlığından kurtul",
                        motivationNote = "Akşam enerjimi ekrana değil, kendi gelişimime ayırıyorum.",
                        timeframe = GoalTimeframe.MONTHLY,
                        metricMode = GoalMetricMode.MANUAL_PROGRESS,
                        linkedHabitId = null,
                        targetValue = 30.0,
                        currentManualValue = 11.0,
                        unit = "temiz gün",
                        startEpochDay = today - 10L,
                        endEpochDay = today + 19L,
                        createdAt = now - 6 * 60_000L,
                        updatedAt = now - 6 * 60_000L
                    )
                )
            }

            // 2. Aylık — Günlük ortalamayı düşür (Sigara veya sayısal kötü alışkanlık)
            if (smokeHabit != null) {
                val targetLimit = smokeHabit.targetValue?.takeIf { it > 0.0 } ?: 10.0
                val unit = smokeHabit.targetUnit.ifBlank { "adet" }
                add(
                    GoalEntity(
                        title = "${smokeHabit.title} günlük ortalama ${LocalDayHelper.formatDecimalCompact(targetLimit)} $unit altına düşür",
                        motivationNote = "Her ertelenen dürtü, sağlığıma ve özgürlüğüme verilen bir oy.",
                        timeframe = GoalTimeframe.MONTHLY,
                        metricMode = GoalMetricMode.REDUCE_AVG_UNDER,
                        linkedHabitId = smokeHabit.id,
                        targetValue = targetLimit,
                        unit = unit,
                        startEpochDay = today - 9L,
                        endEpochDay = today + 20L,
                        createdAt = now - 5 * 60_000L,
                        updatedAt = now - 5 * 60_000L
                    )
                )
            } else {
                add(
                    GoalEntity(
                        title = "Sigarayı günlük 10 adet altına düşür",
                        motivationNote = "Her ertelenen dürtü, sağlığıma ve bütçeme verilen bir oy.",
                        timeframe = GoalTimeframe.MONTHLY,
                        metricMode = GoalMetricMode.MANUAL_PROGRESS,
                        linkedHabitId = null,
                        targetValue = 30.0,
                        currentManualValue = 9.0,
                        unit = "gün",
                        startEpochDay = today - 9L,
                        endEpochDay = today + 20L,
                        createdAt = now - 5 * 60_000L,
                        updatedAt = now - 5 * 60_000L
                    )
                )
            }

            // 3. Haftalık — Alışkanlığa bağlı okuma veya haftalık hedef
            if (bookHabit != null) {
                val targetVal = bookHabit.targetValue
                val isNumericBook = targetVal != null && targetVal > 0.0
                val weeklyTarget = if (isNumericBook) (targetVal * 7.0).coerceAtLeast(70.0) else 6.0
                val unit = if (isNumericBook) bookHabit.targetUnit.ifBlank { "sayfa" } else "gün"
                add(
                    GoalEntity(
                        title = if (isNumericBook) {
                            "Bu hafta ${LocalDayHelper.formatDecimalCompact(weeklyTarget)} $unit ${bookHabit.title.lowercase(tr)}"
                        } else {
                            "Bu hafta 6 gün ${bookHabit.title.lowercase(tr)}"
                        },
                        motivationNote = "Her akşam küçük bir okuma rutini zihnimi berraklaştırıyor.",
                        timeframe = GoalTimeframe.WEEKLY,
                        metricMode = if (isNumericBook) GoalMetricMode.HABIT_TOTAL_SUM else GoalMetricMode.HABIT_COMPLETION_DAYS,
                        linkedHabitId = bookHabit.id,
                        targetValue = weeklyTarget,
                        unit = unit,
                        startEpochDay = today - 3L,
                        endEpochDay = today + 3L,
                        createdAt = now - 4 * 60_000L,
                        updatedAt = now - 4 * 60_000L
                    )
                )
            } else {
                add(
                    GoalEntity(
                        title = "Bu hafta 140 sayfa kitap oku",
                        motivationNote = "Her akşam 20 sayfa ile zihinsel gürültüyü azaltıyorum.",
                        timeframe = GoalTimeframe.WEEKLY,
                        metricMode = GoalMetricMode.MANUAL_PROGRESS,
                        linkedHabitId = null,
                        targetValue = 140.0,
                        currentManualValue = 85.0,
                        unit = "sayfa",
                        startEpochDay = today - 3L,
                        endEpochDay = today + 3L,
                        createdAt = now - 4 * 60_000L,
                        updatedAt = now - 4 * 60_000L
                    )
                )
            }

            // 4. Haftalık — Serbest hedef (Anında +/- takibi göstermek için)
            add(
                GoalEntity(
                    title = "Bu hafta 4 derin odak bloğu tamamla",
                    motivationNote = "Telefonu başka odaya koyup kesintisiz 90 dakikalık üretim.",
                    timeframe = GoalTimeframe.WEEKLY,
                    metricMode = GoalMetricMode.MANUAL_PROGRESS,
                    linkedHabitId = null,
                    targetValue = 4.0,
                    currentManualValue = 2.0,
                    unit = "blok",
                    startEpochDay = today - 2L,
                    endEpochDay = today + 4L,
                    createdAt = now - 3 * 60_000L,
                    updatedAt = now - 3 * 60_000L
                )
            )

            // 5. 90 Günlük — Orta vadeli disiplin hedefi
            if (sportHabit != null) {
                add(
                    GoalEntity(
                        title = "90 günde 60 gün ${sportHabit.title.lowercase(tr)} disiplini",
                        motivationNote = "Sadece iyi hissettiğimde değil, kimliğimi inşa etmek için hareket ediyorum.",
                        timeframe = GoalTimeframe.QUARTER_90,
                        metricMode = GoalMetricMode.HABIT_COMPLETION_DAYS,
                        linkedHabitId = sportHabit.id,
                        targetValue = 60.0,
                        unit = "gün",
                        startEpochDay = today - 18L,
                        endEpochDay = today + 71L,
                        createdAt = now - 2 * 60_000L,
                        updatedAt = now - 2 * 60_000L
                    )
                )
            } else {
                add(
                    GoalEntity(
                        title = "90 günde 60 gün düzenli spor yap",
                        motivationNote = "Sadece iyi hissettiğimde değil, kimliğimi inşa etmek için hareket ediyorum.",
                        timeframe = GoalTimeframe.QUARTER_90,
                        metricMode = GoalMetricMode.MANUAL_PROGRESS,
                        linkedHabitId = null,
                        targetValue = 60.0,
                        currentManualValue = 22.0,
                        unit = "gün",
                        startEpochDay = today - 18L,
                        endEpochDay = today + 71L,
                        createdAt = now - 2 * 60_000L,
                        updatedAt = now - 2 * 60_000L
                    )
                )
            }

            // 6. Yıllık — Büyük vizyon serbest hedefi
            add(
                GoalEntity(
                    title = "Bu yıl 24 kitap bitir",
                    motivationNote = "Her ay 2 kitap ile bakış açımı ve kelime dağarcığımı büyütüyorum.",
                    timeframe = GoalTimeframe.YEARLY,
                    metricMode = GoalMetricMode.MANUAL_PROGRESS,
                    linkedHabitId = null,
                    targetValue = 24.0,
                    currentManualValue = 9.0,
                    unit = "kitap",
                    startEpochDay = today - 120L,
                    endEpochDay = today + 244L,
                    createdAt = now - 1 * 60_000L,
                    updatedAt = now - 1 * 60_000L
                )
            )

            // 7. Tamamlanmış örnek hedef (Tamamlanan sekmesini de göstermek için)
            add(
                GoalEntity(
                    title = "Telefonu yatak odası dışına çıkar",
                    motivationNote = "Sabahları ekrana değil güne uyanmak için ortamımı değiştirdim.",
                    timeframe = GoalTimeframe.WEEKLY,
                    metricMode = GoalMetricMode.MANUAL_PROGRESS,
                    linkedHabitId = null,
                    targetValue = 1.0,
                    currentManualValue = 1.0,
                    unit = "",
                    startEpochDay = today - 8L,
                    endEpochDay = today - 2L,
                    isCompleted = true,
                    completedAt = now - 86_400_000L,
                    createdAt = now - 7 * 60_000L,
                    updatedAt = now - 86_400_000L
                )
            )
        }

        sampleGoals.forEach { goal ->
            planDao.upsertGoal(goal)
        }
        return sampleGoals.size
    }
}
