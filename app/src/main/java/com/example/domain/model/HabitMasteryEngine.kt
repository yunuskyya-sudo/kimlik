package com.example.domain.model

/**
 * Her aliskanligin kendi istikrar seviyesi (Atomic Habits + Phillippa Lally 66 Gun Otomatiklesme Egrisi):
 * - Yeni baslayan aliskanliklar acik ve ferah tondadir (Sv.1 Tohum).
 * - Aksatmadan surduruldukce kart rengi kademeli olarak koyulasir ve derinlesir (Sv.5 Kimlik).
 * - Uzun sure aksatildiginda seri dustugu icin kart tonu yeniden acilir; gercek ritmi yansitir.
 */
enum class HabitMasteryTier(
    val level: Int,
    val title: String,
    val shortHint: String,
    val minStreakDays: Int,
    val colorDepthFactor: Float
) {
    SEED(
        level = 1,
        title = "Tohum",
        shortHint = "Yeni başlangıç · 0–2 gün",
        minStreakDays = 0,
        colorDepthFactor = 0.0f
    ),
    SPROUT(
        level = 2,
        title = "Filiz",
        shortHint = "Ritim kuruluyor · 3–6 gün",
        minStreakDays = 3,
        colorDepthFactor = 0.24f
    ),
    ROOT(
        level = 3,
        title = "Kök",
        shortHint = "Oturmaya başladı · 7–20 gün",
        minStreakDays = 7,
        colorDepthFactor = 0.50f
    ),
    TRUNK(
        level = 4,
        title = "Gövde",
        shortHint = "Güçlü alışkanlık · 21–65 gün",
        minStreakDays = 21,
        colorDepthFactor = 0.78f
    ),
    IDENTITY(
        level = 5,
        title = "Kimlik",
        shortHint = "Otomatikleşti · 66+ gün",
        minStreakDays = 66,
        colorDepthFactor = 1.0f
    )
}

data class HabitMasteryInfo(
    val tier: HabitMasteryTier,
    val effectiveStreakDays: Int,
    val nextTier: HabitMasteryTier?,
    val daysToNextTier: Int,
    val progressToNext: Float
)

object HabitMasteryEngine {

    fun evaluate(
        activeStreakDays: Int,
        recent28CompletedDays: Int = 0
    ): HabitMasteryInfo {
        val streak = activeStreakDays.coerceAtLeast(0)
        val tier = when {
            streak >= HabitMasteryTier.IDENTITY.minStreakDays -> HabitMasteryTier.IDENTITY
            streak >= 28 && recent28CompletedDays >= 26 -> HabitMasteryTier.IDENTITY
            streak >= HabitMasteryTier.TRUNK.minStreakDays -> HabitMasteryTier.TRUNK
            streak >= HabitMasteryTier.ROOT.minStreakDays -> HabitMasteryTier.ROOT
            streak >= HabitMasteryTier.SPROUT.minStreakDays -> HabitMasteryTier.SPROUT
            else -> HabitMasteryTier.SEED
        }

        val allTiers = HabitMasteryTier.entries
        val nextTier = allTiers.firstOrNull { it.level == tier.level + 1 }
        val daysToNext = if (nextTier != null) {
            (nextTier.minStreakDays - streak).coerceAtLeast(1)
        } else {
            0
        }
        val progress = if (nextTier != null) {
            val span = (nextTier.minStreakDays - tier.minStreakDays).coerceAtLeast(1)
            ((streak - tier.minStreakDays).toFloat() / span.toFloat()).coerceIn(0f, 1f)
        } else {
            1f
        }

        return HabitMasteryInfo(
            tier = tier,
            effectiveStreakDays = streak,
            nextTier = nextTier,
            daysToNextTier = daysToNext,
            progressToNext = progress
        )
    }
}
