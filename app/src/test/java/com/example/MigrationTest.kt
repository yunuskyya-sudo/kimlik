package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.entity.HabitEntity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Eski her surumden (1..son) guncellemede veri kaybi olmadigini dogrular.
 * Baslangic semasi, uygulamanin ilk yayinindaki (d0cb228) tablolardir; ara surumler
 * uygulamanin kendi gecisleriyle uretilir. Room acilista son semayi ayrica denetler:
 * tek bir kolon veya dizin eksikse test hata verir.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class MigrationTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val migrations = KimlikIzDatabase.ALL_MIGRATIONS
    private val latestVersion = migrations.last().endVersion

    @Test
    fun `migration chain has no gaps`() {
        assertEquals(1, migrations.first().startVersion)
        migrations.forEach { assertEquals(it.startVersion + 1, it.endVersion) }
        migrations.toList().zipWithNext { a, b -> assertEquals(a.endVersion, b.startVersion) }

        val fresh = Room.inMemoryDatabaseBuilder(context, KimlikIzDatabase::class.java).build()
        try {
            assertEquals("Yeni sürüm için geçiş eklenmemiş", latestVersion, fresh.openHelper.writableDatabase.version)
        } finally {
            fresh.close()
        }
    }

    @Test
    fun `updating from every old version keeps all user data`() {
        for (version in 1 until latestVersion) {
            val name = "migration_$version.db"
            context.deleteDatabase(name)
            createDatabaseAt(version, name)
            assertDataSurvives(name, version)
            context.deleteDatabase(name)
        }
    }

    private fun createDatabaseAt(version: Int, name: String) {
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(name)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    V1_SCHEMA.forEach(db::execSQL)
                    V1_DATA.forEach(db::execSQL)
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val db = helper.writableDatabase
        migrations.filter { it.endVersion <= version }.forEach { it.migrate(db) }
        db.version = version
        helper.close()
    }

    private fun assertDataSurvives(name: String, from: Int) = runBlocking {
        val db = Room.databaseBuilder(context, KimlikIzDatabase::class.java, name)
            .addMigrations(*migrations)
            .allowMainThreadQueries()
            .build()
        try {
            val label = "Sürüm $from"
            val dao = db.habitDao()

            val identity = dao.getAllIdentitiesOnce().single()
            assertEquals(label, "Bilinçli Okur", identity.title)
            assertEquals(label, 42, identity.totalVotes)

            val habits = dao.getAllHabitsOnce().sortedBy { it.id }
            assertEquals(label, listOf("Kitap", "Sigara"), habits.map { it.title })
            val (book, smoking) = habits
            assertEquals(label, "1 sayfa oku", book.twoMinuteVersion)
            assertEquals(label, 1L, book.identityId)
            assertEquals(label, HabitType.BAD, smoking.type)
            // Yeni alanlarin varsayilani mevcut davranisi korur
            assertNull(label, book.targetValue)
            assertEquals(label, HabitEntity.ALL_DAYS_MASK, book.activeDaysMask)
            assertEquals(label, 7, book.frequencyPerWeek)
            assertNull(label, book.pauseStartEpochDay)
            assertNull(label, book.queuePosition)
            assertEquals(label, "", book.colorKey)

            val logs = dao.getAllLogsOnce().sortedBy { it.id }
            assertEquals(label, listOf(HabitLogStatus.FULL, HabitLogStatus.TWO_MINUTE, HabitLogStatus.AVOIDED), logs.map { it.status })
            assertEquals(label, listOf(20_000L, 20_001L, 20_001L), logs.map { it.dateEpochDay })

            assertEquals(label, 1, dao.getAllStacksOnce().size)
            assertEquals(label, 1, dao.getAllStagesOnce().size)
            assertEquals(label, "Ayşe", dao.getAllContractsOnce().single().partnerName)
            assertEquals(label, 1, dao.getAllScorecardItemsOnce().size)

            val awareness = db.awarenessDao()
            assertEquals(label, "Omuzlarım gevşedi", awareness.getAllEntriesOnce().single().emotionNote)
            assertEquals(label, 8, awareness.getAllEntryEmotionsOnce().single().intensity)
            assertEquals(label, "Bugün sakindim", awareness.getAllReflectionsOnce().single().content)

            db.openHelper.readableDatabase
                .query("SELECT label, activeDaysMask FROM reminder_schedules").use { c ->
                    c.moveToFirst()
                    assertEquals(label, "Kitap saati", c.getString(0))
                    assertEquals(label, 127, c.getInt(1))
                }
        } finally {
            db.close()
        }
    }

    private companion object {
        fun fk(column: String, table: String, onDelete: String) =
            "FOREIGN KEY(`$column`) REFERENCES `$table`(`id`) ON UPDATE NO ACTION ON DELETE $onDelete"

        const val ID = "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL"

        val V1_SCHEMA = listOf(
            "CREATE TABLE `identities` ($ID, `title` TEXT NOT NULL, `subtitle` TEXT NOT NULL, `iconKey` TEXT NOT NULL, " +
                "`totalVotes` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)",
            "CREATE UNIQUE INDEX `index_identities_title` ON `identities` (`title`)",

            "CREATE TABLE `habits` ($ID, `identityId` INTEGER, `type` TEXT NOT NULL, `title` TEXT NOT NULL, " +
                "`cueTimeMinute` INTEGER, `cueLocation` TEXT NOT NULL, `triggerEnvironmentNote` TEXT NOT NULL, " +
                "`temptationBundle` TEXT NOT NULL, `motivationRitual` TEXT NOT NULL, `avoidanceBenefitLabel` TEXT NOT NULL, " +
                "`twoMinuteVersion` TEXT NOT NULL, `currentStageIndex` INTEGER NOT NULL, `commitmentNote` TEXT NOT NULL, " +
                "`microRewardText` TEXT NOT NULL, `isArchived` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, " +
                fk("identityId", "identities", "SET NULL") + ")",
            "CREATE INDEX `index_habits_identityId` ON `habits` (`identityId`)",
            "CREATE INDEX `index_habits_isArchived_createdAt` ON `habits` (`isArchived`, `createdAt`)",

            "CREATE TABLE `habit_stacks` ($ID, `newHabitId` INTEGER NOT NULL, `anchorHabitId` INTEGER, " +
                "`anchorDescription` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                fk("newHabitId", "habits", "CASCADE") + ", " + fk("anchorHabitId", "habits", "SET NULL") + ")",
            "CREATE INDEX `index_habit_stacks_newHabitId` ON `habit_stacks` (`newHabitId`)",
            "CREATE INDEX `index_habit_stacks_anchorHabitId` ON `habit_stacks` (`anchorHabitId`)",

            "CREATE TABLE `habit_stages` ($ID, `habitId` INTEGER NOT NULL, `stageOrder` INTEGER NOT NULL, " +
                "`label` TEXT NOT NULL, `actionDescription` TEXT NOT NULL, " + fk("habitId", "habits", "CASCADE") + ")",
            "CREATE UNIQUE INDEX `index_habit_stages_habitId_stageOrder` ON `habit_stages` (`habitId`, `stageOrder`)",

            "CREATE TABLE `habit_logs` ($ID, `habitId` INTEGER NOT NULL, `dateEpochDay` INTEGER NOT NULL, " +
                "`status` TEXT NOT NULL, `votesEarned` INTEGER NOT NULL, `perceivedDifficulty` INTEGER NOT NULL, " +
                "`completedAt` INTEGER NOT NULL, " + fk("habitId", "habits", "CASCADE") + ")",
            "CREATE UNIQUE INDEX `index_habit_logs_habitId_dateEpochDay` ON `habit_logs` (`habitId`, `dateEpochDay`)",
            "CREATE INDEX `index_habit_logs_dateEpochDay` ON `habit_logs` (`dateEpochDay`)",

            "CREATE TABLE `contracts` ($ID, `habitId` INTEGER NOT NULL, `partnerName` TEXT NOT NULL, " +
                "`commitmentStatement` TEXT NOT NULL, `consequenceNote` TEXT NOT NULL, `signedAt` INTEGER NOT NULL, " +
                fk("habitId", "habits", "CASCADE") + ")",
            "CREATE INDEX `index_contracts_habitId` ON `contracts` (`habitId`)",

            "CREATE TABLE `scorecard_items` ($ID, `behavior` TEXT NOT NULL, `rating` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)",

            "CREATE TABLE `activities` ($ID, `name` TEXT NOT NULL, `usageCount` INTEGER NOT NULL, `lastUsedAt` INTEGER NOT NULL)",
            "CREATE UNIQUE INDEX `index_activities_name` ON `activities` (`name`)",
            "CREATE INDEX `index_activities_lastUsedAt` ON `activities` (`lastUsedAt`)",

            "CREATE TABLE `emotions` ($ID, `name` TEXT NOT NULL, `valence` INTEGER NOT NULL, `isDefault` INTEGER NOT NULL, " +
                "`usageCount` INTEGER NOT NULL, `lastUsedAt` INTEGER NOT NULL)",
            "CREATE UNIQUE INDEX `index_emotions_name` ON `emotions` (`name`)",
            "CREATE INDEX `index_emotions_lastUsedAt` ON `emotions` (`lastUsedAt`)",

            "CREATE TABLE `thought_categories` ($ID, `name` TEXT NOT NULL, `description` TEXT NOT NULL)",
            "CREATE UNIQUE INDEX `index_thought_categories_name` ON `thought_categories` (`name`)",

            "CREATE TABLE `automatic_thoughts` ($ID, `text` TEXT NOT NULL, `categoryId` INTEGER, `usageCount` INTEGER NOT NULL, " +
                "`lastUsedAt` INTEGER NOT NULL, " + fk("categoryId", "thought_categories", "SET NULL") + ")",
            "CREATE UNIQUE INDEX `index_automatic_thoughts_text` ON `automatic_thoughts` (`text`)",
            "CREATE INDEX `index_automatic_thoughts_categoryId` ON `automatic_thoughts` (`categoryId`)",
            "CREATE INDEX `index_automatic_thoughts_lastUsedAt` ON `automatic_thoughts` (`lastUsedAt`)",

            "CREATE TABLE `awareness_entries` ($ID, `createdAt` INTEGER NOT NULL, `activityId` INTEGER, " +
                "`activityCustomText` TEXT NOT NULL, `emotionNote` TEXT NOT NULL, `overallIntensity` INTEGER NOT NULL, " +
                "`thoughtId` INTEGER, `thoughtCustomText` TEXT NOT NULL, `thoughtCategoryId` INTEGER, `thoughtNote` TEXT NOT NULL, " +
                "`linkedHabitId` INTEGER, `linkedIdentityId` INTEGER, `isUrgeTriggered` INTEGER NOT NULL, " +
                listOf(
                    fk("activityId", "activities", "SET NULL"),
                    fk("thoughtId", "automatic_thoughts", "SET NULL"),
                    fk("thoughtCategoryId", "thought_categories", "SET NULL"),
                    fk("linkedHabitId", "habits", "SET NULL"),
                    fk("linkedIdentityId", "identities", "SET NULL")
                ).joinToString(", ") + ")",
            "CREATE INDEX `index_awareness_entries_createdAt` ON `awareness_entries` (`createdAt`)",
            "CREATE INDEX `index_awareness_entries_activityId` ON `awareness_entries` (`activityId`)",
            "CREATE INDEX `index_awareness_entries_thoughtId` ON `awareness_entries` (`thoughtId`)",
            "CREATE INDEX `index_awareness_entries_thoughtCategoryId` ON `awareness_entries` (`thoughtCategoryId`)",
            "CREATE INDEX `index_awareness_entries_linkedHabitId` ON `awareness_entries` (`linkedHabitId`)",
            "CREATE INDEX `index_awareness_entries_linkedIdentityId` ON `awareness_entries` (`linkedIdentityId`)",
            "CREATE VIRTUAL TABLE `awareness_entries_fts` USING FTS4(`activityCustomText` TEXT NOT NULL, `emotionNote` TEXT NOT NULL, " +
                "`thoughtCustomText` TEXT NOT NULL, `thoughtNote` TEXT NOT NULL, content=`awareness_entries`)",

            "CREATE TABLE `entry_emotions` (`entryId` INTEGER NOT NULL, `emotionId` INTEGER NOT NULL, `intensity` INTEGER NOT NULL, " +
                "PRIMARY KEY(`entryId`, `emotionId`), " + fk("entryId", "awareness_entries", "CASCADE") + ", " +
                fk("emotionId", "emotions", "CASCADE") + ")",
            "CREATE INDEX `index_entry_emotions_entryId` ON `entry_emotions` (`entryId`)",
            "CREATE INDEX `index_entry_emotions_emotionId` ON `entry_emotions` (`emotionId`)",

            "CREATE TABLE `reminder_schedules` ($ID, `mode` TEXT NOT NULL, `habitId` INTEGER, `label` TEXT NOT NULL, " +
                "`startMinute` INTEGER NOT NULL, `endMinute` INTEGER NOT NULL, `intervalMinutes` INTEGER NOT NULL, " +
                "`fixedMinutesCsv` TEXT NOT NULL, `randomCountPerDay` INTEGER NOT NULL, `minGapMinutes` INTEGER NOT NULL, " +
                "`quietStartMinute` INTEGER NOT NULL, `quietEndMinute` INTEGER NOT NULL, `quietDaysMask` INTEGER NOT NULL, " +
                "`isEnabled` INTEGER NOT NULL, " + fk("habitId", "habits", "CASCADE") + ")",
            "CREATE INDEX `index_reminder_schedules_habitId` ON `reminder_schedules` (`habitId`)",
            "CREATE INDEX `index_reminder_schedules_mode_isEnabled` ON `reminder_schedules` (`mode`, `isEnabled`)",

            "CREATE TABLE `reflection_notes` ($ID, `dateEpochDay` INTEGER NOT NULL, `content` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL)",
            "CREATE UNIQUE INDEX `index_reflection_notes_dateEpochDay` ON `reflection_notes` (`dateEpochDay`)"
        )

        val V1_DATA = listOf(
            "INSERT INTO identities VALUES (1, 'Bilinçli Okur', '', 'menu_book', 42, 1000)",
            "INSERT INTO habits VALUES (1, 1, 'GOOD', 'Kitap', 1230, 'Salon', '', '', '', '', '1 sayfa oku', 1, '', '', 0, 1000)",
            "INSERT INTO habits VALUES (2, NULL, 'BAD', 'Sigara', NULL, '', 'Balkon', '', '', '80 TL', '', 1, 'Söz', '', 0, 2000)",
            "INSERT INTO habit_logs VALUES (1, 1, 20000, 'FULL', 1, 2, 5000)",
            "INSERT INTO habit_logs VALUES (2, 1, 20001, 'TWO_MINUTE', 1, 2, 6000)",
            "INSERT INTO habit_logs VALUES (3, 2, 20001, 'AVOIDED', 1, 2, 7000)",
            "INSERT INTO habit_stacks VALUES (1, 1, NULL, 'Kahveden sonra', 1000)",
            "INSERT INTO habit_stages VALUES (1, 1, 1, 'Çok kolay', '1 sayfa')",
            "INSERT INTO contracts VALUES (1, 2, 'Ayşe', 'Bırakıyorum', '', 1000)",
            "INSERT INTO scorecard_items VALUES (1, 'Sabah telefon', 'NEGATIVE', 1000)",
            "INSERT INTO emotions VALUES (1, 'Huzur', 1, 1, 3, 1000)",
            "INSERT INTO awareness_entries VALUES (1, 3000, NULL, 'Mola', 'Omuzlarım gevşedi', 5, NULL, '', NULL, '', 1, 1, 0)",
            "INSERT INTO entry_emotions VALUES (1, 1, 8)",
            "INSERT INTO reminder_schedules VALUES (1, 'HABIT', 1, 'Kitap saati', 540, 1320, 120, '1230', 4, 60, 1350, 480, 0, 1)",
            "INSERT INTO reflection_notes VALUES (1, 20000, 'Bugün sakindim', 4000)"
        )
    }
}
