package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.ScorecardRating

/**
 * 1. Kimlik Profili: "Kim olmak istiyorsun?" sorusunun cevabi.
 * Tamamlanan her aliskanlik ilgili kimlige +1 Kimlik Oyu olarak yansir.
 */
@Entity(
    tableName = "identities",
    indices = [Index(value = ["title"], unique = true)]
)
data class IdentityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String = "",
    val iconKey: String = "spa",
    val totalVotes: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 2. Aliskanlik (Iyi veya Kotu): Dort Yasa (veya tersine cevrilmis Dort Yasa) alanlari,
 * Iki Dakika Kurali versiyonu, Goldilocks zorluk seviyesi ve kacinma getirisi.
 */
@Entity(
    tableName = "habits",
    foreignKeys = [
        ForeignKey(
            entity = IdentityEntity::class,
            parentColumns = ["id"],
            childColumns = ["identityId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["identityId"]),
        Index(value = ["isArchived", "createdAt"])
    ]
)
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val identityId: Long? = null,
    val type: HabitType = HabitType.GOOD,
    val title: String,
    // 1. Yasa: Gorunur / Gorunmez Kilin
    val cueTimeMinute: Int? = null, // 0..1439 (orn. 08:00 = 480)
    val cueLocation: String = "",
    val triggerEnvironmentNote: String = "", // Kotu aliskanlik tetikleyici / ortam duzenleme
    // 2. Yasa: Cazip / Itici Kilin
    val temptationBundle: String = "", // Sevilen aktivite eslestirmesi
    val motivationRitual: String = "", // Zor aliskanlik oncesi kisa keyif ritueli
    val avoidanceBenefitLabel: String = "", // Kotu aliskanlik kacinma getirisi (orn. "30 dk zaman / 80 TL")
    // 3. Yasa: Kolaylastirin / Zorlastirin
    val twoMinuteVersion: String = "", // 2 dakikalik baslangic adimi
    val currentStageIndex: Int = 1, // 1=Cok Kolay, 2=Kolay, 3=Orta (Goldilocks)
    val commitmentNote: String = "", // Durtu aninda gosterilecek taahhut notu
    // 4. Yasa: Tatmin Edici Kilin
    val microRewardText: String = "", // Tamamlaninca gorunecek kucuk odul hatirlatmasi
    val promptQuestion: String = "",  // Aliskanlik sorusu (orn. "Bugün kitap okudun mu?")
    val targetValue: Double? = null,  // Sayisal hedef (orn. 30.0 dk, 15.0 adet)
    val targetUnit: String = "",      // Birim (orn. "dakika", "adet")
    val frequencyPerWeek: Int = 7,    // Haftalik hedef gun sayisi (orn. 3/7 veya 7/7)
    val activeDaysMask: Int = ALL_DAYS_MASK, // Bit 0=Pzt .. Bit 4=Cum, Bit 5=Cmt, Bit 6=Paz (31=Hafta ici, 127=Her gun)
    val drivingReasons: String = "",  // Beni bu aliskanliga iten nedenler & ic motivasyon
    val obstaclePlan: String = "",    // Zorlandigimda / tetikleyici geldiginde uygulayacagim plan
    val iconKey: String = "",         // Secilen profesyonel simge anahtari (bossa basliktan otomatik secilir)
    val colorKey: String = "",        // Alisanliga ozel renk anahtari (bos = tema rengi). Bkz. ui.components.HabitColor
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val pauseStartEpochDay: Long? = null, // Tatil/ara modu baslangic gunu (dahil)
    val pauseEndEpochDay: Long? = null,   // Tatil/ara modu bitis gunu (dahil; null = suresiz duraklatildi)
    val queuePosition: Int? = null        // null = aktif aliskanlik, >= 1 = Siradaki bekleme listesi
) {
    val isWeekdaysOnly: Boolean
        get() = (activeDaysMask and ALL_DAYS_MASK) == WEEKDAYS_MASK

    fun isPausedOnEpochDay(epochDay: Long): Boolean {
        val start = pauseStartEpochDay ?: return false
        if (epochDay < start) return false
        val end = pauseEndEpochDay ?: return true
        return epochDay <= end
    }

    fun isScheduledWeekdayOnly(epochDay: Long): Boolean {
        val effectiveMask = activeDaysMask and ALL_DAYS_MASK
        if (effectiveMask == 0 || effectiveMask == ALL_DAYS_MASK) return true
        // 1970-01-01 (epochDay 0) Persembe (index 3) -> 0=Pzt .. 4=Cum, 5=Cmt, 6=Paz
        val dayOfWeekIndex = (epochDay + 3L).mod(7)
        return (effectiveMask and (1 shl dayOfWeekIndex)) != 0
    }

    fun isScheduledOnEpochDay(epochDay: Long): Boolean {
        if (isPausedOnEpochDay(epochDay)) return false
        return isScheduledWeekdayOnly(epochDay)
    }

    fun formattedScheduleLabel(): String {
        val mask = activeDaysMask and ALL_DAYS_MASK
        return when (mask) {
            0, ALL_DAYS_MASK -> "Her gün"
            WEEKDAYS_MASK -> "Hafta içi"
            WEEKEND_MASK -> "Hafta sonu"
            else -> {
                val names = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")
                names.filterIndexed { idx, _ -> (mask and (1 shl idx)) != 0 }
                    .joinToString(", ")
                    .ifBlank { "Her gün" }
            }
        }
    }

    companion object {
        const val ALL_DAYS_MASK: Int = 0b111_1111 // 127 (Pzt–Paz)
        const val WEEKDAYS_MASK: Int = 0b001_1111 // 31 (Pzt–Cum)
        const val WEEKEND_MASK: Int = 0b110_0000  // 96 (Cmt–Paz)
        const val MON_WED_FRI_MASK: Int = 0b001_0101 // 21 (Pzt, Car, Cum)
    }
}

/**
 * 3. Aliskanlik Istifleme: "[MEVCUT ALISKANLIK] sonra [YENI ALISKANLIK]"
 */
@Entity(
    tableName = "habit_stacks",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["newHabitId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["anchorHabitId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["newHabitId"]),
        Index(value = ["anchorHabitId"])
    ]
)
data class HabitStackEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val newHabitId: Long,
    val anchorHabitId: Long? = null,
    val anchorDescription: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * 4. Aliskanlik Sekillendirme Safhalari: 1. Safha (Cok Kolay) -> 2. Safha (Kolay) -> 3. Safha (Orta)
 */
