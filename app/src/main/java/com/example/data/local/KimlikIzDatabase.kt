package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.local.dao.AwarenessDao
import com.example.data.local.dao.HabitDao
import com.example.data.local.dao.ReminderDao
import com.example.data.local.entity.ActivityTagEntity
import com.example.data.local.entity.AutomaticThoughtEntity
import com.example.data.local.entity.AwarenessEntryEntity
import com.example.data.local.entity.AwarenessEntryFtsEntity
import com.example.data.local.entity.ContractEntity
import com.example.data.local.entity.EmotionEntity
import com.example.data.local.entity.EntryEmotionCrossRef
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.HabitStackEntity
import com.example.data.local.entity.HabitStageEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.data.local.entity.ReminderScheduleEntity
import com.example.data.local.entity.ScorecardItemEntity
import com.example.data.local.entity.ThoughtCategoryEntity

@Database(
    entities = [
        IdentityEntity::class,
        HabitEntity::class,
        HabitStackEntity::class,
        HabitStageEntity::class,
        HabitLogEntity::class,
        ContractEntity::class,
        ScorecardItemEntity::class,
        AwarenessEntryEntity::class,
        AwarenessEntryFtsEntity::class,
        EmotionEntity::class,
        EntryEmotionCrossRef::class,
        ThoughtCategoryEntity::class,
        AutomaticThoughtEntity::class,
        ActivityTagEntity::class,
        ReminderScheduleEntity::class,
        ReflectionNoteEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class KimlikIzDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun awarenessDao(): AwarenessDao
    abstract fun reminderDao(): ReminderDao

    companion object {
        @Volatile
        private var INSTANCE: KimlikIzDatabase? = null

        fun getInstance(context: Context): KimlikIzDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KimlikIzDatabase::class.java,
                    "kimlik_iz_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}

/**
 * Ilk acilista kullaniciya hazir Turkce farkindalik etiketleri, bilissel carpitma kategorileri
 * ve ornek otomatik dusunce kaliplari sunar (tamamen yerel).
 */
object DefaultCatalogSeeder {
    suspend fun seedIfNeeded(database: KimlikIzDatabase) {
        val awarenessDao = database.awarenessDao()
        val reminderDao = database.reminderDao()

        val defaultActivities = listOf(
            ActivityTagEntity(name = "Çalışıyorum"),
            ActivityTagEntity(name = "Telefondayım"),
            ActivityTagEntity(name = "Dinleniyorum"),
            ActivityTagEntity(name = "Yoldayım"),
            ActivityTagEntity(name = "Yemek"),
            ActivityTagEntity(name = "Sosyal ortam"),
            ActivityTagEntity(name = "Ev işleri"),
            ActivityTagEntity(name = "Okuma / Öğrenme")
        )
        awarenessDao.insertActivitiesBulk(defaultActivities)

        val defaultEmotions = listOf(
            EmotionEntity(name = "Huzur", valence = 1, isDefault = true),
            EmotionEntity(name = "Kaygı", valence = -1, isDefault = true),
            EmotionEntity(name = "Yetersizlik", valence = -1, isDefault = true),
            EmotionEntity(name = "Sabırsızlık", valence = -1, isDefault = true),
            EmotionEntity(name = "Şükran", valence = 1, isDefault = true),
            EmotionEntity(name = "Öfke", valence = -1, isDefault = true),
            EmotionEntity(name = "Yorgunluk", valence = -1, isDefault = true),
            EmotionEntity(name = "Merak", valence = 1, isDefault = true),
            EmotionEntity(name = "Umut", valence = 1, isDefault = true),
            EmotionEntity(name = "Bunalmışlık", valence = -1, isDefault = true)
        )
        awarenessDao.insertEmotionsBulk(defaultEmotions)

        val defaultCategories = listOf(
            ThoughtCategoryEntity(id = 1, name = "Felaketleştirme", description = "En kötü senaryonun kesinleşeceğini varsaymak"),
            ThoughtCategoryEntity(id = 2, name = "Zihin Okuma", description = "Başkalarının ne düşündüğünü kanıtsız bilmek"),
            ThoughtCategoryEntity(id = 3, name = "Ya Hep Ya Hiç", description = "Ara tonları görmeden siyah-beyaz değerlendirmek"),
            ThoughtCategoryEntity(id = 4, name = "Aşırı Genelleme", description = "Tek bir olaydan sürekli bir kural çıkarmak"),
            ThoughtCategoryEntity(id = 5, name = "-Meli / -Malı", description = "Katı ve şefkatsiz zorunluluklar koymak"),
            ThoughtCategoryEntity(id = 6, name = "Kişiselleştirme", description = "Kontrol dışı olayların sorumluluğunu üstlenmek")
        )
        awarenessDao.insertThoughtCategories(defaultCategories)

        val defaultThoughts = listOf(
            AutomaticThoughtEntity(text = "Yetişemeyeceğim", categoryId = 1),
            AutomaticThoughtEntity(text = "Herkes beni yargılıyor", categoryId = 2),
            AutomaticThoughtEntity(text = "Mükemmel olmazsa hiç anlamı yok", categoryId = 3),
            AutomaticThoughtEntity(text = "Bugün aksattım, her şey boşa gitti", categoryId = 3),
            AutomaticThoughtEntity(text = "Yeterince disiplinli değilim", categoryId = 4),
            AutomaticThoughtEntity(text = "Bunu hemen şimdi kusursuz yapmalıyım", categoryId = 5),
            AutomaticThoughtEntity(text = "Şu an küçük bir adım da yeterli", categoryId = null)
        )
        awarenessDao.insertThoughtsBulk(defaultThoughts)

        // Varsayilan farkindalik hatirlatici programi yoksa olustur
        if (reminderDao.getEnabledSchedulesOnce().none { it.habitId == null }) {
            reminderDao.upsertSchedule(
                ReminderScheduleEntity(
                    id = 1,
                    mode = ReminderMode.AWARENESS_INTERVAL,
                    habitId = null,
                    label = "Gün İçi Farkındalık",
                    startMinute = 9 * 60,
                    endMinute = 21 * 60,
                    intervalMinutes = 180,
                    quietStartMinute = 22 * 60 + 30,
                    quietEndMinute = 8 * 60,
                    isEnabled = false
                )
            )
        }
    }
}
