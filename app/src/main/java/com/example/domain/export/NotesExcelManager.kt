package com.example.domain.export

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.local.dao.PlanAndReviewDao
import com.example.data.local.entity.PersonalNoteEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class NotesExcelImportResult(
    val addedCount: Int,
    val updatedCount: Int,
    val skippedCount: Int
) {
    val totalProcessed: Int get() = addedCount + updatedCount
}

/**
 * Sadece "Notlar" kartlari icin ozel, Microsoft Excel ve Google Sheets uyumlu (UTF-8 BOM + ';')
 * disa aktarma ve mevcut notlara eklemeli (non-destructive) ice aktarma motoru.
 */
object NotesExcelManager {

    private const val DELIMITER = ";"
    private val TR_LOCALE: Locale = Locale.forLanguageTag("tr-TR")

    fun suggestedFileName(): String {
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        return "kimlik_iz_notlar_$stamp.csv"
    }

    /**
     * Sadece kisisel not kartlarini temiz 6 sutunlu Excel CSV formatinda uretir.
     * Cok satirli Kriz Kartlari ve Rahip Modu icerikleri RFC-4180 tirnaklari icinde eksiksiz korunur.
     */
    fun buildNotesCsv(notes: List<PersonalNoteEntity>): String {
        val dateFmt = SimpleDateFormat("dd.MM.yyyy", TR_LOCALE)
        val timeFmt = SimpleDateFormat("HH:mm", TR_LOCALE)

        val sb = StringBuilder()
        sb.appendLine(
            listOf(
                "Başlık",
                "Kategori",
                "Durum",
                "İçerik",
                "Tarih",
                "Saat"
            ).joinToString(DELIMITER) { escapeCsv(it) }
        )

        notes
            .sortedWith(compareByDescending<PersonalNoteEntity> { it.isPinned }.thenByDescending { it.updatedAt })
            .forEach { note ->
                val date = Date(note.updatedAt)
                sb.appendLine(
                    listOf(
                        note.title,
                        note.category.ifBlank { "Genel" },
                        if (note.isPinned) "Sabitli" else "Aktif",
                        note.content,
                        dateFmt.format(date),
                        timeFmt.format(date)
                    ).joinToString(DELIMITER) { escapeCsv(it) }
                )
            }

        return sb.toString()
    }

