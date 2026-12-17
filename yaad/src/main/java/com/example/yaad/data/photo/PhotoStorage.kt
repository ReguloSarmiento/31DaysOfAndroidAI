package com.example.yaad.data.photo

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Handles downscaled photo decoding via [ImageDecoder], persistent local JPEG storage in `filesDir`,
 * temporary `FileProvider` URIs in `cacheDir` for camera capture, and safe file cleanup.
 */
@RequiresApi(Build.VERSION_CODES.P)
object PhotoStorage {

    const val DEFAULT_MAX_SIDE = 1536
    private const val JPEG_QUALITY = 85
    private const val CAMERA_CACHE_DIR = "images"

    /**
     * Decodes [uri] using [ImageDecoder] on [Dispatchers.IO], shrinking the image proportionally
     * so its longest side never exceeds [maxSide] pixels.
     */

    suspend fun loadPhoto(
        context: Context,
        uri: Uri,
        maxSide: Int = DEFAULT_MAX_SIDE,
    ): Bitmap = withContext(Dispatchers.IO) {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        decodeScaledBitmap(source, maxSide)
    }

    /**
     * Decodes a saved local photo file from [photoPath] on [Dispatchers.IO], returning null if missing.
     */
    suspend fun decodeSavedPhoto(
        photoPath: String,
        maxSide: Int = DEFAULT_MAX_SIDE,
    ): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(photoPath)
        if (!file.exists()) return@withContext null
        runCatching {
            val source = ImageDecoder.createSource(file)
            decodeScaledBitmap(source, maxSide)
        }.getOrNull()
    }

    /**
     * Saves a compressed JPEG copy of [photo] inside [Context.getFilesDir] so it remains
     * accessible even after the system photo picker's URI grant expires.
     */
    suspend fun savePhoto(context: Context, photo: Bitmap): String = withContext(Dispatchers.IO) {
        val fileName = "photo-${System.currentTimeMillis()}-${UUID.randomUUID().toString().take(8)}.jpg"
        val file = File(context.filesDir, fileName)
        file.outputStream().use { out ->
            photo.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        }
        file.absolutePath
    }

    /**
     * Deletes a previously saved photo file on [Dispatchers.IO] when a draft is discarded or a note is removed.
     */
    suspend fun deletePhoto(photoPath: String?) {
        if (photoPath.isNullOrBlank()) return
        withContext(Dispatchers.IO) {
            runCatching {
                val file = File(photoPath)
                if (file.exists()) file.delete()
            }
        }
    }

    /**
     * Creates a temporary JPEG file in `cacheDir/images` and exposes it via [FileProvider]
     * for [androidx.activity.result.contract.ActivityResultContracts.TakePicture].
     */
    fun createCameraTempUri(context: Context): Uri {
        val dir = File(context.cacheDir, CAMERA_CACHE_DIR).apply { mkdirs() }
        val file = File.createTempFile("capture_", ".jpg", dir)
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    private fun decodeScaledBitmap(source: ImageDecoder.Source, maxSide: Int): Bitmap {
        return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val w = info.size.width
            val h = info.size.height
            val longestSide = maxOf(w, h)
            if (longestSide > 0 && maxSide > 0) {
                val scale = maxSide.toFloat() / longestSide
                if (scale < 1f) {
                    decoder.setTargetSize(
                        (w * scale).toInt().coerceAtLeast(1),
                        (h * scale).toInt().coerceAtLeast(1),
                    )
                }
            }
        }
    }
}
