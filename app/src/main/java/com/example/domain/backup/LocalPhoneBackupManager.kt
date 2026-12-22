package com.example.domain.backup

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.example.data.local.DefaultCatalogSeeder
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.ReminderMode
import com.example.data.local.ScorecardRating
import com.example.data.local.entity.ActivityTagEntity
import com.example.data.local.entity.AutomaticThoughtEntity
import com.example.data.local.entity.AwarenessEntryEntity
import com.example.data.local.entity.ContractEntity
import com.example.data.local.entity.EmotionEntity
import com.example.data.local.entity.EntryEmotionCrossRef
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.HabitStackEntity
import com.example.data.local.entity.HabitStageEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.PersonalNoteEntity
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.data.local.entity.ReminderScheduleEntity
import com.example.data.local.entity.ScorecardItemEntity
import com.example.data.local.entity.ThoughtCategoryEntity
import com.example.data.preferences.AppColorPalette
import com.example.data.preferences.CardDesignStyle
import com.example.data.preferences.HabitLayoutStyle
import com.example.data.preferences.HabitVisualStyle
import com.example.data.preferences.LevelEffectsMode
import com.example.data.preferences.TodayCardStyle
import com.example.data.preferences.ThemePreference
import com.example.data.preferences.UserPreferencesStore
import com.example.notification.RescheduleRemindersWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class LocalBackupInfo(
    val fileName: String,
    val absolutePath: String,
    val createdAtMillis: Long,
    val sizeBytes: Long,
    val isAutomatic: Boolean,
    val habitCount: Int,
    val awarenessCount: Int,
    val identityCount: Int
)

data class RestoreSummary(
    val identitiesCount: Int,
    val habitsCount: Int,
    val habitLogsCount: Int,
    val awarenessCount: Int,
    /** Yalnizca belirli alanlari degistiren guncelleme dosyasi mi (tam geri yukleme degil)? */
    val isUpdate: Boolean = false
)

/**
 * %100 cihaz-ici, sifir depolama izni gerektiren yerel telefon yedekleme ve geri yukleme motoru.
 * - Uygulama-ozel yedek klasorunde (externalFilesDir/backups) son 7 yedegi saklar.
 * - Android SAF (CreateDocument / OpenDocument) ile kullanicinin telefonundaki Indirilenler / Belgeler
 *   klasorune dogrudan JSON yedek kaydedip geri yukleyebilir.
 */
object LocalPhoneBackupManager {

    private const val SCHEMA_VERSION = 1
    const val MAX_LOCAL_BACKUPS = 7

    fun getBackupDirectory(context: Context): File {
        val base = context.getExternalFilesDir("backups") ?: File(context.filesDir, "backups")
        if (!base.exists()) base.mkdirs()
        return base
    }