@Entity(
    tableName = "habit_stages",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habitId", "stageOrder"], unique = true)]
)
data class HabitStageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val stageOrder: Int, // 1, 2, 3
    val label: String, // "1. Safha (Çok Kolay)"
    val actionDescription: String
)

/**
 * 5. Gunluk Aliskanlik Kayitlari (Loglar): Tek dokunusla tamamlananlar, 2 dk versiyonlari, kacinmalar ve sayisal olcumler.
 */
@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["habitId", "dateEpochDay"], unique = true),
        Index(value = ["dateEpochDay"])
    ]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val dateEpochDay: Long,
    val status: HabitLogStatus,
    val votesEarned: Int = 1,
    val perceivedDifficulty: Int = 2, // 1=Cok Kolay, 2=Dengeli, 3=Zor (Goldilocks)
    val measuredValue: Double? = null, // Sayisal kayit (orn. 30.0 dk kitap, 22.0 adet sigara)
    val note: String = "",
    val completedAt: Long = System.currentTimeMillis()
)

/**
 * 6. Dijital Aliskanlik Sozlesmesi & Sorumluluk Ortagi (Android Share Intent ile paylasilabilir).
 */
@Entity(
    tableName = "contracts",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habitId"])]
)
data class ContractEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val partnerName: String,
    val commitmentStatement: String,
    val consequenceNote: String = "",
    val signedAt: Long = System.currentTimeMillis()
)

/**
 * Onboarding Aliskanliklar Skor Karti: Mevcut gunluk davranislar (+, -, =).
 */
@Entity(tableName = "scorecard_items")
data class ScorecardItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val behavior: String,
    val rating: ScorecardRating,
    val createdAt: Long = System.currentTimeMillis()
)
