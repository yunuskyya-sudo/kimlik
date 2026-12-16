package com.example.domain.backup

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * Profil fotografini izin gerektirmeden Android Photo Picker URI'sinden okur,
 * merkez kare kirpip 512x512 JPEG olarak uygulama ozel klasorunde (filesDir/profile_avatar.jpg) saklar.
 * Ayrica yerel yedek / geri yukleme icin Base64 donusumu saglar.
 */
object ProfilePhotoStorage {

    private const val FILE_NAME = "profile_avatar.jpg"
    private const val TARGET_SIZE_PX = 512
    private const val JPEG_QUALITY = 88

    fun avatarFile(context: Context): File = File(context.filesDir, FILE_NAME)

    fun saveFromUri(context: Context, uri: Uri): Result<String> = runCatching {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Fotoğraf okunamadı.")
        saveFromBytes(context, rawBytes).getOrThrow()
    }

    fun saveFromBytes(context: Context, rawBytes: ByteArray): Result<String> = runCatching {
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
            ?: error("Geçersiz görsel dosyası.")
        val cropped = centerCropSquareAndScale(decoded, TARGET_SIZE_PX)
        if (cropped !== decoded) {
            decoded.recycle()
        }
        val targetFile = avatarFile(context)
        FileOutputStream(targetFile).use { fos ->
            cropped.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, fos)
            fos.flush()
        }
        cropped.recycle()
        targetFile.absolutePath
    }

    fun deletePhoto(context: Context, currentPath: String = ""): Boolean {
        var deleted = false
        val defaultFile = avatarFile(context)
        if (defaultFile.exists()) {
            deleted = defaultFile.delete() || deleted
        }
        if (currentPath.isNotBlank()) {
            val custom = File(currentPath)
            if (custom.exists() && custom.absolutePath != defaultFile.absolutePath) {
                deleted = custom.delete() || deleted
            }
        }
        return deleted
    }

    fun encodeExistingToBase64(context: Context, currentPath: String = ""): String? {
        val file = resolveExistingFile(context, currentPath) ?: return null
        return runCatching {
            val bytes = file.readBytes()
            if (bytes.isEmpty()) null else Base64.encodeToString(bytes, Base64.NO_WRAP)
        }.getOrNull()
    }

    fun restoreFromBase64(context: Context, base64: String?): String? {
        if (base64.isNullOrBlank()) return null
        return runCatching {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            if (bytes.isEmpty()) return null
            saveFromBytes(context, bytes).getOrNull()
        }.getOrNull()
    }

    fun resolveExistingFile(context: Context, currentPath: String = ""): File? {
        if (currentPath.isNotBlank()) {
            val custom = File(currentPath)
            if (custom.exists() && custom.length() > 0L) return custom
        }
        val defaultFile = avatarFile(context)
        return if (defaultFile.exists() && defaultFile.length() > 0L) defaultFile else null
    }

    fun centerCropSquareAndScale(source: Bitmap, targetSizePx: Int = TARGET_SIZE_PX): Bitmap {
        val w = source.width.coerceAtLeast(1)
        val h = source.height.coerceAtLeast(1)
        val side = minOf(w, h)
        val x = (w - side) / 2
        val y = (h - side) / 2
        val square = Bitmap.createBitmap(source, x, y, side, side)
        if (side == targetSizePx) return square
        val scaled = Bitmap.createScaledBitmap(square, targetSizePx, targetSizePx, true)
        if (scaled !== square) {
            square.recycle()
        }
        return scaled
    }

    fun encodeBitmapToJpegBytes(bitmap: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        return out.toByteArray()
    }
}
