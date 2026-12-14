package com.example.domain.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Xml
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
import com.example.domain.model.LocalDayHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.zip.ZipInputStream

data class ExcelImportSummary(
    val habitsImported: Int,
    val logsImported: Int,
    val notesImported: Int,
    val awarenessImported: Int
) {
    val totalImported: Int get() = habitsImported + logsImported + notesImported + awarenessImported
}

data class LocalImportableFile(
    val file: File,
    val name: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val sourceLabel: String
)

/**
 * Tek dosya Excel (UTF-8 BOM CSV & .xlsx) disa aktarma ve Excel'den iceri aktarma motoru.
 * Aliskanliklar, aliskanlik kayitlari, kisisel notlar, yansima notlari ve farkindalik kayitlarini
 * tek bir Excel tablosunda toplar ve geri okur.
 */
object UnifiedExcelManager {

    private const val DELIMITER = ";"
    private const val MAX_IMPORT_BYTES = 15 * 1024 * 1024 // 15 MB guvenlik siniri
    private val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")

    fun suggestedExportFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "kimlik_iz_veriler_$stamp.csv"
    }

    fun suggestedTemplateFileName(): String = "kimlik_iz_onceki_veriler.csv"

    suspend fun buildAllDataCsv(
        database: KimlikIzDatabase,
        awarenessEntries: List<AwarenessEntrySummary>? = null
    ): String = withContext(Dispatchers.IO) {
        val dateFmt = SimpleDateFormat("dd.MM.yyyy", TR_LOCALE)
        val timeFmt = SimpleDateFormat("HH:mm", TR_LOCALE)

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
        val dateFmt = SimpleDateFormat("dd.MM.yyyy", TR_LOCALE)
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

        // 1. Onceki surumdeki 13 aliskanlik tanimi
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

        // 2. Onceki surumdeki aliskanlik gecmisi + bos gunlerin doldurulmasi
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
                        val lower = meta.title.lowercase(TR_LOCALE)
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

        // 3. Onceki surumdeki 22 strateji karti & kisisel el kitabi notu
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

        // 4. Gun sonu yansima notu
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

        // 5. 4 farkindalik kaydi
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

    internal fun readUriBytesSafely(context: Context, uri: Uri): ByteArray {
        val stream = context.contentResolver.openInputStream(uri)
            ?: error("Seçilen dosya açılamadı. Dosyayı telefon hafızasına (İndirilenler) kopyalayıp tekrar dene.")
        return stream.use { input ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(16 * 1024)
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                total += read
                if (total > MAX_IMPORT_BYTES) {
                    error("Dosya çok büyük (en fazla 15 MB desteklenir).")
                }
                out.write(buffer, 0, read)
            }
            out.toByteArray()
        }
    }

    internal fun isZipArchive(bytes: ByteArray): Boolean =
        bytes.size >= 4 &&
            bytes[0] == 0x50.toByte() &&
            bytes[1] == 0x4B.toByte() &&
            (bytes[2] == 0x03.toByte() || bytes[2] == 0x05.toByte() || bytes[2] == 0x07.toByte())

    internal fun isLegacyXlsBinary(bytes: ByteArray): Boolean =
        bytes.size >= 8 &&
            bytes[0] == 0xD0.toByte() &&
            bytes[1] == 0xCF.toByte() &&
            bytes[2] == 0x11.toByte() &&
            bytes[3] == 0xE0.toByte()

    internal fun isUnsupportedBinaryFile(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        // PDF, PNG, JPEG, GIF vb.
        if (bytes.size >= 4 &&
            bytes[0] == '%'.code.toByte() &&
            bytes[1] == 'P'.code.toByte() &&
            bytes[2] == 'D'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()
        ) return true
        // Ilk 512 baytta NUL (0x00) karakteri varsa ikili (binary) dosyadir
        val checkLen = minOf(bytes.size, 512)
        // UTF-16 BOM haric NUL byte kontrolu
        val isUtf16Bom = bytes.size >= 2 && (
            (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) ||
                (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte())
            )
        if (!isUtf16Bom) {
            for (i in 0 until checkLen) {
                if (bytes[i] == 0.toByte()) return true
            }
        }
        return false
    }

    internal fun looksLikeJsonBackup(bytes: ByteArray): Boolean {
        val text = runCatching {
            val previewLen = minOf(bytes.size, 2048)
            String(bytes, 0, previewLen, Charsets.UTF_8).removePrefix("\uFEFF").trimStart()
        }.getOrDefault("")
        return text.startsWith("{") && (
            text.contains("\"meta\"") ||
                text.contains("\"habits\"") ||
                text.contains("\"identities\"")
            )
    }

    fun listLocalImportableFiles(context: Context): List<LocalImportableFile> {
        val allowedExt = setOf("csv", "xlsx", "json", "txt")
        val candidates = listOfNotNull(
            File(context.filesDir, "exports") to "Dışa Aktarılanlar",
            File(context.filesDir, "backups") to "Yerel Yedekler",
            File(context.cacheDir, "exports") to "Geçici Aktarım",
            context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS)?.let { it to "Uygulama İndirilenler" },
            context.getExternalFilesDir(null)?.let { it to "Uygulama Dosyaları" }
        )
        val seenPaths = HashSet<String>()
        val result = mutableListOf<LocalImportableFile>()
        candidates.forEach { (dir, label) ->
            if (!dir.exists() || !dir.isDirectory) return@forEach
            val files = runCatching { dir.listFiles() }.getOrNull().orEmpty()
            files.forEach { f ->
                if (!f.isFile || f.length() <= 0L) return@forEach
                val ext = f.extension.lowercase(Locale.US)
                if (ext !in allowedExt) return@forEach
                val canonical = runCatching { f.canonicalPath }.getOrDefault(f.absolutePath)
                if (seenPaths.add(canonical)) {
                    result.add(
                        LocalImportableFile(
                            file = f,
                            name = f.name,
                            sizeBytes = f.length(),
                            lastModified = f.lastModified(),
                            sourceLabel = label
                        )
                    )
                }
            }
        }
        return result.sortedByDescending { it.lastModified }
    }

    suspend fun importFromBytes(
        bytes: ByteArray,
        database: KimlikIzDatabase
    ): Result<ExcelImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            if (bytes.isEmpty()) {
                error("Seçilen dosya boş.")
            }
            when {
                isZipArchive(bytes) -> {
                    val xlsxRows = parseXlsxRowsFromBytes(bytes)
                    if (xlsxRows.size <= 1) {
                        error("Seçilen Excel (.xlsx) dosyasında okunabilir veri satırı bulunamadı.")
                    }
                    importFromRows(database = database, rows = xlsxRows, rawCsvFallback = null)
                }
                isLegacyXlsBinary(bytes) -> {
                    error("Eski .xls formatı desteklenmiyor. Dosyayı Excel'de CSV (UTF-8) veya .xlsx olarak kaydedip yükle.")
                }
                isUnsupportedBinaryFile(bytes) -> {
                    error("Desteklenmeyen dosya türü. Lütfen .csv, .xlsx (Excel) veya .json yedek dosyası seç.")
                }
                else -> {
                    val text = NotesExcelManager.decodeCsvBytes(bytes)
                    importFromCsvText(database = database, csvText = text)
                }
            }
        }
    }

    suspend fun importFromFile(
        file: File,
        database: KimlikIzDatabase
    ): Result<ExcelImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            if (!file.exists() || !file.isFile) {
                error("Dosya bulunamadı: ${file.name}")
            }
            if (file.length() > MAX_IMPORT_BYTES) {
                error("Dosya çok büyük (en fazla 15 MB desteklenir).")
            }
            val bytes = file.readBytes()
            importFromBytes(bytes, database).getOrThrow()
        }
    }

    suspend fun importFromUri(
        context: Context,
        uri: Uri,
        database: KimlikIzDatabase
    ): Result<ExcelImportSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = readUriBytesSafely(context, uri)
            importFromBytes(bytes, database).getOrThrow()
        }
    }

    suspend fun importFromCsvText(
        database: KimlikIzDatabase,
        csvText: String
    ): ExcelImportSummary = withContext(Dispatchers.IO) {
        val cleaned = csvText.removePrefix("\uFEFF").trim()
        if (cleaned.isBlank()) {
            return@withContext ExcelImportSummary(0, 0, 0, 0)
        }

        // Microsoft Excel'in ilk satira ekledigi "sep=;" veya "sep=," direktifini temizle
        val linesSeq = cleaned.lineSequence()
        val firstNonEmpty = linesSeq.firstOrNull { it.isNotBlank() }.orEmpty().trim()
        var explicitDelimiter: Char? = null
        val effectiveBody = if (firstNonEmpty.startsWith("sep=", ignoreCase = true) && firstNonEmpty.length <= 8) {
            explicitDelimiter = firstNonEmpty.substring(4).trim().firstOrNull()
            cleaned.substringAfter('\n', missingDelimiterValue = "").trim()
        } else {
            cleaned
        }

        val headerLine = effectiveBody.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        if (headerLine.isBlank()) {
            return@withContext ExcelImportSummary(0, 0, 0, 0)
        }

        val delimiter = explicitDelimiter ?: detectDelimiter(headerLine)
        val rows = parseCsvRows(effectiveBody, delimiter)
        importFromRows(database = database, rows = rows, rawCsvFallback = effectiveBody)
    }

    private suspend fun importFromRows(
        database: KimlikIzDatabase,
        rows: List<List<String>>,
        rawCsvFallback: String?
    ): ExcelImportSummary {
        DefaultCatalogSeeder.seedIfNeeded(database)
        if (rows.size <= 1) {
            return ExcelImportSummary(0, 0, 0, 0)
        }

        val headers = rows.first().map { it.trim().lowercase(TR_LOCALE) }
        val isUnifiedFormat = headers.any {
            it.contains("kayıt türü") || it.contains("kayit turu") || it == "tür" || it == "tur"
        }

        val typeIdxForCheck = headers.indexOfFirst {
            it.contains("kayıt türü") || it.contains("kayit turu") || it == "tür" || it == "tur"
        }
        val isUnifiedNotesOnly = isUnifiedFormat && typeIdxForCheck >= 0 && rows.drop(1).let { dataRows ->
            val nonEmpty = dataRows.filter { r -> r.any { it.isNotBlank() } }
            nonEmpty.isNotEmpty() && nonEmpty.all { r ->
                val t = r.getOrNull(typeIdxForCheck)?.trim()?.lowercase(TR_LOCALE).orEmpty()
                t == "not" || t == "kişisel not" || t == "kisisel not" || t == "note"
            }
        }

        // Sadece notlar Excel dosyasi (veya yalnizca "Not" satirlari iceren birlesik CSV) gelirse not olarak ice aktar
        if ((!isUnifiedFormat && NotesExcelManager.isNotesOnlyHeader(headers)) || isUnifiedNotesOnly) {
            val csvForNotes = rawCsvFallback ?: rows.joinToString("\n") { r ->
                r.joinToString(DELIMITER) { escapeCsv(it) }
            }
            val result = NotesExcelManager.importNotesFromCsvText(
                csvText = csvForNotes,
                planDao = database.planAndReviewDao()
            )
            return ExcelImportSummary(
                habitsImported = 0,
                logsImported = 0,
                notesImported = result.totalProcessed,
                awarenessImported = 0
            )
        }

        // Loop Habit Tracker "Habits.csv" formatini tani (Position,Name,Question,Description,...)
        val isLoopHabitsCsv = !isUnifiedFormat &&
            headers.size >= 4 &&
            headers[0] == "position" &&
            headers[1] == "name"

        var habitsImported = 0
        var logsImported = 0
        var notesImported = 0
        var awarenessImported = 0

        database.withTransaction {
            val habitDao = database.habitDao()
            val planDao = database.planAndReviewDao()
            val awarenessDao = database.awarenessDao()

            val allExistingIdentities = habitDao.getAllIdentitiesOnce()
            val existingIdentities = allExistingIdentities
                .associateBy { it.title.trim().lowercase(TR_LOCALE) }
                .toMutableMap()
            val existingHabits = habitDao.getAllHabitsOnce()
                .filter { !it.isArchived }
                .associateBy { it.title.trim().lowercase(TR_LOCALE) }
                .toMutableMap()
            val existingNotesByTitle = planDao.getAllNotesOnce()
                .associateBy { it.title.trim().lowercase(TR_LOCALE) }
                .toMutableMap()

            // Mevcut loglari tek seferde bellege al (binlerce satirlik iceri aktarimda 100x hizli ve kilitsiz)
            val existingLogsByKey = habitDao.getAllLogsOnce()
                .associateBy { it.habitId to it.dateEpochDay }
                .toMutableMap()
            val pendingLogsToUpsert = LinkedHashMap<Pair<Long, Long>, HabitLogEntity>()
            val identityVoteDeltas = HashMap<Long, Int>()

            suspend fun ensureIdentity(name: String): Long? {
                val trimmed = name.trim()
                if (trimmed.isBlank()) return null
                val key = trimmed.lowercase(TR_LOCALE)
                existingIdentities[key]?.let { return it.id }

                val insertedId = habitDao.insertIdentity(IdentityEntity(title = trimmed))
                if (insertedId > 0L) {
                    val saved = IdentityEntity(id = insertedId, title = trimmed)
                    existingIdentities[key] = saved
                    return insertedId
                }

                // OnConflictStrategy.IGNORE -1 dondurduyse mevcut kimligi bul (asla -1L dondurme!)
                val fallback = habitDao.findIdentityByTitle(trimmed)
                    ?: habitDao.getAllIdentitiesOnce().firstOrNull {
                        it.title.trim().equals(trimmed, ignoreCase = true) ||
                            it.title.trim().lowercase(TR_LOCALE) == key
                    }
                if (fallback != null && fallback.id > 0L) {
                    existingIdentities[key] = fallback
                    return fallback.id
                }
                return null
            }

            suspend fun ensureHabit(
                title: String,
                type: HabitType,
                targetValue: Double?,
                targetUnit: String,
                identityId: Long?,
                twoMinute: String
            ): HabitEntity {
                val cleanTitle = title.trim().take(160)
                val key = cleanTitle.lowercase(TR_LOCALE)
                existingHabits[key]?.let { return it }
                val safeIdentityId = identityId?.takeIf { it > 0L }
                val tpl = PersonalHabitsCsvImporter.templateForHabit(
                    name = cleanTitle,
                    colorHex = if (type == HabitType.BAD) "#D32F2F" else "#388E3C"
                )
                val entity = HabitEntity(
                    identityId = safeIdentityId,
                    type = type,
                    title = cleanTitle,
                    targetValue = targetValue,
                    targetUnit = targetUnit.trim().take(40),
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
                    val recordType = cols.getOrNull(0)?.trim().orEmpty().lowercase(TR_LOCALE)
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
                            val isBad = valueStatus.lowercase(TR_LOCALE).let {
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
                            val lowerVal = valueStatus.lowercase(TR_LOCALE)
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
                            val logKey = habit.id to epochDay
                            val prev = pendingLogsToUpsert[logKey] ?: existingLogsByKey[logKey]
                            val prevVotes = prev?.votesEarned ?: 0
                            val delta = votes - prevVotes
                            if (habit.identityId != null && delta != 0) {
                                identityVoteDeltas[habit.identityId] = (identityVoteDeltas[habit.identityId] ?: 0) + delta
                            }
                            val newLog = HabitLogEntity(
                                id = prev?.id ?: 0L,
                                habitId = habit.id,
                                dateEpochDay = epochDay,
                                status = status,
                                votesEarned = votes,
                                measuredValue = numericVal,
                                note = noteOrContent,
                                completedAt = timestampMillis
                            )
                            pendingLogsToUpsert[logKey] = newLog
                            existingLogsByKey[logKey] = newLog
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
                            val noteKey = noteTitle.trim().lowercase(TR_LOCALE)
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
                            awarenessDao.insertEntry(
                                AwarenessEntryEntity(
                                    createdAt = timestampMillis,
                                    activityCustomText = activity,
                                    emotionNote = valueStatus,
                                    overallIntensity = intensity,
                                    thoughtCustomText = noteOrContent,
                                    isUrgeTriggered = isUrge
                                )
                            )
                            awarenessImported++
                        }
                    }
                } else if (isLoopHabitsCsv) {
                    val name = cols.getOrNull(1)?.trim().orEmpty()
                    if (name.isBlank()) continue
                    val colorHex = cols.getOrNull(7)?.trim().orEmpty()
                    val unit = cols.getOrNull(8)?.trim().orEmpty()
                    val targetVal = cols.getOrNull(10)?.trim()?.replace(",", ".")?.toDoubleOrNull()
                    val tpl = PersonalHabitsCsvImporter.templateForHabit(name, colorHex)
                    val identityId = ensureIdentity(tpl.identityTitle)
                    ensureHabit(
                        title = name,
                        type = tpl.habitType,
                        targetValue = targetVal,
                        targetUnit = unit,
                        identityId = identityId,
                        twoMinute = tpl.twoMinuteVersion
                    )
                } else {
                    // Basit Excel listesi destegi: Sutun 0 = Aliskanlik Adi, 1 = Tur/Soru, 2 = Hedef, 3 = Birim, 4 = Not
                    val title = cols.getOrNull(0)?.trim().orEmpty()
                    if (title.isBlank()) continue
                    val col1 = cols.getOrNull(1)?.trim().orEmpty()
                    val col2 = cols.getOrNull(2)?.trim().orEmpty()
                    val col3 = cols.getOrNull(3)?.trim().orEmpty()
                    val col4 = cols.getOrNull(4)?.trim().orEmpty()
                    val isBad = col1.lowercase(TR_LOCALE).let {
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

            if (pendingLogsToUpsert.isNotEmpty()) {
                val allLogs = pendingLogsToUpsert.values.toList()
                allLogs.chunked(400).forEach { chunk ->
                    habitDao.insertLogsReplace(chunk)
                }
            }
            identityVoteDeltas.forEach { (identityId, delta) ->
                if (identityId > 0L && delta != 0) {
                    habitDao.adjustIdentityVotes(identityId, delta)
                }
            }
        }

        return ExcelImportSummary(
            habitsImported = habitsImported,
            logsImported = logsImported,
            notesImported = notesImported,
            awarenessImported = awarenessImported
        )
    }

    /**
     * Saf Kotlin .xlsx (Office Open XML) okuyucu:
     * Harici kutuphane gerektirmeden xl/sharedStrings.xml + ilk xl/worksheets/sheet*.xml dosyasini okur.
     */
    internal fun parseXlsxRowsFromBytes(bytes: ByteArray): List<List<String>> {
        var sharedStringsXml: ByteArray? = null
        var firstSheetXml: ByteArray? = null

        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val name = entry.name.lowercase(Locale.US)
                if (!entry.isDirectory) {
                    when {
                        name == "xl/sharedstrings.xml" -> {
                            sharedStringsXml = readBoundedEntry(zis)
                        }
                        name == "xl/worksheets/sheet1.xml" -> {
                            firstSheetXml = readBoundedEntry(zis)
                        }
                        firstSheetXml == null && name.startsWith("xl/worksheets/sheet") && name.endsWith(".xml") -> {
                            firstSheetXml = readBoundedEntry(zis)
                        }
                    }
                }
                zis.closeEntry()
            }
        }

        val sheetBytes = firstSheetXml
            ?: error("Geçersiz Excel (.xlsx) dosyası: çalışma sayfası bulunamadı.")
        val sharedStrings = sharedStringsXml?.let { parseXlsxSharedStrings(it) }.orEmpty()
        return parseXlsxSheetXml(sheetBytes, sharedStrings)
    }

    private fun readBoundedEntry(zis: ZipInputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (true) {
            val n = zis.read(buf)
            if (n <= 0) break
            total += n
            if (total > MAX_IMPORT_BYTES) {
                error("Excel çalışma sayfası çok büyük.")
            }
            out.write(buf, 0, n)
        }
        return out.toByteArray()
    }

    private fun parseXlsxSharedStrings(xmlBytes: ByteArray): List<String> {
        val list = ArrayList<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var inSi = false
        val sb = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            inSi = true
                            sb.clear()
                        }
                        "t" -> {
                            if (inSi) {
                                sb.append(parser.nextText())
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    if (parser.name == "si") {
                        list.add(sb.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseXlsxSheetXml(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = ArrayList<List<String>>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var currentRow = ArrayList<String>()
        var currentCellType = ""
        var currentColIdx = -1
        var currentCellValue = StringBuilder()
        var inCell = false

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            currentRow = ArrayList()
                        }
                        "c" -> {
                            inCell = true
                            currentCellType = parser.getAttributeValue(null, "t").orEmpty()
                            val cellRef = parser.getAttributeValue(null, "r").orEmpty()
                            currentColIdx = parseExcelColumnIndex(cellRef)
                            currentCellValue = StringBuilder()
                        }
                        "v", "t" -> {
                            if (inCell) {
                                currentCellValue.append(parser.nextText())
                            }
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "c" -> {
                            if (inCell) {
                                val rawVal = currentCellValue.toString()
                                val resolved = when (currentCellType) {
                                    "s" -> {
                                        val idx = rawVal.trim().toIntOrNull()
                                        if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else ""
                                    }
                                    "b" -> if (rawVal == "1") "Evet" else "Hayır"
                                    else -> rawVal
                                }
                                if (currentColIdx >= 0) {
                                    while (currentRow.size < currentColIdx) {
                                        currentRow.add("")
                                    }
                                    if (currentRow.size == currentColIdx) {
                                        currentRow.add(resolved)
                                    } else {
                                        currentRow[currentColIdx] = resolved
                                    }
                                } else {
                                    currentRow.add(resolved)
                                }
                                inCell = false
                            }
                        }
                        "row" -> {
                            if (currentRow.any { it.isNotBlank() }) {
                                rows.add(currentRow.toList())
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun parseExcelColumnIndex(cellRef: String): Int {
        if (cellRef.isBlank()) return -1
        var col = 0
        var foundLetter = false
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
                foundLetter = true
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
                foundLetter = true
            } else {
                break
            }
        }
        return if (foundLetter) col - 1 else -1
    }

    private fun detectDelimiter(headerLine: String): Char {
        val semi = headerLine.count { it == ';' }
        val comma = headerLine.count { it == ',' }
        val tab = headerLine.count { it == '\t' }
        return when {
            tab > semi && tab > comma -> '\t'
            semi >= comma -> ';'
            else -> ','
        }
    }

    private fun writeAndShareCsv(
        context: Context,
        fileName: String,
        csvBody: String,
        subject: String,
        summary: String
    ): File {
        val utf8Bom = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())
        val payload = csvBody.toByteArray(Charsets.UTF_8)

        // Kalici uygulama ici kopya (dosya secici olmayan cihaz/emulatorde bile aninda geri yuklenebilir)
        runCatching {
            val persistentDir = File(context.filesDir, "exports").apply { mkdirs() }
            FileOutputStream(File(persistentDir, fileName)).use { fos ->
                fos.write(utf8Bom)
                fos.write(payload)
            }
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val csvFile = File(exportDir, fileName)
        FileOutputStream(csvFile).use { fos ->
            fos.write(utf8Bom)
            fos.write(payload)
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
        runCatching { context.startActivity(chooser) }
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

    private fun isSaneDate(date: Date): Boolean {
        val cal = Calendar.getInstance().apply { time = date }
        val year = cal.get(Calendar.YEAR)
        return year in 2000..2100
    }

    private fun parseDateToEpochDay(raw: String): Long? {
        val cleaned = raw.trim()
        if (cleaned.isBlank()) return null
        // Excel seri tarihi destegi (ornegin .xlsx icinden "45678" gibi sayi gelirse: 1899-12-30 + N gun)
        val serial = cleaned.replace(",", ".").toDoubleOrNull()
        if (serial != null && serial in 36526.0..73050.0) {
            // 1899-12-30 = epochDay -25569
            return serial.toLong() - 25569L
        }
        val formats = listOf("dd.MM.yyyy", "yyyy-MM-dd", "dd/MM/yyyy", "dd.MM.yy", "dd/MM/yy")
        for (pattern in formats) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(cleaned)
            }.getOrNull()
            if (parsed != null && isSaneDate(parsed)) {
                return LocalDayHelper.todayEpochDay(parsed.time)
            }
        }
        return null
    }

    private fun parseDateTimeMillis(dateStr: String, timeStr: String): Long? {
        val cleanDate = dateStr.trim()
        if (cleanDate.isBlank()) return null
        val epochDay = parseDateToEpochDay(cleanDate) ?: return null
        val cleanTime = timeStr.trim()
        if (cleanTime.isNotBlank()) {
            val timeParts = cleanTime.split(":")
            val hour = timeParts.getOrNull(0)?.toIntOrNull()
            val minute = timeParts.getOrNull(1)?.toIntOrNull()
            if (hour != null && minute != null && hour in 0..23 && minute in 0..59) {
                val cal = Calendar.getInstance().apply {
                    timeInMillis = LocalDayHelper.epochDayToNoonMillis(epochDay)
                    set(Calendar.HOUR_OF_DAY, hour)
                    set(Calendar.MINUTE, minute)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                return cal.timeInMillis
            }
        }
        return LocalDayHelper.epochDayToNoonMillis(epochDay)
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
