package com.example.domain.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.room.withTransaction
import com.example.data.local.DefaultCatalogSeeder
import com.example.data.local.HabitLogStatus
import com.example.data.local.HabitType
import com.example.data.local.KimlikIzDatabase
import com.example.data.local.PersonalHabitsCsvImporter
import com.example.data.local.PersonalNotesHandbookSeeder
import com.example.data.local.entity.AwarenessEntryEntity
import com.example.data.local.entity.HabitEntity
import com.example.data.local.entity.HabitLogEntity
import com.example.data.local.entity.IdentityEntity
import com.example.data.local.entity.PersonalNoteEntity
import com.example.data.local.entity.ReflectionNoteEntity
import com.example.domain.model.AwarenessEntrySummary
import com.example.domain.model.HabitLogExportRow
import com.example.domain.model.LocalDayHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExcelImportSummary(
    val habitsImported: Int,
    val logsImported: Int,
    val notesImported: Int,
    val awarenessImported: Int
) {
    val totalImported: Int get() = habitsImported + logsImported + notesImported + awarenessImported
}

/**
 * Tek dosya Excel (UTF-8 BOM CSV) disa aktarma ve Excel'den iceri aktarma motoru.
 * Aliskanliklar, aliskanlik kayitlari, kisisel notlar, yansima notlari ve farkindalik kayitlarini
 * tek bir Excel tablosunda toplar ve geri okur.
 */
object UnifiedExcelManager {

    private const val DELIMITER = ";"

