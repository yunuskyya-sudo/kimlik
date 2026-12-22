package com.example.domain.export

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.domain.model.AwarenessEntrySummary
import com.example.domain.model.LocalDayHelper
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Farkindalik ve Aliskanlik verilerini Microsoft Excel & Google Sheets ile tam uyumlu
 * UTF-8 BOM + noktali virgul (;) ayiricili CSV dosyalari olarak disari aktarir.
 * Sinirsiz kayit (gunde 20-100+ not dahil) ve tam Turkce karakter destegi sunar.
 */
object AwarenessExcelExporter {

    private const val DELIMITER = ";"

    fun exportAndShareCsv(
        context: Context,
        entries: List<AwarenessEntrySummary>,
        scopeLabel: String = "tum"
    ): Result<File> = runCatching {
        val trLocale = Locale("tr", "TR")
        val dateFmt = SimpleDateFormat("dd.MM.yyyy", trLocale)
        val dayNameFmt = SimpleDateFormat("EEEE", trLocale)
        val timeFmt = SimpleDateFormat("HH:mm:ss", trLocale)

        // Ayni gun icindeki kayitlara kronolojik sira numarasi (#1..#100) ver
        val sortedAsc = entries.sortedBy { it.createdAt }
        val dayCounters = mutableMapOf<Long, Int>()
        val sequenceById = mutableMapOf<Long, Int>()
        sortedAsc.forEach { entry ->
            val day = LocalDayHelper.todayEpochDay(entry.createdAt)
            val nextNum = (dayCounters[day] ?: 0) + 1
            dayCounters[day] = nextNum
            sequenceById[entry.id] = nextNum
        }

        val sb = StringBuilder()
        sb.appendLine(
            listOf(
                "Tarih",
                "Gün",
                "Gün İçi Sıra",
                "Saat",
                "1. Şu An Ne Yapıyorum?",
                "2. Duygular ve Yoğunluk (1-10)",
                "Ortalama Yoğunluk",
                "Duygu / Beden Notu",
                "3. Otomatik Düşünce",
                "Düşünce Kategorisi",
                "Detaylı Düşünce Notu",
                "Bağlı Alışkanlık",
                "Bağlı Kimlik",
                "Dürtü Anı Kaydı"
            ).joinToString(DELIMITER) { escapeCsv(it) }
        )

        entries.sortedByDescending { it.createdAt }.forEach { entry ->
            val date = Date(entry.createdAt)
            val emotionsFormatted = entry.emotions.joinToString(", ") { "${it.name} (${it.intensity}/10)" }
            val avgIntensity = if (entry.emotions.isNotEmpty()) {
                String.format(trLocale, "%.1f", entry.emotions.map { it.intensity }.average())
            } else {
                ""
            }

            sb.appendLine(
                listOf(
                    dateFmt.format(date),
                    dayNameFmt.format(date),
                    "#${sequenceById[entry.id] ?: 1}",
                    timeFmt.format(date),
                    entry.activityLabel,
                    emotionsFormatted,
                    avgIntensity,
                    entry.emotionNote,
                    entry.thoughtLabel,
                    entry.thoughtCategoryName.orEmpty(),
                    entry.thoughtNote,
                    entry.linkedHabitTitle.orEmpty(),
                    entry.linkedIdentityTitle.orEmpty(),
                    if (entry.isUrgeTriggered) "Evet" else "Hayır"
                ).joinToString(DELIMITER) { escapeCsv(it) }
            )
        }

        writeAndShareCsvFile(
            context = context,
            fileNamePrefix = "kimlik_iz_farkindalik_${sanitize(scopeLabel)}",
            csvBody = sb.toString(),
            subject = "Kimlik & İz — Farkındalık Günlüğü (Excel CSV)",
            summaryText = "Toplam ${entries.size} farkındalık kaydı Excel uyumlu UTF-8 CSV olarak dışa aktarıldı."
        )
    }

    private fun writeAndShareCsvFile(
        context: Context,
        fileNamePrefix: String,
        csvBody: String,
        subject: String,
        summaryText: String
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
        val csvFile = File(exportDir, "${fileNamePrefix}_$stamp.csv")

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
            putExtra(Intent.EXTRA_TEXT, summaryText)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val chooser = Intent.createChooser(shareIntent, "Excel (CSV) Olarak Kaydet / Paylaş").apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
        context.startActivity(chooser)
        return csvFile
    }

    private fun sanitize(value: String): String =
        value.lowercase(Locale.US).replace(Regex("[^a-z0-9_]"), "_").ifBlank { "tum" }

    private fun escapeCsv(value: String): String {
        val normalized = value.replace("\r\n", " ").replace("\n", " ").trim()
        val escaped = normalized.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
