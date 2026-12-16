package com.example.ui.insights

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.repository.MonthlySummaryCardData
import com.example.data.repository.YearlyHeatmapDay
import com.example.domain.model.LocalDayHelper
import java.io.File
import java.io.FileOutputStream
import kotlin.math.roundToInt

/**
 * Yillik Kimlik Iz Haritasi (Son 52 hafta / 364 gun):
 * Yatay kaydirilabilir mozaik isi haritasi + dokunulabilen gun detayi.
 */
@Composable
fun YearlyIdentityHeatmapCard(
    days: List<YearlyHeatmapDay>,
    modifier: Modifier = Modifier
) {
    val activeDaysCount = remember(days) { days.count { it.completedCount > 0 } }
    val perfectDaysCount = remember(days) { days.count { it.scheduledCount > 0 && it.completionPercent >= 100 } }
    val avgPercent = remember(days) {
        val scheduled = days.filter { it.scheduledCount > 0 }
        if (scheduled.isEmpty()) 0 else scheduled.map { it.completionPercent }.average().roundToInt()
    }
    var selectedDay by remember(days) { mutableStateOf(days.lastOrNull()) }
    val scrollState = rememberScrollState()

    // En guncel haftaya (sag uca) otomatik kaydir
    LaunchedEffect(days.size) {
        if (days.isNotEmpty()) {
            scrollState.scrollTo(scrollState.maxValue)
        }
    }

    // 7'lik hafta sutunlarina bol
    val weeks = remember(days) {
        if (days.isEmpty()) emptyList()
        else {
            val firstDow = LocalDayHelper.dayOfWeekIndexFromEpochDay(days.first().epochDay)
            val padded = List<YearlyHeatmapDay?>(firstDow) { null } + days
            padded.chunked(7)
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("yearly_identity_heatmap_card"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.GridView,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Yıllık Kimlik İz Haritası",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Son 52 haftalık günlük tamamlama yoğunluğun",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 3 Ozet KPI
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeatmapKpiPill(label = "Aktif Gün", value = "$activeDaysCount", modifier = Modifier.weight(1f))
                HeatmapKpiPill(label = "Tam Gün", value = "$perfectDaysCount", modifier = Modifier.weight(1f))
                HeatmapKpiPill(label = "Yıllık Ort.", value = "%$avgPercent", modifier = Modifier.weight(1f))
            }

            // Yatay kaydirilabilir 52 hafta mozaigi
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Sol eksen: Pzt / Çar / Cum etiketleri
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    listOf("Pzt", "", "Çar", "", "Cum", "", "Paz").forEach { lbl ->
                        Box(
                            modifier = Modifier.height(13.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(scrollState),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    weeks.forEach { week ->
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (rowIdx in 0 until 7) {
                                val cell = week.getOrNull(rowIdx)
                                val cellColor = if (cell == null) {
                                    Color.Transparent
                                } else {
                                    heatmapLevelColor(
                                        percent = cell.completionPercent,
                                        hasActivity = cell.completedCount > 0,
                                        primary = MaterialTheme.colorScheme.primary,
                                        emptyColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                    )
                                }
                                val isSelected = cell != null && selectedDay?.epochDay == cell.epochDay
                                Box(
                                    modifier = Modifier
                                        .size(13.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(cellColor)
                                        .then(
                                            if (cell != null) {
                                                Modifier.clickable { selectedDay = cell }
                                            } else {
                                                Modifier
                                            }
                                        )
                                        .then(
                                            if (isSelected) {
                                                Modifier.background(Color.Transparent)
                                            } else {
                                                Modifier
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }

            // Secili Gun Detayi + Renk Skalasi
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val infoText = selectedDay?.let { d ->
                    val dateStr = LocalDayHelper.formatEpochDayShort(d.epochDay)
                    if (d.scheduledCount > 0) {
                        "$dateStr: ${d.completedCount}/${d.scheduledCount} (%${d.completionPercent})"
                    } else {
                        "$dateStr: Kayıt yok"
                    }
                } ?: "Günü incelemek için kareye dokun"
                Text(
                    text = infoText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text("Az", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    listOf(0, 25, 55, 85, 100).forEach { pct ->
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    heatmapLevelColor(
                                        percent = pct,
                                        hasActivity = pct > 0,
                                        primary = MaterialTheme.colorScheme.primary,
                                        emptyColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                    )
                                )
                        )
                    }
                    Text("Tam", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/**
 * Aylik Kimlik Ozeti ve Paylasilabilir Gorsel Kart:
 * Gizlilik ilkesi: Paylasim gorselinde hicbir aliskanlik adi ASLA yer almaz.
 */
@Composable
fun MonthlySummarySectionCard(
    summaries: List<MonthlySummaryCardData>,
    modifier: Modifier = Modifier
) {
    if (summaries.isEmpty()) return
    val context = LocalContext.current
    var selectedIdx by remember(summaries.size) { mutableIntStateOf(0) }
    val current = summaries.getOrNull(selectedIdx) ?: summaries.first()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("monthly_summary_card"),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "AYLIK ÖZET KARTI",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = current.monthYearLabel,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (selectedIdx < summaries.lastIndex) selectedIdx++ },
                        enabled = selectedIdx < summaries.lastIndex
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Önceki ay")
                    }
                    IconButton(
                        onClick = { if (selectedIdx > 0) selectedIdx-- },
                        enabled = selectedIdx > 0
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Sonraki ay")
                    }
                }
            }

            // Aylik mini mozaik (7 sutunlu izgara)
            val rows = remember(current.dailyPercentsInMonth) {
                current.dailyPercentsInMonth.chunked(7)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                rows.forEach { weekRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        for (c in 0 until 7) {
                            val pct = weekRow.getOrNull(c)
                            val color = when {
                                pct == null -> Color.Transparent
                                pct < 0 -> MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.35f)
                                else -> heatmapLevelColor(
                                    percent = pct,
                                    hasActivity = pct > 0,
                                    primary = MaterialTheme.colorScheme.primary,
                                    emptyColor = MaterialTheme.colorScheme.surfaceContainerHighest
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(14.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(color)
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeatmapKpiPill(label = "Ortalama", value = "%${current.avgCompletionPercent}", modifier = Modifier.weight(1f))
                HeatmapKpiPill(label = "Aktif Gün", value = "${current.activeDays}", modifier = Modifier.weight(1f))
                HeatmapKpiPill(label = "Tam Gün", value = "${current.perfectDays}", modifier = Modifier.weight(1f))
                HeatmapKpiPill(label = "En İyi Seri", value = "${current.bestStreakInMonth}g", modifier = Modifier.weight(1f))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Evre ${current.currentStageRoman} • ${current.currentStageTitle} • ${current.accumulationDays}g",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                FilledTonalButton(
                    onClick = { MonthlySummaryShareGenerator.shareMonthlyCard(context, current) },
                    modifier = Modifier.testTag("monthly_summary_share_btn")
                ) {
                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Kartı Paylaş")
                }
            }
        }
    }
}

@Composable
private fun HeatmapKpiPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun heatmapLevelColor(
    percent: Int,
    hasActivity: Boolean,
    primary: Color,
    emptyColor: Color
): Color = when {
    !hasActivity || percent <= 0 -> emptyColor
    percent < 36 -> primary.copy(alpha = 0.28f)
    percent < 70 -> primary.copy(alpha = 0.55f)
    percent < 100 -> primary.copy(alpha = 0.80f)
    else -> primary
}

/**
 * Gizlilik-oncelikli Aylik Ozet Paylasim Karti Ureticisi:
 * Hicbir aliskanlik adi icermez; yalnizca ay adi, evre, mini mozaik, ortalama % ve aktif gun gosterir.
 */
object MonthlySummaryShareGenerator {

    fun renderBitmap(
        context: Context,
        summary: MonthlySummaryCardData
    ): Bitmap {
        val width = 1080
        val height = 1350
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bitmap)

        // Derin gece laciverti zemin
        canvas.drawColor(AndroidColor.parseColor("#0C1323"))

        // Altin cerceve
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = AndroidColor.parseColor("#4DE5BE5C")
        }
        canvas.drawRoundRect(RectF(48f, 48f, width - 48f, height - 48f), 44f, 44f, framePaint)

        // Logo
        val logoBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.kimlik_seven_stage_logo_1797149788422)
        }.getOrNull()
        if (logoBitmap != null) {
            val logoSize = 150
            val left = (width - logoSize) / 2
            canvas.drawBitmap(
                logoBitmap,
                null,
                Rect(left, 108, left + logoSize, 108 + logoSize),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
        }

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#E5BE5C")
            textSize = 32f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.20f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("AYLIK KİMLİK İZİ", width / 2f, 325f, labelPaint)

        val monthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F8FAFC")
            textSize = 72f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText(summary.monthYearLabel, width / 2f, 412f, monthPaint)

        val stagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#94A3B8")
            textSize = 36f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(
            "Evre ${summary.currentStageRoman} · ${summary.currentStageTitle} · ${summary.accumulationDays} gün birikim",
            width / 2f,
            474f,
            stagePaint
        )

        // Mini mozaik takvim
        val gridLeft = 140f
        val gridTop = 540f
        val cols = 7
        val gap = 16f
        val cellW = (width - 280f - gap * (cols - 1)) / cols
        val cellH = 62f
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

        summary.dailyPercentsInMonth.forEachIndexed { idx, pct ->
            val r = idx / cols
            val c = idx % cols
            val left = gridLeft + c * (cellW + gap)
            val top = gridTop + r * (cellH + gap)
            cellPaint.color = when {
                pct < 0 -> AndroidColor.parseColor("#162033")
                pct == 0 -> AndroidColor.parseColor("#1E293B")
                pct < 40 -> AndroidColor.parseColor("#1D4ED8")
                pct < 75 -> AndroidColor.parseColor("#3B82F6")
                pct < 100 -> AndroidColor.parseColor("#60A5FA")
                else -> AndroidColor.parseColor("#E5BE5C")
            }
            canvas.drawRoundRect(RectF(left, top, left + cellW, top + cellH), 14f, 14f, cellPaint)
        }

        // Alt 3 KPI kutusu
        val kpiTop = 980f
        val kpiBoxW = 280f
        val kpiGap = 30f
        val kpiStart = (width - (kpiBoxW * 3 + kpiGap * 2)) / 2f
        val kpiBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AndroidColor.parseColor("#162238") }
        val kpiValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#F8FAFC")
            textSize = 54f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val kpiLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#94A3B8")
            textSize = 28f
            textAlign = Paint.Align.CENTER
        }
        val kpis = listOf(
            "%${summary.avgCompletionPercent}" to "Ortalama",
            "${summary.activeDays} gün" to "Aktif Gün",
            "${summary.perfectDays} gün" to "Tam Gün"
        )
        kpis.forEachIndexed { idx, (value, lbl) ->
            val x = kpiStart + idx * (kpiBoxW + kpiGap)
            canvas.drawRoundRect(RectF(x, kpiTop, x + kpiBoxW, kpiTop + 165f), 28f, 28f, kpiBg)
            canvas.drawText(value, x + kpiBoxW / 2f, kpiTop + 84f, kpiValPaint)
            canvas.drawText(lbl, x + kpiBoxW / 2f, kpiTop + 134f, kpiLblPaint)
        }

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = AndroidColor.parseColor("#64748B")
            textSize = 30f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        canvas.drawText("Kimlik & İz", width / 2f, 1252f, brandPaint)

        return bitmap
    }

    fun shareMonthlyCard(
        context: Context,
        summary: MonthlySummaryCardData
    ): Result<File> = runCatching {
        val bitmap = renderBitmap(context, summary)
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "kimlik_aylik_${summary.year}_${summary.monthZeroBased + 1}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(
                Intent.EXTRA_TEXT,
                "${summary.monthYearLabel} • %${summary.avgCompletionPercent} ortalama • ${summary.activeDays} aktif gün"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Aylık özet kartını paylaş").apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
        context.startActivity(chooser)
        file
    }
}