    fun suggestedExportFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "kimlik_iz_veriler_$stamp.csv"
    }

    fun suggestedTemplateFileName(): String = "kimlik_iz_onceki_veriler.csv"

    suspend fun buildAllDataCsv(
        database: KimlikIzDatabase,
        awarenessEntries: List<AwarenessEntrySummary>? = null
    ): String = withContext(Dispatchers.IO) {
        val trLocale = Locale.forLanguageTag("tr-TR")
        val dateFmt = SimpleDateFormat("dd.MM.yyyy", trLocale)
        val timeFmt = SimpleDateFormat("HH:mm", trLocale)

        val habits = database.habitDao().getAllHabitsOnce().filter { !it.isArchived }
        val habitMap = habits.associateBy { it.id }
        val identities = database.habitDao().getAllIdentitiesOnce().associateBy { it.id }
        val logs = database.habitDao().getAllLogsOnce().sortedByDescending { it.dateEpochDay }
        val personalNotes = database.planAndReviewDao().getAllNotesOnce().sortedByDescending { it.updatedAt }
        val reflections = database.awarenessDao().getAllReflectionsOnce().sortedByDescending { it.dateEpochDay }
        val rawAwareness = database.awarenessDao().getAllEntriesOnce().sortedByDescending { it.createdAt }

        val sb = StringBuilder()
        sb.appendLine(
            listOf(
                "Kayıt Türü",
                "Tarih",
                "Saat",
                "Başlık",
                "Durum / Değer",
                "Hedef / Birim",
                "Kimlik / Kategori",
                "Not / İçerik"
            ).joinToString(DELIMITER) { escapeCsv(it) }
        )

        // 1. Aliskanlik Tanimlari (bos gecmisi olsa bile Excel'de gorunsun ve geri yuklenebilsin)
        habits.forEach { h ->
            val identityTitle = h.identityId?.let { identities[it]?.title }.orEmpty()
            val targetStr = if (h.targetValue != null) {
                "${LocalDayHelper.formatDecimalCompact(h.targetValue)} ${h.targetUnit}".trim()
            } else {
                ""
            }
            val typeLabel = if (h.type == HabitType.BAD) "Bırakma" else "İnşa"
            sb.appendLine(
                listOf(
                    "Alışkanlık Tanımı",
                    dateFmt.format(Date(h.createdAt)),
                    timeFmt.format(Date(h.createdAt)),
                    h.title,
                    typeLabel,
                    targetStr,
                    identityTitle,
                    h.twoMinuteVersion
                ).joinToString(DELIMITER) { escapeCsv(it) }
            )
        }

        // 2. Aliskanlik Kayitlari
        logs.forEach { log ->
            val habit = habitMap[log.habitId] ?: return@forEach
            val identityTitle = habit.identityId?.let { identities[it]?.title }.orEmpty()
            val d = Date(LocalDayHelper.epochDayToNoonMillis(log.dateEpochDay))
            val t = Date(log.completedAt)
            val statusTr = when (log.status) {
                HabitLogStatus.FULL -> "Evet"
                HabitLogStatus.TWO_MINUTE -> "2 dk"
                HabitLogStatus.AVOIDED -> "Korundu"
                HabitLogStatus.SKIPPED -> "Hayır"
            }
            val valueAndStatus = if (log.measuredValue != null) {
                "${LocalDayHelper.formatDecimalCompact(log.measuredValue)} ($statusTr)"
            } else {
                statusTr
            }
            val targetStr = if (habit.targetValue != null) {
                "${LocalDayHelper.formatDecimalCompact(habit.targetValue)} ${habit.targetUnit}".trim()
            } else {
                ""
            }
            sb.appendLine(
                listOf(
                    "Alışkanlık",
                    dateFmt.format(d),
                    timeFmt.format(t),
                    habit.title,
                    valueAndStatus,
                    targetStr,
                    identityTitle,
                    log.note
                ).joinToString(DELIMITER) { escapeCsv(it) }
            )
        }

        // 3. Kisisel Notlar
        personalNotes.forEach { note ->
            val d = Date(note.updatedAt)
            sb.appendLine(
                listOf(
                    "Not",
                    dateFmt.format(d),
                    timeFmt.format(d),
                    note.title,
                    if (note.isPinned) "Sabitli" else "Aktif",
                    "",
                    note.category,
                    note.content
                ).joinToString(DELIMITER) { escapeCsv(it) }
            )
        }

        // 4. Gun Sonu Yansima Notlari
        reflections.forEach { ref ->
            val d = Date(LocalDayHelper.epochDayToNoonMillis(ref.dateEpochDay))
            val t = Date(ref.updatedAt)
            sb.appendLine(
                listOf(
                    "Yansıma Notu",
                    dateFmt.format(d),
                    timeFmt.format(t),
                    "Gün Sonu Yansıması",
                    "",
                    "",
                    "Yansıma",
                    ref.content
                ).joinToString(DELIMITER) { escapeCsv(it) }
            )
        }

        // 5. Farkindalik Kayitlari
        if (awarenessEntries != null) {
            awarenessEntries.sortedByDescending { it.createdAt }.forEach { entry ->
                val d = Date(entry.createdAt)
                val emotionsStr = entry.emotions.joinToString(", ") { "${it.name} (${it.intensity}/10)" }
                val combinedNote = listOf(entry.thoughtLabel, entry.emotionNote, entry.thoughtNote)
                    .filter { it.isNotBlank() }
                    .joinToString(" | ")
                sb.appendLine(
                    listOf(
                        "Farkındalık",
                        dateFmt.format(d),
                        timeFmt.format(d),
                        entry.activityLabel.ifBlank { "Farkındalık Kaydı" },
                        emotionsStr,
                        if (entry.isUrgeTriggered) "Dürtü" else "Rutin",
                        entry.thoughtCategoryName.orEmpty(),
                        combinedNote
                    ).joinToString(DELIMITER) { escapeCsv(it) }
                )
            }
        } else {
            rawAwareness.forEach { entry ->
                val d = Date(entry.createdAt)
                val combinedNote = listOf(entry.thoughtCustomText, entry.emotionNote, entry.thoughtNote)
                    .filter { it.isNotBlank() }
                    .joinToString(" | ")
                sb.appendLine(
                    listOf(
                        "Farkındalık",
                        dateFmt.format(d),
                        timeFmt.format(d),
                        entry.activityCustomText.ifBlank { "Farkındalık Kaydı" },
                        "${entry.overallIntensity}/10",
                        if (entry.isUrgeTriggered) "Dürtü" else "Rutin",
                        "",
                        combinedNote
                    ).joinToString(DELIMITER) { escapeCsv(it) }
                )
            }
        }

        sb.toString()
    }

    fun buildSampleExcelTemplateCsv(context: Context? = null): String {
        val trLocale = Locale.forLanguageTag("tr-TR")
        val dateFmt = SimpleDateFormat("dd.MM.yyyy", trLocale)
        val todayStr = dateFmt.format(Date())
        val sb = StringBuilder()
        sb.appendLine(
            listOf(
                "Kayıt Türü",
                "Tarih",
                "Saat",
                "Başlık",
                "Durum / Değer",
                "Hedef / Birim",
                "Kimlik / Kategori",
                "Not / İçerik"
            ).joinToString(DELIMITER) { escapeCsv(it) }
        )

        data class BundledHabitMeta(
            val title: String,
            val type: HabitType,
            val targetValue: Double?,
            val targetUnit: String,
            val identityTitle: String,
            val twoMinute: String
        )

        val bundledHabitsByName = LinkedHashMap<String, BundledHabitMeta>()
        val habitsCsvText = context?.let { ctx ->
            runCatching {
                ctx.assets.open("personal_habits.csv").bufferedReader(Charsets.UTF_8).readText()
            }.getOrNull()
        }

        if (!habitsCsvText.isNullOrBlank()) {
            val habitLines = habitsCsvText.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toList()
            for (line in habitLines.drop(1)) {
                val cols = PersonalHabitsCsvImporter.splitCsvLine(line)
                if (cols.size < 3) continue
                val name = cols.getOrNull(1)?.trim().orEmpty()
                if (name.isBlank()) continue
                val colorHex = cols.getOrNull(7)?.trim().orEmpty()
                val unit = cols.getOrNull(8)?.trim().orEmpty()
                val targetVal = cols.getOrNull(10)?.trim()?.toDoubleOrNull()
                val tpl = PersonalHabitsCsvImporter.templateForHabit(name, colorHex)
                val meta = BundledHabitMeta(
                    title = name,
                    type = tpl.habitType,
                    targetValue = targetVal,
                    targetUnit = unit,
                    identityTitle = tpl.identityTitle,
                    twoMinute = tpl.twoMinuteVersion
                )
                bundledHabitsByName[name] = meta
            }
        } else {
            val fallbackDefs = listOf(
                Triple("Sigarayı azaltıyorum", 15.0 to "adet", "#D32F2F"),
                Triple("Oyun oynamayı bırakıyorum", null to "", "#D32F2F"),
                Triple("Anlık testosteron", null to "", "#D32F2F"),
                Triple("Anime izlemeyi bırakıyorum", null to "", "#D32F2F"),
                Triple("Uyku", null to "", "#388E3C"),
                Triple("Spor yapmak", null to "", "#388E3C"),
                Triple("Plan yapmak", null to "", "#388E3C"),
                Triple("KİTAP OKUMAK", 30.0 to "dakika", "#388E3C"),
                Triple("DİKSİYON", null to "", "#388E3C"),
                Triple("Diş fırçalamak", 2.0 to "adet", "#00897B"),
                Triple("Yüz bakımı", null to "", "#1976D2"),
                Triple("Meditasyon", null to "", "#1976D2"),
                Triple("Kendini kotu hissettin mi", null to "", "#1976D2")
            )
            fallbackDefs.forEach { (name, targetPair, colorHex) ->
                val tpl = PersonalHabitsCsvImporter.templateForHabit(name, colorHex)
                bundledHabitsByName[name] = BundledHabitMeta(
                    title = name,
                    type = tpl.habitType,
                    targetValue = targetPair.first,
                    targetUnit = targetPair.second,
                    identityTitle = tpl.identityTitle,
                    twoMinute = tpl.twoMinuteVersion
                )
            }
        }

        // 1. Önceki sürümdeki 13 alışkanlık tanımı
        bundledHabitsByName.values.forEach { meta ->
            val targetStr = if (meta.targetValue != null) {
                "${LocalDayHelper.formatDecimalCompact(meta.targetValue)} ${meta.targetUnit}".trim()
            } else {
                ""
            }
            val typeLabel = if (meta.type == HabitType.BAD) "Bırakma" else "İnşa"
            sb.appendLine(
                listOf(
                    "Alışkanlık Tanımı",
                    todayStr,
                    "08:00",
                    meta.title,
                    typeLabel,
                    targetStr,
                    meta.identityTitle,
                    meta.twoMinute
                ).joinToString(DELIMITER) { escapeCsv(it) }
            )
        }

        // 2. Önceki sürümdeki alışkanlık geçmişi + bugün ile eski veriler arasındaki tüm boş günlerin doldurulması
        val checkmarksCsvText = context?.let { ctx ->
            runCatching {
                ctx.assets.open("personal_checkmarks.csv").bufferedReader(Charsets.UTF_8).readText()
            }.getOrNull()
        }
        var emittedLogs = 0
        if (!checkmarksCsvText.isNullOrBlank()) {
            val cmLines = checkmarksCsvText.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toList()
            if (cmLines.size > 1) {
                val headers = PersonalHabitsCsvImporter.splitCsvLine(cmLines.first()).map { it.trim() }
                val existingByDay = HashMap<Long, MutableMap<String, String>>()
                var minEpochDay = Long.MAX_VALUE
                var latestCsvDay = Long.MIN_VALUE

                for (line in cmLines.drop(1)) {
                    val cols = PersonalHabitsCsvImporter.splitCsvLine(line)
                    val isoDate = cols.firstOrNull()?.trim().orEmpty()
                    val epochDay = LocalDayHelper.parseIsoDateToEpochDay(isoDate) ?: continue
                    if (epochDay < minEpochDay) minEpochDay = epochDay
                    if (epochDay > latestCsvDay) latestCsvDay = epochDay

                    val dayMap = existingByDay.getOrPut(epochDay) { HashMap() }
                    for (colIdx in 1 until headers.size) {
                        val habitName = headers[colIdx]
                        if (habitName.isBlank()) continue
                        val meta = bundledHabitsByName[habitName] ?: continue
                        val rawCell = cols.getOrNull(colIdx)?.trim().orEmpty()
                        if (rawCell.isEmpty() || rawCell.equals("UNKNOWN", ignoreCase = true)) continue

                        val isBad = meta.type == HabitType.BAD
                        val valueAndStatus: String = when {
                            rawCell.equals("YES_MANUAL", ignoreCase = true) ||
                                rawCell.equals("YES_AUTO", ignoreCase = true) -> {
                                if (isBad) "Korundu" else "Evet"
                            }
                            rawCell.equals("NO", ignoreCase = true) -> "Hayır"
                            else -> {
                                val rawNum = rawCell.toDoubleOrNull() ?: continue
                                val actual = rawNum / 1000.0
                                val statusTr = when {
                                    isBad -> {
                                        if (meta.targetValue != null && actual <= meta.targetValue) "Korundu" else "2 dk"
                                    }
                                    meta.targetValue != null && actual >= meta.targetValue -> "Evet"
                                    actual > 0.0 -> "2 dk"
                                    else -> "Hayır"
                                }
                                "${LocalDayHelper.formatDecimalCompact(actual)} ($statusTr)"
                            }
                        }
                        dayMap[habitName] = valueAndStatus
                    }
                }

                if (minEpochDay != Long.MAX_VALUE && latestCsvDay != Long.MIN_VALUE) {
                    val todayEpoch = LocalDayHelper.todayEpochDay()
                    val maxEpochDay = if (todayEpoch > latestCsvDay) {
                        (todayEpoch - 1L).coerceAtLeast(latestCsvDay).coerceAtMost(latestCsvDay + 365L)
                    } else {
                        latestCsvDay
                    }

                    fun gapDefaultForHabit(meta: BundledHabitMeta): Pair<String, String> {
                        val lower = meta.title.lowercase(trLocale)
                        return when {
                            lower.contains("sigara") -> "30 (Hayır)" to "Boş gün (30 adet)"
                            lower.contains("oyun") -> "Hayır" to "Boş gün (Full oynandı)"
                            lower.contains("anime") -> "Hayır" to "Boş gün (İzlendi)"
                            lower.contains("testosteron") -> "Hayır" to "Boş gün (Korunmadı)"
                            meta.targetValue != null -> "0 (Hayır)" to "Boş gün (Yapılmadı)"
                            else -> "Hayır" to "Boş gün (Yapılmadı)"
                        }
                    }

                    for (day in maxEpochDay downTo minEpochDay) {
                        val formattedDate = dateFmt.format(Date(LocalDayHelper.epochDayToNoonMillis(day)))
                        val recordedForDay = existingByDay[day].orEmpty()

                        bundledHabitsByName.values.forEach { meta ->
                            val targetStr = if (meta.targetValue != null) {
                                "${LocalDayHelper.formatDecimalCompact(meta.targetValue)} ${meta.targetUnit}".trim()
                            } else {
                                ""
                            }
                            val existingVal = recordedForDay[meta.title]
                            val (valueAndStatus, noteText) = if (existingVal != null) {
                                existingVal to ""
                            } else {
                                gapDefaultForHabit(meta)
                            }
                            sb.appendLine(
                                listOf(
                                    "Alışkanlık",
                                    formattedDate,
                                    "21:00",
                                    meta.title,
                                    valueAndStatus,
                                    targetStr,
                                    meta.identityTitle,
                                    noteText
                                ).joinToString(DELIMITER) { escapeCsv(it) }
                            )
                            emittedLogs++
                        }
                    }
                }
            }
        }
        if (emittedLogs == 0) {
            sb.appendLine(
                listOf(
                    "Alışkanlık",
                    todayStr,
                    "21:00",
                    "KİTAP OKUMAK",
                    "30 (Evet)",
                    "30 dakika",
                    "Gelişen ve Planlı Biri",
                    "Akşam sessizliğinde okudum"
                ).joinToString(DELIMITER) { escapeCsv(it) }
            )
        }

        // 3. Önceki sürümdeki 22 strateji kartı & kişisel el kitabı notu
        PersonalNotesHandbookSeeder.buildNotesList().forEach { note ->
            sb.appendLine(
                listOf(
                    "Not",
                    todayStr,
                    "09:00",
                    note.title,
                    if (note.isPinned) "Sabitli" else "Aktif",
                    "",
                    note.category,
                    note.content.trimIndent()
                ).joinToString(DELIMITER) { escapeCsv(it) }
            )
        }

        // 4. Önceki sürümdeki gün sonu yansıma notu
        sb.appendLine(
            listOf(
                "Yansıma Notu",
                todayStr,
                "22:30",
                "Gün Sonu Yansıması",
                "",
                "",
                "Yansıma",
                "Mükemmel olmaya çalışmak yerine 2 dakikalık küçük adımı seçmek günümü hafifletti."
            ).joinToString(DELIMITER) { escapeCsv(it) }
        )

        // 5. Önceki sürümdeki 4 farkındalık kaydı
        val sampleAwarenessRows = listOf(
            listOf(
                "Farkındalık",
                todayStr,
                "14:00",
                "Haftalık raporu hazırlıyorum",
                "Kaygı (7/10), Sabırsızlık (6/10)",
                "Rutin",
                "Felaketleştirme",
                "Yetişemeyeceğim | Göğsümde hafif sıkışma ve acele hissi | Hepsini aynı anda düşünmek yerine sadece ilk 10 dakikalık bölüme odaklandım."
            ),
            listOf(
                "Farkındalık",
                todayStr,
                "22:45",
                "Uyumadan önce ekrana uzandım",
                "Yorgunluk (8/10), Bunalmışlık (6/10)",
                "Dürtü",
                "Hep ya da Hiç",
                "Bugün aksattım, her şey boşa gitti | Zihnim yorgun ama uyarılma arıyor | 10 saniye nefes alıp telefonu salona bıraktım; dürtü dalga gibi çekildi."
            ),
            listOf(
                "Farkındalık",
                todayStr,
                "13:15",
                "Pencereden dışarı bakarak 3 nefes",
                "Huzur (8/10), Şükran (7/10)",
                "Rutin",
                "Denge",
                "Şu an küçük bir adım da yeterli | Omuzlarım gevşedi, nefesim yavaşladı | Kısa molalar günün temposunu yumuşatıyor."
            ),
            listOf(
                "Farkındalık",
                todayStr,
                "21:30",
                "Başucu kitabından 1 sayfa niyeti",
                "Merak (7/10), Huzur (6/10)",
                "Rutin",
                "Öz-Eleştiri",
                "Yeterince disiplinli değilim | Başlamadan önce isteksizdim, 2. sayfada merak uyandı | Sadece 1 sayfa diye açtım ama kendiliğinden 8 sayfa okudum."
            )
        )
        sampleAwarenessRows.forEach { r ->
            sb.appendLine(r.joinToString(DELIMITER) { escapeCsv(it) })
        }

        return sb.toString()
    }

    suspend fun exportAllAndShareCsv(
        context: Context,
        database: KimlikIzDatabase,
        awarenessEntries: List<AwarenessEntrySummary>? = null
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val csvBody = buildAllDataCsv(database, awarenessEntries)
            writeAndShareCsv(
                context = context,
                fileName = suggestedExportFileName(),
                csvBody = csvBody,
                subject = "Kimlik & İz — Tüm Verilerim (Excel CSV)",
                summary = "Alışkanlıklar, notlar ve farkındalık kayıtları tek Excel dosyasında dışa aktarıldı."
            )
        }
    }

    suspend fun writeAllDataCsvToUri(
        context: Context,
        uri: Uri,
        database: KimlikIzDatabase,
        awarenessEntries: List<AwarenessEntrySummary>? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val csvBody = buildAllDataCsv(database, awarenessEntries)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                out.write(csvBody.toByteArray(Charsets.UTF_8))
            } ?: error("Hedef dosya açılamadı")
        }
    }

    suspend fun writeSampleTemplateToUri(
        context: Context,
        uri: Uri
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val csvBody = buildSampleExcelTemplateCsv(context)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                out.write(csvBody.toByteArray(Charsets.UTF_8))
            } ?: error("Hedef dosya açılamadı")
        }
    }

    fun exportSampleTemplateAndShare(context: Context): Result<File> = runCatching {
        writeAndShareCsv(
            context = context,
            fileName = suggestedTemplateFileName(),
            csvBody = buildSampleExcelTemplateCsv(context),
            subject = "Kimlik & İz — Önceki Sürüm Verileri (Excel CSV)",
            summary = "Önceki sürümdeki alışkanlıklar, 90 günlük geçmiş, 22 strateji notu ve farkındalık kayıtları Excel dosyası olarak hazırlandı."
        )
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        database: KimlikIzDatabase
    ): Result<ExcelImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes()
            } ?: error("Dosya okunamadı")
            val text = NotesExcelManager.decodeCsvBytes(bytes)
            importFromCsvText(database = database, csvText = text)
        }
    }

    suspend fun importFromCsvText(
        database: KimlikIzDatabase,
        csvText: String
    ): ExcelImportSummary = withContext(Dispatchers.IO) {
        DefaultCatalogSeeder.seedIfNeeded(database)
        val cleaned = csvText.removePrefix("\uFEFF")
        val nonEmptyLines = cleaned.lines().filter { it.isNotBlank() }
        if (nonEmptyLines.isEmpty()) {
            return@withContext ExcelImportSummary(0, 0, 0, 0)
        }

        val headerLine = nonEmptyLines.first()
        val delimiter = if (headerLine.count { it == ';' } >= headerLine.count { it == ',' }) ';' else ','
        val rows = parseCsvRows(cleaned, delimiter)
        if (rows.size <= 1) {
            return@withContext ExcelImportSummary(0, 0, 0, 0)
        }

        val headers = rows.first().map { it.trim().lowercase(Locale.forLanguageTag("tr-TR")) }
        val isUnifiedFormat = headers.any { it.contains("kayıt türü") || it.contains("kayit turu") }

        // Sadece notlar Excel dosyasi Ayarlar uzerinden yuklenirse not olarak ice aktar
        if (!isUnifiedFormat && NotesExcelManager.isNotesOnlyHeader(headers)) {
            val result = NotesExcelManager.importNotesFromCsvText(
                csvText = csvText,
                planDao = database.planAndReviewDao()
            )
            return@withContext ExcelImportSummary(
                habitsImported = 0,
                logsImported = 0,
                notesImported = result.totalProcessed,
                awarenessImported = 0
            )
        }

        var habitsImported = 0
        var logsImported = 0
        var notesImported = 0
        var awarenessImported = 0

        database.withTransaction {
            val habitDao = database.habitDao()
            val planDao = database.planAndReviewDao()
            val awarenessDao = database.awarenessDao()

            val existingIdentities = habitDao.getAllIdentitiesOnce()
                .associateBy { it.title.trim().lowercase(Locale.forLanguageTag("tr-TR")) }
                .toMutableMap()
            val existingHabits = habitDao.getAllHabitsOnce()
                .filter { !it.isArchived }
                .associateBy { it.title.trim().lowercase(Locale.forLanguageTag("tr-TR")) }
                .toMutableMap()
            val existingNotesByTitle = planDao.getAllNotesOnce()
                .associateBy { it.title.trim().lowercase(Locale.forLanguageTag("tr-TR")) }
                .toMutableMap()

            suspend fun ensureIdentity(name: String): Long? {
                val trimmed = name.trim()
                if (trimmed.isBlank()) return null
                val key = trimmed.lowercase(Locale.forLanguageTag("tr-TR"))
                existingIdentities[key]?.let { return it.id }
                val id = habitDao.insertIdentity(IdentityEntity(title = trimmed))
                existingIdentities[key] = IdentityEntity(id = id, title = trimmed)
                return id
            }

            suspend fun ensureHabit(
                title: String,
                type: HabitType,
                targetValue: Double?,
                targetUnit: String,
                identityId: Long?,
                twoMinute: String
            ): HabitEntity {
                val cleanTitle = title.trim()
                val key = cleanTitle.lowercase(Locale.forLanguageTag("tr-TR"))
                existingHabits[key]?.let { return it }
                val tpl = PersonalHabitsCsvImporter.templateForHabit(
                    name = cleanTitle,
                    colorHex = if (type == HabitType.BAD) "#D32F2F" else "#388E3C"
                )
                val entity = HabitEntity(
                    identityId = identityId,
                    type = type,
                    title = cleanTitle,
                    targetValue = targetValue,
                    targetUnit = targetUnit.trim(),
                    twoMinuteVersion = twoMinute.trim().ifBlank { tpl.twoMinuteVersion },
                    cueLocation = tpl.cueLocation,
                    temptationBundle = tpl.temptationBundle,
                    avoidanceBenefitLabel = tpl.avoidanceBenefit,
                    commitmentNote = tpl.commitmentNote,
                    microRewardText = tpl.microReward,
                    drivingReasons = tpl.drivingReasons,
                    obstaclePlan = tpl.obstaclePlan
                )
                val newId = habitDao.insertHabit(entity)
                val saved = entity.copy(id = newId)
                existingHabits[key] = saved
                habitsImported++
                return saved
            }

            for (i in 1 until rows.size) {
                val cols = rows[i]
                if (cols.all { it.isBlank() }) continue

                if (isUnifiedFormat) {
                    val recordType = cols.getOrNull(0)?.trim().orEmpty().lowercase(Locale.forLanguageTag("tr-TR"))
                    val dateStr = cols.getOrNull(1)?.trim().orEmpty()
                    val timeStr = cols.getOrNull(2)?.trim().orEmpty()
                    val title = cols.getOrNull(3)?.trim().orEmpty()
                    val valueStatus = cols.getOrNull(4)?.trim().orEmpty()
                    val targetUnitRaw = cols.getOrNull(5)?.trim().orEmpty()
                    val categoryOrIdentity = cols.getOrNull(6)?.trim().orEmpty()
                    val noteOrContent = cols.getOrNull(7)?.trim().orEmpty()

                    val epochDay = parseDateToEpochDay(dateStr) ?: LocalDayHelper.todayEpochDay()
                    val timestampMillis = parseDateTimeMillis(dateStr, timeStr) ?: LocalDayHelper.epochDayToNoonMillis(epochDay)

                    when {
                        recordType.contains("alışkanlık tanım") || recordType.contains("aliskanlik tanim") -> {
                            if (title.isBlank()) continue
                            val isBad = valueStatus.lowercase(Locale.forLanguageTag("tr-TR")).let {
                                it.contains("bırak") || it.contains("birak") || it.contains("kötü") || it.contains("bad")
                            }
                            val (tVal, tUnit) = parseTargetAndUnit(targetUnitRaw)
                            val identityId = ensureIdentity(categoryOrIdentity)
                            ensureHabit(
                                title = title,
                                type = if (isBad) HabitType.BAD else HabitType.GOOD,
                                targetValue = tVal,
                                targetUnit = tUnit,
                                identityId = identityId,
                                twoMinute = noteOrContent
                            )
                        }

                        recordType.contains("alışkanlık") || recordType.contains("aliskanlik") -> {
                            if (title.isBlank()) continue
                            val (tVal, tUnit) = parseTargetAndUnit(targetUnitRaw)
                            val lowerVal = valueStatus.lowercase(Locale.forLanguageTag("tr-TR"))
                            val isBad = lowerVal.contains("korundu") || lowerVal.contains("avoided")
                            val identityId = ensureIdentity(categoryOrIdentity)
                            val habit = ensureHabit(
                                title = title,
                                type = if (isBad) HabitType.BAD else HabitType.GOOD,
                                targetValue = tVal,
                                targetUnit = tUnit,
                                identityId = identityId,
                                twoMinute = ""
                            )
                            val numericVal = extractLeadingNumber(valueStatus)
                            val status = when {
                                lowerVal.contains("korundu") || lowerVal.contains("avoided") -> HabitLogStatus.AVOIDED
                                lowerVal.contains("2 dk") || lowerVal.contains("two_minute") -> HabitLogStatus.TWO_MINUTE
                                lowerVal.contains("hayır") || lowerVal.contains("hayir") || lowerVal.contains("skipped") || lowerVal.contains("atlandı") -> HabitLogStatus.SKIPPED
                                else -> if (habit.type == HabitType.BAD) HabitLogStatus.AVOIDED else HabitLogStatus.FULL
                            }
                            val votes = if (status == HabitLogStatus.SKIPPED) 0 else 1
                            habitDao.recordCompletionAndVote(
                                log = HabitLogEntity(
                                    habitId = habit.id,
                                    dateEpochDay = epochDay,
                                    status = status,
                                    votesEarned = votes,
                                    measuredValue = numericVal,
                                    note = noteOrContent,
                                    completedAt = timestampMillis
                                ),
                                identityId = habit.identityId
                            )
                            logsImported++
                        }

                        recordType.contains("yansıma") || recordType.contains("yansima") -> {
                            val body = noteOrContent.ifBlank { title }
                            if (body.isBlank()) continue
                            awarenessDao.upsertReflectionNote(
                                ReflectionNoteEntity(
                                    dateEpochDay = epochDay,
                                    content = body,
                                    updatedAt = timestampMillis
                                )
                            )
                            notesImported++
                        }

                        recordType == "not" || recordType.contains("not") -> {
                            val body = noteOrContent.ifBlank { valueStatus }
                            val noteTitle = title.ifBlank { "İçe Aktarılan Not" }
                            if (body.isBlank() && noteTitle.isBlank()) continue
                            val noteKey = noteTitle.trim().lowercase(Locale.forLanguageTag("tr-TR"))
                            val existingNote = existingNotesByTitle[noteKey]
                            val noteToSave = PersonalNoteEntity(
                                id = existingNote?.id ?: 0L,
                                title = noteTitle,
                                content = body,
                                category = categoryOrIdentity.ifBlank { "Genel" },
                                isPinned = valueStatus.contains("Sabit", ignoreCase = true),
                                createdAt = existingNote?.createdAt ?: timestampMillis,
                                updatedAt = timestampMillis
                            )
                            val savedId = planDao.upsertNote(noteToSave)
                            existingNotesByTitle[noteKey] = noteToSave.copy(
                                id = if (savedId > 0L) savedId else (existingNote?.id ?: 0L)
                            )
                            notesImported++
                        }

                        recordType.contains("farkındalık") || recordType.contains("farkindalik") -> {
                            val activity = title.ifBlank { "Farkındalık Kaydı" }
                            val isUrge = targetUnitRaw.contains("dürtü", ignoreCase = true) ||
                                recordType.contains("dürtü", ignoreCase = true)
                            val intensity = extractLeadingNumber(valueStatus)?.toInt()?.coerceIn(1, 10) ?: 5
                            awarenessDao.saveFullAwarenessEntry(
                                entry = AwarenessEntryEntity(
                                    createdAt = timestampMillis,
                                    activityCustomText = activity,
                                    emotionNote = valueStatus,
                                    overallIntensity = intensity,
                                    thoughtCustomText = noteOrContent,
                                    isUrgeTriggered = isUrge
                                ),
                                selectedEmotions = emptyMap(),
                                nowMillis = timestampMillis
                            )
                            awarenessImported++
                        }
                    }
                } else {
                    // Basit Excel listesi destegi: Sutun 0 = Aliskanlik Adi, 1 = Tur/Soru, 2 = Hedef, 3 = Birim, 4 = Not
                    val title = cols.getOrNull(0)?.trim().orEmpty()
                    if (title.isBlank()) continue
                    val col1 = cols.getOrNull(1)?.trim().orEmpty()
                    val col2 = cols.getOrNull(2)?.trim().orEmpty()
                    val col3 = cols.getOrNull(3)?.trim().orEmpty()
                    val col4 = cols.getOrNull(4)?.trim().orEmpty()
                    val isBad = col1.lowercase(Locale.forLanguageTag("tr-TR")).let {
                        it.contains("bırak") || it.contains("birak") || it.contains("kötü") || it.contains("bad")
                    }
                    val targetNumber = col2.replace(",", ".").toDoubleOrNull()
                    ensureHabit(
                        title = title,
                        type = if (isBad) HabitType.BAD else HabitType.GOOD,
                        targetValue = targetNumber,
                        targetUnit = if (targetNumber != null) col3.ifBlank { "adet" } else "",
                        identityId = null,
                        twoMinute = col4
                    )
                }
            }
        }

        ExcelImportSummary(
            habitsImported = habitsImported,
            logsImported = logsImported,
            notesImported = notesImported,
            awarenessImported = awarenessImported
        )
    }

    private fun writeAndShareCsv(
        context: Context,
        fileName: String,
        csvBody: String,
        subject: String,
        summary: String
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val csvFile = File(exportDir, fileName)
        FileOutputStream(csvFile).use { fos ->
            fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            fos.write(csvBody.toByteArray(Charsets.UTF_8))
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, summary)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Excel (CSV) İndir / Paylaş").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        return csvFile
    }

    private fun parseTargetAndUnit(raw: String): Pair<Double?, String> {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return null to ""
        val match = Regex("^([0-9]+(?:[.,][0-9]+)?)\\s*(.*)$").find(trimmed) ?: return null to ""
        val num = match.groupValues[1].replace(",", ".").toDoubleOrNull()
        val unit = match.groupValues[2].trim()
        return num to unit
    }

    private fun extractLeadingNumber(raw: String): Double? {
        val match = Regex("([0-9]+(?:[.,][0-9]+)?)").find(raw.trim()) ?: return null
        return match.groupValues[1].replace(",", ".").toDoubleOrNull()
    }

    private fun parseDateToEpochDay(raw: String): Long? {
        if (raw.isBlank()) return null
        val formats = listOf("dd.MM.yyyy", "yyyy-MM-dd", "dd/MM/yyyy")
        for (pattern in formats) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(raw)
            }.getOrNull()
            if (parsed != null) {
                return LocalDayHelper.todayEpochDay(parsed.time)
            }
        }
        return null
    }

    private fun parseDateTimeMillis(dateStr: String, timeStr: String): Long? {
        if (dateStr.isBlank()) return null
        val combined = if (timeStr.isNotBlank()) "$dateStr $timeStr" else "$dateStr 12:00"
        val formats = listOf("dd.MM.yyyy HH:mm", "yyyy-MM-dd HH:mm", "dd/MM/yyyy HH:mm")
        for (pattern in formats) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(combined)
            }.getOrNull()
            if (parsed != null) return parsed.time
        }
        return null
    }

    private fun parseCsvRows(text: String, delimiter: Char): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var idx = 0
        while (idx < text.length) {
            val c = text[idx]
            when {
                c == '"' -> {
                    if (inQuotes && idx + 1 < text.length && text[idx + 1] == '"') {
                        cell.append('"')
                        idx++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == delimiter && !inQuotes -> {
                    currentRow.add(cell.toString())
                    cell.clear()
                }
                (c == '\n' || c == '\r') && !inQuotes -> {
                    if (c == '\r' && idx + 1 < text.length && text[idx + 1] == '\n') idx++
                    currentRow.add(cell.toString())
                    cell.clear()
                    if (currentRow.any { it.isNotBlank() }) {
                        rows.add(currentRow.toList())
                    }
                    currentRow.clear()
                }
                else -> cell.append(c)
            }
            idx++
        }
        if (cell.isNotEmpty() || currentRow.isNotEmpty()) {
            currentRow.add(cell.toString())
            if (currentRow.any { it.isNotBlank() }) {
                rows.add(currentRow.toList())
            }
        }
        return rows
    }

    private fun escapeCsv(value: String): String {
        val normalized = value.replace("\r\n", "\n").trim()
        val escaped = normalized.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
