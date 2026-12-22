package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.local.dao.AwarenessDao
import com.example.data.local.dao.HabitDao
import com.example.data.local.dao.PlanAndReviewDao
import com.example.data.local.dao.ReminderDao
import com.example.data.local.entity.ActivityTagEntity
import com.example.data.local.entity.AutomaticThoughtEntity
import com.example.data.local.entity.AwarenessEntryEntity
import com.example.data.local.entity.AwarenessEntryFtsEntity
import com.example.data.local.entity.ContractEntity
import com.example.data.local.entity.CookieJarEntryEntity
import com.example.data.local.entity.DailyPlanTaskEntity
import com.example.data.local.entity.EmotionEntity
import com.example.data.local.entity.EntryEmotionCrossRef
import com.example.data.local.entity.GoalEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.HabitRoutineEntity
import com.example.data.local.entity.HabitStackEntity
import com.example.data.local.entity.HabitStageEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.PersonalNoteEntity
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.data.local.entity.ReminderScheduleEntity
import com.example.data.local.entity.RewardVaultEntryEntity
import com.example.data.local.entity.ScorecardItemEntity
import com.example.data.local.entity.ThoughtCategoryEntity
import com.example.data.local.entity.WeeklyReviewEntity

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
        ReflectionNoteEntity::class,
        DailyPlanTaskEntity::class,
        PersonalNoteEntity::class,
        WeeklyReviewEntity::class,
        CookieJarEntryEntity::class,
        GoalEntity::class,
        HabitRoutineEntity::class,
        RewardVaultEntryEntity::class
    ],
    version = 12,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class KimlikIzDatabase : RoomDatabase() {
    abstract fun habitDao(): HabitDao
    abstract fun awarenessDao(): AwarenessDao
    abstract fun reminderDao(): ReminderDao
    abstract fun planAndReviewDao(): PlanAndReviewDao

    companion object {
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN promptQuestion TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE habits ADD COLUMN targetValue REAL")
                db.execSQL("ALTER TABLE habits ADD COLUMN targetUnit TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE habits ADD COLUMN frequencyPerWeek INTEGER NOT NULL DEFAULT 7")
                db.execSQL("ALTER TABLE habits ADD COLUMN drivingReasons TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE habits ADD COLUMN obstaclePlan TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE habit_logs ADD COLUMN measuredValue REAL")
                db.execSQL("ALTER TABLE habit_logs ADD COLUMN note TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_plan_tasks` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateEpochDay` INTEGER NOT NULL,
                        `title` TEXT NOT NULL,
                        `isTopPriority` INTEGER NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_daily_plan_tasks_dateEpochDay_isTopPriority_sortOrder`
                    ON `daily_plan_tasks` (`dateEpochDay`, `isTopPriority`, `sortOrder`)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `personal_notes` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `isPinned` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_personal_notes_isPinned_updatedAt`
                    ON `personal_notes` (`isPinned`, `updatedAt`)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `weekly_reviews` (
                        `weekStartEpochDay` INTEGER NOT NULL,
                        `focusSentence` TEXT NOT NULL,
                        `winNote` TEXT NOT NULL,
                        `obstacleNote` TEXT NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`weekStartEpochDay`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN iconKey TEXT NOT NULL DEFAULT ''")
            }
        }

        val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cookie_jar_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `detail` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `goals` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `motivationNote` TEXT NOT NULL,
                        `timeframe` TEXT NOT NULL,
                        `metricMode` TEXT NOT NULL,
                        `linkedHabitId` INTEGER,
                        `targetValue` REAL NOT NULL,
                        `currentManualValue` REAL NOT NULL,
                        `unit` TEXT NOT NULL,
                        `startEpochDay` INTEGER NOT NULL,
                        `endEpochDay` INTEGER NOT NULL,
                        `isCompleted` INTEGER NOT NULL,
                        `completedAt` INTEGER,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE INDEX IF NOT EXISTS `index_goals_isCompleted_endEpochDay`
                    ON `goals` (`isCompleted`, `endEpochDay`)
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN activeDaysMask INTEGER NOT NULL DEFAULT 127")
            }
        }

        val MIGRATION_7_8 = object : androidx.room.migration.Migration(7, 8) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN pauseStartEpochDay INTEGER")
                db.execSQL("ALTER TABLE habits ADD COLUMN pauseEndEpochDay INTEGER")
            }
        }

        val MIGRATION_8_9 = object : androidx.room.migration.Migration(8, 9) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `habit_routines` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `slot` TEXT NOT NULL,
                        `habitIdsCsv` TEXT NOT NULL,
                        `stepMinutesCsv` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `reward_vault_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `sourceKey` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `rewardText` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `isClaimed` INTEGER NOT NULL,
                        `claimedAt` INTEGER,
                        `memoryNote` TEXT NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE UNIQUE INDEX IF NOT EXISTS `index_reward_vault_entries_sourceKey`
                    ON `reward_vault_entries` (`sourceKey`)
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_9_10 = object : androidx.room.migration.Migration(9, 10) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN queuePosition INTEGER")
            }
        }

        val MIGRATION_10_11 = object : androidx.room.migration.Migration(10, 11) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reminder_schedules ADD COLUMN activeDaysMask INTEGER NOT NULL DEFAULT 127")
            }
        }

        /** Alisanliga ozel renk. Mevcut alisanliklar bos anahtarla (tema rengi) baslar; veri kaybi yok. */
        val MIGRATION_11_12 = object : androidx.room.migration.Migration(11, 12) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN colorKey TEXT NOT NULL DEFAULT ''")
            }
        }

        /** Tum gecisler sirayla. Yeni surum eklerken buraya da ekle; MigrationTest zinciri denetler. */
        val ALL_MIGRATIONS: Array<androidx.room.migration.Migration> = arrayOf(
            MIGRATION_1_2,
            MIGRATION_2_3,
            MIGRATION_3_4,
            MIGRATION_4_5,
            MIGRATION_5_6,
            MIGRATION_6_7,
            MIGRATION_7_8,
            MIGRATION_8_9,
            MIGRATION_9_10,
            MIGRATION_10_11,
            MIGRATION_11_12
        )

        @Volatile
        private var INSTANCE: KimlikIzDatabase? = null

        fun getInstance(context: Context): KimlikIzDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KimlikIzDatabase::class.java,
                    "kimlik_iz_offline.db"
                )
                    .addMigrations(*ALL_MIGRATIONS)
                    .build()
                    .also { INSTANCE = it }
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