    suspend fun writeNotesCsvToUri(
        context: Context,
        uri: Uri,
        notes: List<PersonalNoteEntity>
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val csvBody = buildNotesCsv(notes)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                // UTF-8 BOM: Microsoft Excel'in Turkce karakterleri dogrudan dogru acmasi icin
                out.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
                out.write(csvBody.toByteArray(Charsets.UTF_8))
            } ?: error("Hedef dosya açılamadı")
            notes.size
        }
    }

    suspend fun shareNotesCsv(
        context: Context,
        notes: List<PersonalNoteEntity>
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val csvBody = buildNotesCsv(notes)
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val csvFile = File(exportDir, suggestedFileName())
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
                putExtra(Intent.EXTRA_SUBJECT, "Kimlik & İz — Notlarım (Excel CSV)")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "Toplam ${notes.size} not kartı Excel uyumlu UTF-8 CSV dosyası olarak hazırlandı."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Notları Excel (CSV) Paylaş").apply {
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
            context.startActivity(chooser)
            csvFile
        }
    }

    suspend fun importNotesFromUri(
        context: Context,
        uri: Uri,
        planDao: PlanAndReviewDao
    ): Result<NotesExcelImportResult> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = UnifiedExcelManager.readUriBytesSafely(context, uri)
            if (bytes.isEmpty()) error("Seçilen dosya boş.")
            val text = when {
                UnifiedExcelManager.isZipArchive(bytes) -> {
                    val rows = UnifiedExcelManager.parseXlsxRowsFromBytes(bytes)
                    rows.joinToString("\n") { r -> r.joinToString(DELIMITER) { escapeCsv(it) } }
                }
                UnifiedExcelManager.isLegacyXlsBinary(bytes) -> {
                    error("Eski .xls formatı desteklenmiyor. Dosyayı CSV veya .xlsx olarak kaydedip yükle.")
                }
                UnifiedExcelManager.isUnsupportedBinaryFile(bytes) -> {
                    error("Desteklenmeyen dosya türü. Lütfen .csv veya .xlsx dosyası seç.")
                }
                else -> decodeCsvBytes(bytes)
            }
            importNotesFromCsvText(csvText = text, planDao = planDao)
        }
    }

    internal fun decodeCsvBytes(bytes: ByteArray): String {
        if (bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte()
        ) {
            return String(bytes, 3, bytes.size - 3, Charsets.UTF_8)
        }
        return runCatching {
            val decoder = Charsets.UTF_8.newDecoder()
                .onMalformedInput(java.nio.charset.CodingErrorAction.REPORT)
                .onUnmappableCharacter(java.nio.charset.CodingErrorAction.REPORT)
            decoder.decode(java.nio.ByteBuffer.wrap(bytes)).toString()
        }.getOrElse {
            String(bytes, java.nio.charset.Charset.forName("windows-1254"))
        }
    }

    /**
     * Bir CSV metninin Notlar-ozel Excel formatinda olup olmadigini tespit eder.
     * UnifiedExcelManager tarafindan da kullanilir.
     */
    fun isNotesOnlyHeader(headersLower: List<String>): Boolean {
        if (headersLower.any { it.contains("kayıt türü") || it.contains("kayit turu") }) return false
        val hasTitle = headersLower.any { it == "başlık" || it == "baslik" || it == "title" || it == "not başlığı" || it == "not basligi" }
        val hasContentOrCategory = headersLower.any {
            it == "içerik" || it == "icerik" || it == "content" || it == "not" || it == "metin" || it == "açıklama" || it == "aciklama" ||
                it == "kategori" || it == "category"
        }
        return hasTitle && hasContentOrCategory
    }

    /**
     * Excel CSV'den sadece not kartlarini okuyarak mevcut notlarin uzerine ekler / gunceller.
     * Mevcut notlari asla silmez:
     * - Yeni baslikli satirlar yeni not olarak eklenir.
     * - Ayni baslikli not zaten varsa ve icerik/kategori/sabitlik degistiyse guncellenir.
     * - Birebir ayni not tekrar yuklenirse cift kayit olusturmadan atlanir.
     */
    suspend fun importNotesFromCsvText(
        csvText: String,
        planDao: PlanAndReviewDao
    ): NotesExcelImportResult = withContext(Dispatchers.IO) {
        val cleaned = csvText.removePrefix("\uFEFF")
        if (cleaned.isBlank()) return@withContext NotesExcelImportResult(0, 0, 0)

        val firstNonEmptyLine = cleaned.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        val delimiter = detectDelimiter(firstNonEmptyLine)
        val rows = parseCsvRows(cleaned, delimiter)
        if (rows.isEmpty()) return@withContext NotesExcelImportResult(0, 0, 0)

        val firstRowLower = rows.first().map { it.trim().lowercase(TR_LOCALE) }
        val isUnifiedFormat = firstRowLower.any { it.contains("kayıt türü") || it.contains("kayit turu") }

        val titleColIdx = firstRowLower.indexOfFirst {
            it == "başlık" || it == "baslik" || it == "title" || it.contains("başlık") || it.contains("baslik")
        }
        val categoryColIdx = firstRowLower.indexOfFirst {
            it == "kategori" || it == "category" || it.contains("kategori")
        }
        val statusColIdx = firstRowLower.indexOfFirst {
            it == "durum" || it == "sabitli" || it == "pin" || it.contains("durum") || it.contains("sabit")
        }
        val contentColIdx = firstRowLower.indexOfFirst {
            it == "içerik" || it == "icerik" || it == "content" || it == "metin" || it == "açıklama" || it == "aciklama" ||
                it == "not" || it.contains("içerik") || it.contains("icerik")
        }
        val dateColIdx = firstRowLower.indexOfFirst { it == "tarih" || it == "date" }
        val timeColIdx = firstRowLower.indexOfFirst { it == "saat" || it == "time" }

        val hasRecognizedHeader = isUnifiedFormat || titleColIdx >= 0 || contentColIdx >= 0 || categoryColIdx >= 0
        val startRowIdx = if (hasRecognizedHeader) 1 else 0

        val existingByTitle = planDao.getAllNotesOnce()
            .associateBy { it.title.trim().lowercase(TR_LOCALE) }
            .toMutableMap()

        var addedCount = 0
        var updatedCount = 0
        var skippedCount = 0
        val baseNow = System.currentTimeMillis()

        for (rowIdx in startRowIdx until rows.size) {
            val cols = rows[rowIdx]
            if (cols.all { it.isBlank() }) continue

            val parsed = if (isUnifiedFormat) {
                val recordType = cols.getOrNull(0)?.trim().orEmpty().lowercase(TR_LOCALE)
                // Birlesik Excel dosyasindan sadece "Not" satirlarini al (yansima/aliskanlik/farkindalik haric)
                if (recordType != "not") continue
                val dateStr = cols.getOrNull(1)?.trim().orEmpty()
                val timeStr = cols.getOrNull(2)?.trim().orEmpty()
                val title = cols.getOrNull(3)?.trim().orEmpty()
                val statusStr = cols.getOrNull(4)?.trim().orEmpty()
                val category = cols.getOrNull(6)?.trim().orEmpty().ifBlank { "Genel" }
                val content = cols.getOrNull(7)?.trim().orEmpty()
                val ts = parseDateTimeMillis(dateStr, timeStr) ?: (baseNow + rowIdx)
                ParsedNoteRow(
                    title = title,
                    category = category,
                    isPinned = parsePinned(statusStr),
                    content = content,
                    timestampMillis = ts
                )
            } else if (hasRecognizedHeader) {
                val title = if (titleColIdx >= 0) cols.getOrNull(titleColIdx)?.trim().orEmpty() else ""
                val category = if (categoryColIdx >= 0) cols.getOrNull(categoryColIdx)?.trim().orEmpty() else ""
                val statusStr = if (statusColIdx >= 0) cols.getOrNull(statusColIdx)?.trim().orEmpty() else ""
                val content = if (contentColIdx >= 0) cols.getOrNull(contentColIdx)?.trim().orEmpty() else ""
                val dateStr = if (dateColIdx >= 0) cols.getOrNull(dateColIdx)?.trim().orEmpty() else ""
                val timeStr = if (timeColIdx >= 0) cols.getOrNull(timeColIdx)?.trim().orEmpty() else ""
                val ts = parseDateTimeMillis(dateStr, timeStr) ?: (baseNow + rowIdx)
                ParsedNoteRow(
                    title = title,
                    category = category.ifBlank { "Genel" },
                    isPinned = parsePinned(statusStr),
                    content = content,
                    timestampMillis = ts
                )
            } else {
                // Basliksiz basit Excel tablosu:
                // 2 sutun -> [Baslik, Icerik]
                // 3+ sutun -> [Baslik, Kategori, Icerik] (veya 4+ ise [Baslik, Kategori, Durum, Icerik])
                when {
                    cols.size >= 4 -> ParsedNoteRow(
                        title = cols[0].trim(),
                        category = cols[1].trim().ifBlank { "Genel" },
                        isPinned = parsePinned(cols[2].trim()),
                        content = cols[3].trim(),
                        timestampMillis = baseNow + rowIdx
                    )
                    cols.size == 3 -> ParsedNoteRow(
                        title = cols[0].trim(),
                        category = cols[1].trim().ifBlank { "Genel" },
                        isPinned = false,
                        content = cols[2].trim(),
                        timestampMillis = baseNow + rowIdx
                    )
                    cols.size == 2 -> ParsedNoteRow(
                        title = cols[0].trim(),
                        category = "Genel",
                        isPinned = false,
                        content = cols[1].trim(),
                        timestampMillis = baseNow + rowIdx
                    )
                    else -> ParsedNoteRow(
                        title = cols[0].trim().take(60),
                        category = "Genel",
                        isPinned = false,
                        content = cols[0].trim(),
                        timestampMillis = baseNow + rowIdx
                    )
                }
            }

            val cleanContent = parsed.content.trim()
            val cleanTitle = parsed.title.trim().ifBlank {
                cleanContent.lineSequence().firstOrNull()?.take(48)?.trim().orEmpty()
            }
            if (cleanTitle.isBlank() && cleanContent.isBlank()) continue

            val key = cleanTitle.lowercase(TR_LOCALE)
            val existing = existingByTitle[key]
            if (existing != null) {
                val unchanged = existing.content.trim() == cleanContent &&
                    existing.category.trim().equals(parsed.category.trim(), ignoreCase = true) &&
                    existing.isPinned == parsed.isPinned
                if (unchanged) {
                    skippedCount++
                    continue
                }
                val updated = existing.copy(
                    title = cleanTitle,
                    content = cleanContent,
                    category = parsed.category.ifBlank { existing.category },
                    isPinned = parsed.isPinned,
                    updatedAt = maxOf(parsed.timestampMillis, existing.updatedAt + 1L)
                )
                planDao.upsertNote(updated)
                existingByTitle[key] = updated
                updatedCount++
            } else {
                val created = PersonalNoteEntity(
                    title = cleanTitle,
                    content = cleanContent,
                    category = parsed.category.ifBlank { "Genel" },
                    isPinned = parsed.isPinned,
                    createdAt = parsed.timestampMillis,
                    updatedAt = parsed.timestampMillis
                )
                val newId = planDao.upsertNote(created)
                existingByTitle[key] = created.copy(id = if (newId > 0L) newId else 0L)
                addedCount++
            }
        }

        NotesExcelImportResult(
            addedCount = addedCount,
            updatedCount = updatedCount,
            skippedCount = skippedCount
        )
    }

    private data class ParsedNoteRow(
        val title: String,
        val category: String,
        val isPinned: Boolean,
        val content: String,
        val timestampMillis: Long
    )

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

    private fun parsePinned(raw: String): Boolean {
        val lower = raw.trim().lowercase(TR_LOCALE)
        return lower.contains("sabit") || lower == "evet" || lower == "true" || lower == "1" || lower.contains("pin")
    }

    private fun parseDateTimeMillis(dateStr: String, timeStr: String): Long? {
        if (dateStr.isBlank()) return null
        val combined = if (timeStr.isNotBlank()) "$dateStr $timeStr" else "$dateStr 12:00"
        val formats = listOf(
            "dd.MM.yyyy HH:mm",
            "yyyy-MM-dd HH:mm",
            "dd/MM/yyyy HH:mm",
            "dd.MM.yyyy",
            "yyyy-MM-dd"
        )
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