    fun suggestedFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "KimlikIz_Yedek_$stamp.json"
    }

    suspend fun createLocalPhoneBackup(
        context: Context,
        database: KimlikIzDatabase,
        preferencesStore: UserPreferencesStore,
        isAutomatic: Boolean
    ): Result<LocalBackupInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val payload = buildBackupJson(context, database, preferencesStore, now, isAutomatic)
            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date(now))
            val prefix = if (isAutomatic) "oto" else "manuel"
            val dir = getBackupDirectory(context)
            var file = File(dir, "kimlikiz_${prefix}_$stamp.json")
            var seq = 1
            while (file.exists()) {
                file = File(dir, "kimlikiz_${prefix}_${stamp}_$seq.json")
                seq++
            }
            file.writeText(payload.toString(2), Charsets.UTF_8)
            preferencesStore.setLastBackupAtMillis(now)
            pruneOldBackups(context)
            parseBackupInfo(file)
        }
    }

    suspend fun writeBackupToUri(
        context: Context,
        uri: Uri,
        database: KimlikIzDatabase,
        preferencesStore: UserPreferencesStore
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val now = System.currentTimeMillis()
            val payload = buildBackupJson(context, database, preferencesStore, now, isAutomatic = false)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(payload.toString(2).toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("Dosya yazma akışı açılamadı.")
            preferencesStore.setLastBackupAtMillis(now)
        }
    }

    suspend fun listLocalBackups(context: Context): List<LocalBackupInfo> = withContext(Dispatchers.IO) {
        val dir = getBackupDirectory(context)
        dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
            ?.mapNotNull { file -> runCatching { parseBackupInfo(file) }.getOrNull() }
            ?: emptyList()
    }

    suspend fun deleteLocalBackup(filePath: String): Boolean = withContext(Dispatchers.IO) {
        runCatching { File(filePath).delete() }.getOrDefault(false)
    }

    fun shareLocalBackupFile(context: Context, filePath: String): Result<Unit> = runCatching {
        val file = File(filePath)
        require(file.exists()) { "Yedek dosyası bulunamadı." }
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_SUBJECT, "Kimlik & İz — Telefon Yedeği (${file.name})")
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Telefon Yedeğini Paylaş / Kaydet").apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
        context.startActivity(chooser)
    }

    suspend fun restoreFromFile(
        context: Context,
        filePath: String,
        database: KimlikIzDatabase,
        preferencesStore: UserPreferencesStore
    ): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(filePath)
            require(file.exists()) { "Seçilen yedek dosyası bulunamadı." }
            val jsonText = file.readText(Charsets.UTF_8)
            restoreFromJsonString(context, jsonText, database, preferencesStore)
        }
    }

    suspend fun restoreFromUri(
        context: Context,
        uri: Uri,
        database: KimlikIzDatabase,
        preferencesStore: UserPreferencesStore
    ): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val jsonText = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Yedek dosyası okunamadı.")
            restoreFromJsonString(context, jsonText, database, preferencesStore)
        }
    }

    private fun pruneOldBackups(context: Context) {
        val dir = getBackupDirectory(context)
        val files = dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.sortedWith(compareByDescending<File> { it.lastModified() }.thenByDescending { it.name })
            ?: return
        if (files.size > MAX_LOCAL_BACKUPS) {
            files.drop(MAX_LOCAL_BACKUPS).forEach { it.delete() }
        }
    }

    private fun parseBackupInfo(file: File): LocalBackupInfo {
        val raw = file.readText(Charsets.UTF_8)
        val json = JSONObject(raw)
        val meta = json.optJSONObject("meta")
        return LocalBackupInfo(
            fileName = file.name,
            absolutePath = file.absolutePath,
            createdAtMillis = meta?.optLong("exportedAtMillis", file.lastModified()) ?: file.lastModified(),
            sizeBytes = file.length(),
            isAutomatic = meta?.optBoolean("isAutomatic", file.name.contains("_oto_"))
                ?: file.name.contains("_oto_"),
            habitCount = json.optJSONArray("habits")?.length() ?: 0,
            awarenessCount = json.optJSONArray("awareness_entries")?.length() ?: 0,
            identityCount = json.optJSONArray("identities")?.length() ?: 0
        )
    }

    private suspend fun buildBackupJson(
        context: Context,
        database: KimlikIzDatabase,
        preferencesStore: UserPreferencesStore,
        nowMillis: Long,
        isAutomatic: Boolean
    ): JSONObject {
        val habitDao = database.habitDao()
        val awarenessDao = database.awarenessDao()
        val reminderDao = database.reminderDao()
        val prefs = preferencesStore.preferencesFlow.first()

        val root = JSONObject()
        root.put(
            "meta",
            JSONObject().apply {
                put("appName", "Kimlik & İz")
                put("schemaVersion", SCHEMA_VERSION)
                put("exportedAtMillis", nowMillis)
                put("isAutomatic", isAutomatic)
            }
        )

        root.put(
            "preferences",
            JSONObject().apply {
                put("themePreference", prefs.themePreference.name)
                put("colorPalette", prefs.colorPalette.name)
                put("habitLayoutStyle", prefs.habitLayoutStyle.name)
                put("cardDesignStyle", prefs.cardDesignStyle.name)
                put("habitVisualStyle", prefs.habitVisualStyle.name)
                put("todayCardStyle", prefs.todayCardStyle.name)
                put("levelEffects", prefs.levelEffects.name)
                put("dynamicColorEnabled", prefs.dynamicColorEnabled)
                put("screenPrivacyEnabled", prefs.screenPrivacyEnabled)
                put("hapticFeedbackEnabled", prefs.hapticFeedbackEnabled)
                put("defaultSnoozeMinutes", prefs.defaultSnoozeMinutes)
            }
        )

        val photoBase64 = ProfilePhotoStorage.encodeExistingToBase64(context, prefs.profilePhotoPath.orEmpty())
        root.put(
            "profile",
            JSONObject().apply {
                put("displayName", prefs.displayName)
                if (!photoBase64.isNullOrBlank()) {
                    put("profilePhotoBase64", photoBase64)
                }
            }
        )

        root.put("identities", JSONArray().apply {
            habitDao.getAllIdentitiesOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("subtitle", item.subtitle)
                    put("iconKey", item.iconKey)
                    put("totalVotes", item.totalVotes)
                    put("createdAt", item.createdAt)
                })
            }
        })

        root.put("habits", JSONArray().apply {
            habitDao.getAllHabitsOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("identityId", item.identityId ?: JSONObject.NULL)
                    put("type", item.type.name)
                    put("title", item.title)
                    put("cueTimeMinute", item.cueTimeMinute ?: JSONObject.NULL)
                    put("cueLocation", item.cueLocation)
                    put("triggerEnvironmentNote", item.triggerEnvironmentNote)
                    put("temptationBundle", item.temptationBundle)
                    put("motivationRitual", item.motivationRitual)
                    put("avoidanceBenefitLabel", item.avoidanceBenefitLabel)
                    put("twoMinuteVersion", item.twoMinuteVersion)
                    put("currentStageIndex", item.currentStageIndex)
                    put("commitmentNote", item.commitmentNote)
                    put("microRewardText", item.microRewardText)
                    put("promptQuestion", item.promptQuestion)
                    put("targetValue", item.targetValue ?: JSONObject.NULL)
                    put("targetUnit", item.targetUnit)
                    put("frequencyPerWeek", item.frequencyPerWeek)
                    put("activeDaysMask", item.activeDaysMask)
                    put("drivingReasons", item.drivingReasons)
                    put("obstaclePlan", item.obstaclePlan)
                    put("iconKey", item.iconKey)
                    put("colorKey", item.colorKey)
                    put("isArchived", item.isArchived)
                    put("createdAt", item.createdAt)
                    put("queuePosition", item.queuePosition ?: JSONObject.NULL)
                })
            }
        })

        root.put("habit_stacks", JSONArray().apply {
            habitDao.getAllStacksOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("newHabitId", item.newHabitId)
                    put("anchorHabitId", item.anchorHabitId ?: JSONObject.NULL)
                    put("anchorDescription", item.anchorDescription)
                    put("createdAt", item.createdAt)
                })
            }
        })

        root.put("habit_stages", JSONArray().apply {
            habitDao.getAllStagesOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("habitId", item.habitId)
                    put("stageOrder", item.stageOrder)
                    put("label", item.label)
                    put("actionDescription", item.actionDescription)
                })
            }
        })

        root.put("habit_logs", JSONArray().apply {
            habitDao.getAllLogsOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("habitId", item.habitId)
                    put("dateEpochDay", item.dateEpochDay)
                    put("status", item.status.name)
                    put("votesEarned", item.votesEarned)
                    put("perceivedDifficulty", item.perceivedDifficulty)
                    put("measuredValue", item.measuredValue ?: JSONObject.NULL)
                    put("note", item.note)
                    put("completedAt", item.completedAt)
                })
            }
        })

        root.put("contracts", JSONArray().apply {
            habitDao.getAllContractsOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("habitId", item.habitId)
                    put("partnerName", item.partnerName)
                    put("commitmentStatement", item.commitmentStatement)
                    put("consequenceNote", item.consequenceNote)
                    put("signedAt", item.signedAt)
                })
            }
        })

        root.put("scorecard_items", JSONArray().apply {
            habitDao.getAllScorecardItemsOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("behavior", item.behavior)
                    put("rating", item.rating.name)
                    put("createdAt", item.createdAt)
                })
            }
        })

        root.put("activities", JSONArray().apply {
            awarenessDao.getAllActivitiesOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("usageCount", item.usageCount)
                    put("lastUsedAt", item.lastUsedAt)
                })
            }
        })

        root.put("emotions", JSONArray().apply {
            awarenessDao.getAllEmotionsOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("valence", item.valence)
                    put("isDefault", item.isDefault)
                    put("usageCount", item.usageCount)
                    put("lastUsedAt", item.lastUsedAt)
                })
            }
        })

        root.put("thought_categories", JSONArray().apply {
            awarenessDao.getAllThoughtCategoriesOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("name", item.name)
                    put("description", item.description)
                })
            }
        })

        root.put("automatic_thoughts", JSONArray().apply {
            awarenessDao.getAllThoughtsOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("text", item.text)
                    put("categoryId", item.categoryId ?: JSONObject.NULL)
                    put("usageCount", item.usageCount)
                    put("lastUsedAt", item.lastUsedAt)
                })
            }
        })

        root.put("awareness_entries", JSONArray().apply {
            awarenessDao.getAllEntriesOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("createdAt", item.createdAt)
                    put("activityId", item.activityId ?: JSONObject.NULL)
                    put("activityCustomText", item.activityCustomText)
                    put("emotionNote", item.emotionNote)
                    put("overallIntensity", item.overallIntensity)
                    put("thoughtId", item.thoughtId ?: JSONObject.NULL)
                    put("thoughtCustomText", item.thoughtCustomText)
                    put("thoughtCategoryId", item.thoughtCategoryId ?: JSONObject.NULL)
                    put("thoughtNote", item.thoughtNote)
                    put("linkedHabitId", item.linkedHabitId ?: JSONObject.NULL)
                    put("linkedIdentityId", item.linkedIdentityId ?: JSONObject.NULL)
                    put("isUrgeTriggered", item.isUrgeTriggered)
                })
            }
        })

        root.put("entry_emotions", JSONArray().apply {
            awarenessDao.getAllEntryEmotionsOnce().forEach { item ->
                put(JSONObject().apply {
                    put("entryId", item.entryId)
                    put("emotionId", item.emotionId)
                    put("intensity", item.intensity)
                })
            }
        })

        root.put("reflection_notes", JSONArray().apply {
            awarenessDao.getAllReflectionsOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("dateEpochDay", item.dateEpochDay)
                    put("content", item.content)
                    put("updatedAt", item.updatedAt)
                })
            }
        })

        root.put("reminder_schedules", JSONArray().apply {
            reminderDao.getAllSchedulesOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("mode", item.mode.name)
                    put("habitId", item.habitId ?: JSONObject.NULL)
                    put("label", item.label)
                    put("startMinute", item.startMinute)
                    put("endMinute", item.endMinute)
                    put("intervalMinutes", item.intervalMinutes)
                    put("fixedMinutesCsv", item.fixedMinutesCsv)
                    put("randomCountPerDay", item.randomCountPerDay)
                    put("minGapMinutes", item.minGapMinutes)
                    put("quietStartMinute", item.quietStartMinute)
                    put("quietEndMinute", item.quietEndMinute)
                    put("quietDaysMask", item.quietDaysMask)
                    put("activeDaysMask", item.activeDaysMask)
                    put("isEnabled", item.isEnabled)
                })
            }
        })

        root.put("personal_notes", JSONArray().apply {
            database.planAndReviewDao().getAllNotesOnce().forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("content", item.content)
                    put("category", item.category)
                    put("isPinned", item.isPinned)
                    put("updatedAt", item.updatedAt)
                    put("createdAt", item.createdAt)
                })
            }
        })

        return root
    }

    suspend fun restoreFromJsonText(
        context: Context,
        jsonText: String,
        database: KimlikIzDatabase,
        preferencesStore: UserPreferencesStore
    ): Result<RestoreSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val cleaned = jsonText.removePrefix("\uFEFF").trim()
            if (cleaned.isBlank()) {
                error("Yapıştırılan yedek metni boş.")
            }
            restoreFromJsonString(context, cleaned, database, preferencesStore)
        }
    }

    private suspend fun restoreFromJsonString(
        context: Context,
        jsonText: String,
        database: KimlikIzDatabase,
        preferencesStore: UserPreferencesStore
    ): RestoreSummary {
        val root = JSONObject(jsonText)
        if (BackupUpdateApplier.isUpdate(root)) {
            // Geri donulebilsin: once bugunku hal telefona yedeklenir
            createLocalPhoneBackup(context, database, preferencesStore, isAutomatic = true).getOrThrow()
            return BackupUpdateApplier.apply(root, database)
        }
        val meta = root.optJSONObject("meta")
            ?: error("Geçersiz yedek dosyası: 'meta' bilgisi bulunamadı.")
        require(meta.optInt("schemaVersion", 0) >= 1) {
            "Desteklenmeyen yedek sürümü."
        }

        val identities = root.optJSONArray("identities").toList { o ->
            IdentityEntity(
                id = o.getLong("id"),
                title = o.getString("title"),
                subtitle = o.optString("subtitle", ""),
                iconKey = o.optString("iconKey", "spa"),
                totalVotes = o.optInt("totalVotes", 0),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
        val habits = root.optJSONArray("habits").toList { o ->
            HabitEntity(
                id = o.getLong("id"),
                identityId = o.optNullableLong("identityId"),
                type = runCatching { HabitType.valueOf(o.getString("type")) }.getOrDefault(HabitType.GOOD),
                title = o.getString("title"),
                cueTimeMinute = o.optNullableInt("cueTimeMinute"),
                cueLocation = o.optString("cueLocation", ""),
                triggerEnvironmentNote = o.optString("triggerEnvironmentNote", ""),
                temptationBundle = o.optString("temptationBundle", ""),
                motivationRitual = o.optString("motivationRitual", ""),
                avoidanceBenefitLabel = o.optString("avoidanceBenefitLabel", ""),
                twoMinuteVersion = o.optString("twoMinuteVersion", ""),
                currentStageIndex = o.optInt("currentStageIndex", 1),
                commitmentNote = o.optString("commitmentNote", ""),
                microRewardText = o.optString("microRewardText", ""),
                promptQuestion = o.optString("promptQuestion", ""),
                targetValue = o.optNullableDouble("targetValue"),
                targetUnit = o.optString("targetUnit", ""),
                frequencyPerWeek = o.optInt("frequencyPerWeek", 7),
                activeDaysMask = o.optInt("activeDaysMask", HabitEntity.ALL_DAYS_MASK),
                drivingReasons = o.optString("drivingReasons", ""),
                obstaclePlan = o.optString("obstaclePlan", ""),
                iconKey = o.optString("iconKey", ""),
                colorKey = o.optString("colorKey", ""),
                isArchived = o.optBoolean("isArchived", false),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                queuePosition = o.optNullableInt("queuePosition")
            )
        }
        val stacks = root.optJSONArray("habit_stacks").toList { o ->
            HabitStackEntity(
                id = o.getLong("id"),
                newHabitId = o.getLong("newHabitId"),
                anchorHabitId = o.optNullableLong("anchorHabitId"),
                anchorDescription = o.optString("anchorDescription", ""),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
        val stages = root.optJSONArray("habit_stages").toList { o ->
            HabitStageEntity(
                id = o.getLong("id"),
                habitId = o.getLong("habitId"),
                stageOrder = o.getInt("stageOrder"),
                label = o.optString("label", ""),
                actionDescription = o.optString("actionDescription", "")
            )
        }
        val habitLogs = root.optJSONArray("habit_logs").toList { o ->
            HabitLogEntity(
                id = o.getLong("id"),
                habitId = o.getLong("habitId"),
                dateEpochDay = o.getLong("dateEpochDay"),
                status = runCatching { HabitLogStatus.valueOf(o.getString("status")) }.getOrDefault(HabitLogStatus.FULL),
                votesEarned = o.optInt("votesEarned", 1),
                perceivedDifficulty = o.optInt("perceivedDifficulty", 2),
                measuredValue = o.optNullableDouble("measuredValue"),
                note = o.optString("note", ""),
                completedAt = o.optLong("completedAt", System.currentTimeMillis())
            )
        }
        val contracts = root.optJSONArray("contracts").toList { o ->
            ContractEntity(
                id = o.getLong("id"),
                habitId = o.getLong("habitId"),
                partnerName = o.optString("partnerName", ""),
                commitmentStatement = o.optString("commitmentStatement", ""),
                consequenceNote = o.optString("consequenceNote", ""),
                signedAt = o.optLong("signedAt", System.currentTimeMillis())
            )
        }
        val scorecardItems = root.optJSONArray("scorecard_items").toList { o ->
            ScorecardItemEntity(
                id = o.getLong("id"),
                behavior = o.getString("behavior"),
                rating = runCatching { ScorecardRating.valueOf(o.getString("rating")) }.getOrDefault(ScorecardRating.NEUTRAL),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }
        val activities = root.optJSONArray("activities").toList { o ->
            ActivityTagEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                usageCount = o.optInt("usageCount", 0),
                lastUsedAt = o.optLong("lastUsedAt", 0L)
            )
        }
        val emotions = root.optJSONArray("emotions").toList { o ->
            EmotionEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                valence = o.optInt("valence", 0),
                isDefault = o.optBoolean("isDefault", false),
                usageCount = o.optInt("usageCount", 0),
                lastUsedAt = o.optLong("lastUsedAt", 0L)
            )
        }
        val thoughtCategories = root.optJSONArray("thought_categories").toList { o ->
            ThoughtCategoryEntity(
                id = o.getLong("id"),
                name = o.getString("name"),
                description = o.optString("description", "")
            )
        }
        val thoughts = root.optJSONArray("automatic_thoughts").toList { o ->
            AutomaticThoughtEntity(
                id = o.getLong("id"),
                text = o.getString("text"),
                categoryId = o.optNullableLong("categoryId"),
                usageCount = o.optInt("usageCount", 0),
                lastUsedAt = o.optLong("lastUsedAt", 0L)
            )
        }
        val awarenessEntries = root.optJSONArray("awareness_entries").toList { o ->
            AwarenessEntryEntity(
                id = o.getLong("id"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                activityId = o.optNullableLong("activityId"),
                activityCustomText = o.optString("activityCustomText", ""),
                emotionNote = o.optString("emotionNote", ""),
                overallIntensity = o.optInt("overallIntensity", 5),
                thoughtId = o.optNullableLong("thoughtId"),
                thoughtCustomText = o.optString("thoughtCustomText", ""),
                thoughtCategoryId = o.optNullableLong("thoughtCategoryId"),
                thoughtNote = o.optString("thoughtNote", ""),
                linkedHabitId = o.optNullableLong("linkedHabitId"),
                linkedIdentityId = o.optNullableLong("linkedIdentityId"),
                isUrgeTriggered = o.optBoolean("isUrgeTriggered", false)
            )
        }
        val entryEmotions = root.optJSONArray("entry_emotions").toList { o ->
            EntryEmotionCrossRef(
                entryId = o.getLong("entryId"),
                emotionId = o.getLong("emotionId"),
                intensity = o.optInt("intensity", 5)
            )
        }
        val reflections = root.optJSONArray("reflection_notes").toList { o ->
            ReflectionNoteEntity(
                id = o.getLong("id"),
                dateEpochDay = o.getLong("dateEpochDay"),
                content = o.optString("content", ""),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }
        val schedules = root.optJSONArray("reminder_schedules").toList { o ->
            ReminderScheduleEntity(
                id = o.getLong("id"),
                mode = runCatching { ReminderMode.valueOf(o.getString("mode")) }.getOrDefault(ReminderMode.AWARENESS_INTERVAL),
                habitId = o.optNullableLong("habitId"),
                label = o.optString("label", ""),
                startMinute = o.optInt("startMinute", 9 * 60),
                endMinute = o.optInt("endMinute", 22 * 60),
                intervalMinutes = o.optInt("intervalMinutes", 120),
                fixedMinutesCsv = o.optString("fixedMinutesCsv", "600,840,1140"),
                randomCountPerDay = o.optInt("randomCountPerDay", 4),
                minGapMinutes = o.optInt("minGapMinutes", 60),
                quietStartMinute = o.optInt("quietStartMinute", 22 * 60 + 30),
                quietEndMinute = o.optInt("quietEndMinute", 8 * 60),
                quietDaysMask = o.optInt("quietDaysMask", 0),
                activeDaysMask = o.optInt("activeDaysMask", 127),
                isEnabled = o.optBoolean("isEnabled", false)
            )
        }
        val personalNotes = root.optJSONArray("personal_notes").toList { o ->
            PersonalNoteEntity(
                id = o.getLong("id"),
                title = o.optString("title", ""),
                content = o.optString("content", ""),
                category = o.optString("category", "Genel"),
                isPinned = o.optBoolean("isPinned", false),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                createdAt = o.optLong("createdAt", System.currentTimeMillis())
            )
        }

        // Yabanci anahtar (FK) butunlugunu koru: bozuk veya eski yedeklerde
        // kopuk referanslarin SQLiteConstraintException ile uygulamayi cokertmesini onle
        val identityIds = identities.map { it.id }.toSet()
        val safeHabits = habits.map { h ->
            if (h.identityId != null && h.identityId !in identityIds) h.copy(identityId = null) else h
        }
        val habitIds = safeHabits.map { it.id }.toSet()
        val activityIds = activities.map { it.id }.toSet()
        val emotionIds = emotions.map { it.id }.toSet()
        val thoughtCategoryIds = thoughtCategories.map { it.id }.toSet()
        val safeThoughts = thoughts.map { t ->
            if (t.categoryId != null && t.categoryId !in thoughtCategoryIds) t.copy(categoryId = null) else t
        }
        val thoughtIds = safeThoughts.map { it.id }.toSet()
        val safeStacks = stacks
            .filter { it.newHabitId in habitIds }
            .map { s ->
                if (s.anchorHabitId != null && s.anchorHabitId !in habitIds) s.copy(anchorHabitId = null) else s
            }
        val safeStages = stages.filter { it.habitId in habitIds }
        val safeHabitLogs = habitLogs.filter { it.habitId in habitIds }
        val safeContracts = contracts.filter { it.habitId in habitIds }
        val safeAwarenessEntries = awarenessEntries.map { e ->
            e.copy(
                activityId = e.activityId?.takeIf { it in activityIds },
                thoughtId = e.thoughtId?.takeIf { it in thoughtIds },
                thoughtCategoryId = e.thoughtCategoryId?.takeIf { it in thoughtCategoryIds },
                linkedHabitId = e.linkedHabitId?.takeIf { it in habitIds },
                linkedIdentityId = e.linkedIdentityId?.takeIf { it in identityIds }
            )
        }
        val entryIds = safeAwarenessEntries.map { it.id }.toSet()
        val safeEntryEmotions = entryEmotions.filter { it.entryId in entryIds && it.emotionId in emotionIds }
        val safeSchedules = schedules.map { s ->
            if (s.habitId != null && s.habitId !in habitIds) s.copy(habitId = null) else s
        }

        val habitDao = database.habitDao()
        val awarenessDao = database.awarenessDao()
        val reminderDao = database.reminderDao()
        val planDao = database.planAndReviewDao()

        database.withTransaction {
            // Once cocuk tablolar, sonra ebeveyn tablolar silinir
            awarenessDao.clearAllEntryEmotions()
            awarenessDao.clearAllAwarenessEntries()
            awarenessDao.clearAllReflections()
            reminderDao.clearAllSchedules()
            habitDao.clearAllContracts()
            habitDao.clearAllHabitLogs()
            habitDao.clearAllHabitStages()
            habitDao.clearAllHabitStacks()
            habitDao.clearAllHabits()
            habitDao.clearAllIdentities()
            habitDao.clearAllScorecardItems()
            planDao.clearAllNotes()
            awarenessDao.clearAllThoughts()
            awarenessDao.clearAllThoughtCategories()
            awarenessDao.clearAllEmotions()
            awarenessDao.clearAllActivities()

            // Simdi ebeveyn -> cocuk sirasiyla orijinal ID'lerle geri yuklenir
            if (activities.isNotEmpty()) awarenessDao.insertActivitiesReplace(activities)
            if (emotions.isNotEmpty()) awarenessDao.insertEmotionsReplace(emotions)
            if (thoughtCategories.isNotEmpty()) awarenessDao.insertThoughtCategoriesReplace(thoughtCategories)
            if (safeThoughts.isNotEmpty()) awarenessDao.insertThoughtsReplace(safeThoughts)
            if (identities.isNotEmpty()) habitDao.insertIdentitiesReplace(identities)
            if (safeHabits.isNotEmpty()) habitDao.insertHabitsReplace(safeHabits)
            if (safeStacks.isNotEmpty()) habitDao.insertStacksReplace(safeStacks)
            if (safeStages.isNotEmpty()) habitDao.insertStages(safeStages)
            if (safeHabitLogs.isNotEmpty()) habitDao.insertLogsReplace(safeHabitLogs)
            if (safeContracts.isNotEmpty()) habitDao.insertContractsReplace(safeContracts)
            if (scorecardItems.isNotEmpty()) habitDao.insertScorecardItemsReplace(scorecardItems)
            if (personalNotes.isNotEmpty()) planDao.insertNotesReplace(personalNotes)
            if (safeAwarenessEntries.isNotEmpty()) awarenessDao.insertEntriesReplace(safeAwarenessEntries)
            if (safeEntryEmotions.isNotEmpty()) awarenessDao.insertEntryEmotions(safeEntryEmotions)
            if (reflections.isNotEmpty()) awarenessDao.insertReflectionsReplace(reflections)
            if (safeSchedules.isNotEmpty()) reminderDao.insertSchedulesReplace(safeSchedules)
        }

        // Varsayilan katalog eksikse tamamla
        DefaultCatalogSeeder.seedIfNeeded(database)

        // Gorsel & gizlilik tercihlerini de geri yukle
        root.optJSONObject("preferences")?.let { p ->
            preferencesStore.restoreVisualAndPrivacyPreferences(
                themePreference = runCatching { ThemePreference.valueOf(p.optString("themePreference")) }
                    .getOrDefault(ThemePreference.SYSTEM),
                colorPalette = AppColorPalette.fromStoredName(p.optString("colorPalette")),
                habitLayoutStyle = runCatching { HabitLayoutStyle.valueOf(p.optString("habitLayoutStyle")) }
                    .getOrDefault(HabitLayoutStyle.EDITORIAL_CARD),
                cardDesignStyle = runCatching { CardDesignStyle.valueOf(p.optString("cardDesignStyle")) }
                    .getOrDefault(CardDesignStyle.SOFT_ELEVATED),
                dynamicColorEnabled = p.optBoolean("dynamicColorEnabled", false),
                screenPrivacyEnabled = p.optBoolean("screenPrivacyEnabled", false),
                hapticFeedbackEnabled = p.optBoolean("hapticFeedbackEnabled", true),
                habitVisualStyle = HabitVisualStyle.fromStoredName(p.optString("habitVisualStyle"))
            )
            // Eski yedeklerde bulunmaz; o durumda telefondaki secim korunur
            if (p.has("todayCardStyle")) {
                preferencesStore.setTodayCardStyle(TodayCardStyle.fromStoredName(p.optString("todayCardStyle")))
            }
            if (p.has("levelEffects")) {
                preferencesStore.setLevelEffects(LevelEffectsMode.fromStoredName(p.optString("levelEffects")))
            }
            if (p.has("defaultSnoozeMinutes")) {
                preferencesStore.setDefaultSnoozeMinutes(p.optInt("defaultSnoozeMinutes", 30))
            }
        }

        // Profil adi ve profil fotografini geri yukle
        root.optJSONObject("profile")?.let { prof ->
            preferencesStore.setDisplayName(prof.optString("displayName", ""))
            val photoB64 = prof.optString("profilePhotoBase64", "")
            if (photoB64.isNotBlank()) {
                val restoredPath = ProfilePhotoStorage.restoreFromBase64(context, photoB64)
                preferencesStore.setProfilePhotoPath(restoredPath.orEmpty())
            } else {
                ProfilePhotoStorage.deletePhoto(context)
                preferencesStore.setProfilePhotoPath("")
            }
        }

        // Geri yuklenen hatirlaticilari hemen sisteme yeniden planla
        RescheduleRemindersWorker.enqueueImmediate(context)

        return RestoreSummary(
            identitiesCount = identities.size,
            habitsCount = habits.size,
            habitLogsCount = habitLogs.size,
            awarenessCount = awarenessEntries.size
        )
    }

    private fun <T> JSONArray?.toList(mapper: (JSONObject) -> T): List<T> {
        if (this == null) return emptyList()
        val list = ArrayList<T>(length())
        for (i in 0 until length()) {
            list.add(mapper(getJSONObject(i)))
        }
        return list
    }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else optLong(key)

    private fun JSONObject.optNullableInt(key: String): Int? =
        if (!has(key) || isNull(key)) null else optInt(key)

    private fun JSONObject.optNullableDouble(key: String): Double? =
        if (!has(key) || isNull(key)) null else optDouble(key).takeIf { !it.isNaN() }
}
