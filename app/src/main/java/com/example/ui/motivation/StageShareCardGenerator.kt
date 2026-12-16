package com.example.ui.motivation

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.example.R
import com.example.domain.model.IdentityStageSpec
import java.io.File
import java.io.FileOutputStream

/**
 * Gizlilik-oncelikli paylasim karti verisi:
 * Yalnizca evre adi, Roma rakami, birikim gun sayisi ve uygulama markasi icerir.
 * Hicbir aliskanlik adi, kayit veya ozel not bu modele ASLA alinmaz.
 */
data class StageShareCardPayload(
    val romanNumeral: String,
    val stageTitle: String,
    val accumulationDays: Int,
    val brandTitle: String = "Kimlik & İz"
) {
    fun renderedTextLines(): List<String> = listOf(
        brandTitle,
        "EVRE $romanNumeral",
        stageTitle,
        "$accumulationDays gün"
    )
}

object StageShareCardGenerator {

    fun buildPayload(
        stage: IdentityStageSpec,
        accumulationDays: Int
    ): StageShareCardPayload = StageShareCardPayload(
        romanNumeral = stage.romanNumeral,
        stageTitle = stage.title,
        accumulationDays = accumulationDays.coerceAtLeast(0)
    )

    /**
     * 1080x1080 kurumsal paylasim gorseli uretir.
     * Gorselde yalnizca logo, evre adi ve gun sayisi yer alir; aliskanlik adlari kesinlikle yer almaz.
     */
    fun renderBitmap(
        context: Context,
        payload: StageShareCardPayload
    ): Bitmap {
        val size = 1080
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // Derin gece laciverti zemin (#0C1323)
        canvas.drawColor(Color.parseColor("#0C1323"))

        // Ince altin cerceve
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.parseColor("#4DE5BE5C")
        }
        canvas.drawRoundRect(RectF(56f, 56f, size - 56f, size - 56f), 48f, 48f, framePaint)

        // Ustte yumusak isik halkasi
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#1AE5BE5C")
        }
        canvas.drawCircle(size / 2f, 310f, 165f, haloPaint)

        // 7 Evreli Parmak Izi logosu
        val logoBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.kimlik_seven_stage_logo_1797149788422)
        }.getOrNull()
        if (logoBitmap != null) {
            val logoSize = 240
            val left = (size - logoSize) / 2
            val top = 190
            canvas.drawBitmap(
                logoBitmap,
                null,
                Rect(left, top, left + logoSize, top + logoSize),
                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
            )
        }

        val lines = payload.renderedTextLines()

        // Evre etiketi
        val numeralPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5BE5C")
            textSize = 36f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.22f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(lines[1], size / 2f, 535f, numeralPaint)

        // Evre adi (ana baslik)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F8FAFC")
            textSize = 84f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        canvas.drawText(lines[2], size / 2f, 640f, titlePaint)

        // Gun sayisi rozeti
        val pillRect = RectF(size / 2f - 190f, 700f, size / 2f + 190f, 796f)
        val pillBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = Color.parseColor("#243B82F6")
        }
        val pillBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.parseColor("#8060A5FA")
        }
        canvas.drawRoundRect(pillRect, 48f, 48f, pillBgPaint)
        canvas.drawRoundRect(pillRect, 48f, 48f, pillBorderPaint)

        val daysPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 46f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(lines[3], size / 2f, 764f, daysPaint)

        // Alt marka imzasi
        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 32f
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(lines[0], size / 2f, 945f, brandPaint)

        return bitmap
    }

    fun shareStageCard(
        context: Context,
        stage: IdentityStageSpec,
        accumulationDays: Int
    ): Result<File> = runCatching {
        val payload = buildPayload(stage, accumulationDays)
        val bitmap = renderBitmap(context, payload)
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "kimlik_evre_${stage.level}.png")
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
                "Evre ${payload.romanNumeral} • ${payload.stageTitle} • ${payload.accumulationDays} gün"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Evre kartını paylaş").apply {
            if (context !is android.app.Activity) {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        com.example.ui.security.AppLockTimeoutPolicy.markExternalFlowLaunching()
        context.startActivity(chooser)
        file
    }
}
