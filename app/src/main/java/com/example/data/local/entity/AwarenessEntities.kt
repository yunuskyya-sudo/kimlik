package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.data.local.ReminderMode

/**
 * 7. Anlik Farkindalik Kaydi (3 Soru + Not):
 * Tum alanlar istege baglidir; tek bir alan bile doldurulsa kayit alinabilir.
 */
@Entity(
    tableName = "awareness_entries",
    foreignKeys = [
        ForeignKey(
            entity = ActivityTagEntity::class,
            parentColumns = ["id"],
            childColumns = ["activityId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = AutomaticThoughtEntity::class,
            parentColumns = ["id"],
            childColumns = ["thoughtId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = ThoughtCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["thoughtCategoryId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedHabitId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = IdentityEntity::class,
            parentColumns = ["id"],
            childColumns = ["linkedIdentityId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["createdAt"]),
        Index(value = ["activityId"]),
        Index(value = ["thoughtId"]),
        Index(value = ["thoughtCategoryId"]),
        Index(value = ["linkedHabitId"]),
        Index(value = ["linkedIdentityId"])
    ]
)
data class AwarenessEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val activityId: Long? = null,
    val activityCustomText: String = "",
    val emotionNote: String = "",
    val overallIntensity: Int = 5, // 1..10
    val thoughtId: Long? = null,
    val thoughtCustomText: String = "",
    val thoughtCategoryId: Long? = null,
    val thoughtNote: String = "",
    val linkedHabitId: Long? = null,
    val linkedIdentityId: Long? = null,
    val isUrgeTriggered: Boolean = false
)

/**
 * Room FTS4 Tam Metin Arama Tablosu: Farkindalik kayitlarinda hizli anahtar kelime aramasi.
 */
@Fts4(contentEntity = AwarenessEntryEntity::class)
@Entity(tableName = "awareness_entries_fts")
data class AwarenessEntryFtsEntity(
    val activityCustomText: String,
    val emotionNote: String,
    val thoughtCustomText: String,
    val thoughtNote: String
)

/**
 * 8. Duygu Etiketleri: Son kullanim zamanina gore en ustte siralanir.
 */
@Entity(
    tableName = "emotions",
    indices = [
        Index(value = ["name"], unique = true),
        Index(value = ["lastUsedAt"])
    ]
)
data class EmotionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val valence: Int = 0, // -1 zorlayici, 0 notr, +1 besleyici
    val isDefault: Boolean = false,
    val usageCount: Int = 0,
    val lastUsedAt: Long = 0L
)

/**
 * 9. Kayit-Duygu Coka-Cok Iliskisi (1-10 yogunluk bilgisiyle birlikte).
 */
@Entity(
    tableName = "entry_emotions",
    primaryKeys = ["entryId", "emotionId"],
    foreignKeys = [
        ForeignKey(
            entity = AwarenessEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = EmotionEntity::class,
            parentColumns = ["id"],
            childColumns = ["emotionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["entryId"]),
        Index(value = ["emotionId"])
    ]
)
data class EntryEmotionCrossRef(
    val entryId: Long,
    val emotionId: Long,
    val intensity: Int // 1..10
)

/**
 * 10. Bilissel Carpitma / Otomatik Dusunce Kategorileri.
 */
@Entity(
    tableName = "thought_categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class ThoughtCategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = ""
)

/**
 * 11. Kayitli Otomatik Dusunce Kaliplari.
 */
@Entity(
    tableName = "automatic_thoughts",
    foreignKeys = [
        ForeignKey(
            entity = ThoughtCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["text"], unique = true),
        Index(value = ["categoryId"]),
        Index(value = ["lastUsedAt"])
    ]
)
data class AutomaticThoughtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val categoryId: Long? = null,
    val usageCount: Int = 0,
    val lastUsedAt: Long = 0L
)

/**
 * 12. Aktivite Etiketleri ("Su an ne yapiyorum?").
 */
@Entity(
    tableName = "activities",
    indices = [
        Index(value = ["name"], unique = true),
        Index(value = ["lastUsedAt"])
    ]
)
data class ActivityTagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val usageCount: Int = 0,
    val lastUsedAt: Long = 0L
)

/**
 * 13. Akilli Hatirlatici Zamanlamalari (Aliskanlik & Farkindalik: Aralikli, Sabit, Rastgele + Sessiz Saatler).
 */
@Entity(
    tableName = "reminder_schedules",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["habitId"]), Index(value = ["mode", "isEnabled"])]
)
data class ReminderScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: ReminderMode,
    val habitId: Long? = null,
    val label: String = "",
    val startMinute: Int = 9 * 60,       // 09:00
    val endMinute: Int = 22 * 60,        // 22:00
    val intervalMinutes: Int = 120,      // Her 2 saatte bir
    val fixedMinutesCsv: String = "600,840,1140", // 10:00, 14:00, 19:00
    val randomCountPerDay: Int = 4,      // Gunde N kez rastgele
    val minGapMinutes: Int = 60,         // Bildirimler arasi asgari sure
    val quietStartMinute: Int = 22 * 60 + 30, // 22:30
    val quietEndMinute: Int = 8 * 60,         // 08:00
    val quietDaysMask: Int = 0,          // Bitmask (Bit 0 = Pzt .. Bit 6 = Paz) tam gun sessiz
    val activeDaysMask: Int = 127,       // Bitmask (Bit 0 = Pzt .. Bit 6 = Paz) aktif gunler
    val isEnabled: Boolean = true
)

/**
 * 14. "Gunde Bir Satir" Yansima Gunlugu.
 */
@Entity(
    tableName = "reflection_notes",
    indices = [Index(value = ["dateEpochDay"], unique = true)]
)
data class ReflectionNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val content: String,
    val updatedAt: Long = System.currentTimeMillis()
)
