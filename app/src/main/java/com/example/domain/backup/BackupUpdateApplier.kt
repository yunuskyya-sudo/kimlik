package com.example.domain.backup

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.data.local.HabitLogStatus
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.domain.model.LocalDayHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Guncelleme dosyasi: tam yedekten farkli olarak hicbir seyi silmez.
 * Alisanliklar adlariyla eslesir ve yalnizca dosyada yazan alanlar degisir;
 * hatirlatmalar, hedefler, notlar ve dosyada olmayan kayitlar oldugu gibi kalir.
 *
 * Bicim: meta.kind = "update" ve meta.schemaVersion = 0. Surum bilerek 0'dir: bu destegi
 * tanimayan eski uygulama dosyayi tam yedek sanip verileri silmek yerine reddeder.
 */
object BackupUpdateApplier {

    private const val KIND = "update"
    private val TR: Locale = Locale.forLanguageTag("tr-TR")

    fun isUpdate(root: JSONObject): Boolean = root.optJSONObject("meta")?.optString("kind") == KIND

    suspend fun isUpdateFile(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                isUpdate(JSONObject(input.bufferedReader(Charsets.UTF_8).readText().removePrefix("\uFEFF")))
            } ?: false
        }.getOrDefault(false)
    }

    suspend fun apply(root: JSONObject, database: KimlikIzDatabase): RestoreSummary = database.withTransaction {
        val dao = database.habitDao()
        val byTitle = dao.getAllHabitsOnce().sortedBy { it.isArchived }.reversed().associateBy { key(it.title) }.toMutableMap()

        var changedHabits = 0
        root.optJSONArray("habits").forEachObject { o ->
            val current = byTitle[key(o.optString("title"))] ?: return@forEachObject
            val updated = current.withFieldsFrom(o)
            if (updated != current) {
                dao.updateHabit(updated)
                byTitle[key(updated.title)] = updated
                changedHabits++
            }
        }

        var changedLogs = 0
        root.optJSONArray("habit_logs").forEachObject { o ->
            val habit = byTitle[key(o.optString("habitTitle"))] ?: return@forEachObject
            val day = LocalDayHelper.parseIsoDateToEpochDay(o.optString("date")) ?: return@forEachObject
            val status = HabitLogStatus.entries.firstOrNull { it.name == o.optString("status") } ?: return@forEachObject
            val current = dao.getLogForDate(habit.id, day)
            val votes = if (status == HabitLogStatus.SKIPPED) 0 else 1
            val updated = (current ?: HabitLogEntity(
                habitId = habit.id,
                dateEpochDay = day,
                status = status,
                completedAt = LocalDayHelper.epochDayToNoonMillis(day)
            )).copy(
                status = status,
                votesEarned = votes,
                measuredValue = if (o.has("measuredValue")) o.optDouble("measuredValue").takeIf { !it.isNaN() } else current?.measuredValue
            )
            if (updated != current) {
                dao.upsertLog(updated)
                val delta = votes - (current?.votesEarned ?: 0)
                if (habit.identityId != null && delta != 0) dao.adjustIdentityVotes(habit.identityId, delta)
                changedLogs++
            }
        }

        RestoreSummary(
            identitiesCount = 0,
            habitsCount = changedHabits,
            habitLogsCount = changedLogs,
            awarenessCount = 0,
            isUpdate = true
        )
    }

    private fun key(title: String) = title.trim().lowercase(TR)

    private fun HabitEntity.withFieldsFrom(o: JSONObject) = copy(
        colorKey = if (o.has("colorKey")) o.optString("colorKey") else colorKey,
        iconKey = if (o.has("iconKey")) o.optString("iconKey") else iconKey,
        // Baslangic yalnizca geriye alinabilir; gercek gecmis kisalmaz
        createdAt = o.optString("startDate").let(LocalDayHelper::parseIsoDateToEpochDay)
            ?.let { minOf(createdAt, LocalDayHelper.epochDayToNoonMillis(it)) } ?: createdAt
    )

    private suspend fun JSONArray?.forEachObject(block: suspend (JSONObject) -> Unit) {
        if (this == null) return
        for (i in 0 until length()) optJSONObject(i)?.let { block(it) }
    }
}
