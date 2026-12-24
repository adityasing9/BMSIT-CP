package com.continueo.autologin.security

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Stores fetched student profile photos strictly on-device inside internal filesDir,
 * keyed by a hashed account ID. Never uploads photos or exposes them to external storage.
 */
class StudentPhotoStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val avatarDir = File(appContext.filesDir, AVATAR_DIR_NAME)

    fun saveFromDataUrl(accountId: String, dataUrl: String): Boolean {
        if (accountId.isBlank() || dataUrl.isBlank()) return false
        val base64Part = stripDataUrlBase64(dataUrl) ?: return false
        if (base64Part.length > MAX_BASE64_LENGTH) return false
        return try {
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            saveFromBytes(accountId, bytes)
        } catch (_: Exception) {
            false
        }
    }

    fun saveFromBytes(accountId: String, bytes: ByteArray): Boolean {
        if (accountId.isBlank() || bytes.isEmpty() || bytes.size > MAX_IMAGE_BYTES) return false
        return try {
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return false
            if (decoded.width < MIN_DIMENSION || decoded.height < MIN_DIMENSION) {
                decoded.recycle()
                return false
            }

            val cropped = centerCropPortraitSquare(decoded, AVATAR_OUTPUT_PX)
            if (cropped !== decoded) {
                decoded.recycle()
            }

            val encoded = ByteArrayOutputStream().use { baos ->
                if (!cropped.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos)) {
                    cropped.recycle()
                    return false
                }
                baos.toByteArray()
            }
            if (encoded.isEmpty()) {
                cropped.recycle()
                return false
            }

            if (!avatarDir.exists()) {
                avatarDir.mkdirs()
            }
            val file = photoFileFor(accountId)
            val tmpFile = File(avatarDir, "${file.name}.tmp")
            FileOutputStream(tmpFile).use { fos ->
                fos.write(encoded)
                fos.flush()
            }
            if (!tmpFile.renameTo(file)) {
                tmpFile.copyTo(file, overwrite = true)
                tmpFile.delete()
            }

            val now = System.currentTimeMillis()
            val safeKey = hashAccountKey(accountId)
            prefs.edit().putLong("$KEY_TS_PREFIX$safeKey", now).apply()
            bitmapCache[safeKey] = cropped
            true
        } catch (_: Exception) {
            false
        }
    }

    fun getPhotoBitmap(accountId: String): Bitmap? {
        if (accountId.isBlank()) return null
        val safeKey = hashAccountKey(accountId)
        val cached = bitmapCache[safeKey]
        if (cached != null && !cached.isRecycled) return cached

        val file = photoFileFor(accountId)
        if (!file.exists() || file.length() == 0L) return null
        return try {
            val decoded = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            bitmapCache[safeKey] = decoded
            decoded
        } catch (_: Exception) {
            null
        }
    }

    fun hasPhoto(accountId: String): Boolean {
        if (accountId.isBlank()) return false
        val file = photoFileFor(accountId)
        return file.exists() && file.length() > 0L
    }

    fun getPhotoVersion(accountId: String): Long {
        if (accountId.isBlank()) return 0L
        return prefs.getLong("$KEY_TS_PREFIX${hashAccountKey(accountId)}", 0L)
    }

    fun deletePhoto(accountId: String) {
        if (accountId.isBlank()) return
        val safeKey = hashAccountKey(accountId)
        bitmapCache.remove(safeKey)
        prefs.edit().remove("$KEY_TS_PREFIX$safeKey").apply()
        val file = photoFileFor(accountId)
        if (file.exists()) {
            file.delete()
        }
    }

    fun clearAll() {
        bitmapCache.clear()
        prefs.edit().clear().apply()
        if (avatarDir.exists()) {
            avatarDir.listFiles()?.forEach { it.delete() }
        }
    }

    private fun photoFileFor(accountId: String): File {
        return File(avatarDir, "${hashAccountKey(accountId)}.jpg")
    }

    private fun centerCropPortraitSquare(source: Bitmap, outputSize: Int): Bitmap {
        val w = source.width
        val h = source.height
        val side = min(w, h)
        val x = (w - side) / 2
        // Slight top bias on portrait passport photos so head/face stay centered inside circle crop
        val y = if (h > w) {
            ((h - side) * 0.22f).roundToInt().coerceIn(0, h - side)
        } else {
            (h - side) / 2
        }
        val square = Bitmap.createBitmap(source, x, y, side, side)
        if (side <= outputSize) return square
        val scaled = Bitmap.createScaledBitmap(square, outputSize, outputSize, true)
        if (scaled !== square) {
            square.recycle()
        }
        return scaled
    }

    companion object {
        private const val PREFS_NAME = "bmsit_cp_student_photos"
        private const val KEY_TS_PREFIX = "photo_ts_"
        private const val AVATAR_DIR_NAME = "student_avatars"
        private const val MIN_DIMENSION = 32
        private const val AVATAR_OUTPUT_PX = 256
        private const val JPEG_QUALITY = 88
        const val MAX_IMAGE_BYTES = 2 * 1024 * 1024
        private const val MAX_BASE64_LENGTH = 3 * 1024 * 1024

        private val bitmapCache = ConcurrentHashMap<String, Bitmap>()

        fun stripDataUrlBase64(dataUrl: String): String? {
            val trimmed = dataUrl.trim()
            if (!trimmed.startsWith("data:image/", ignoreCase = true)) return null
            if (trimmed.startsWith("data:image/svg", ignoreCase = true)) return null
            val markerIdx = trimmed.indexOf(";base64,", ignoreCase = true)
            if (markerIdx < 0) return null
            return trimmed.substring(markerIdx + ";base64,".length).trim().takeIf { it.isNotEmpty() }
        }

        fun hashAccountKey(accountId: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(accountId.trim().toByteArray(Charsets.UTF_8))
            val sb = StringBuilder(24)
            for (i in 0 until 12) {
                val b = digest[i].toInt() and 0xFF
                sb.append(HEX_CHARS[b ushr 4])
                sb.append(HEX_CHARS[b and 0x0F])
            }
            return sb.toString()
        }

        private val HEX_CHARS = charArrayOf(
            '0', '1', '2', '3', '4', '5', '6', '7', '8', '9',
            'a', 'b', 'c', 'd', 'e', 'f'
        )
    }
}
