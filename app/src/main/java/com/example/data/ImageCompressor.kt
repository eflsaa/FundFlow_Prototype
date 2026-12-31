package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

data class EncodedDocument(
    val fileName: String,
    val base64Jpeg: String
)

suspend fun encodeDocumentThumbnail(context: Context, uri: Uri): EncodedDocument? =
    withContext(Dispatchers.IO) {
        try {
            val fileName = resolveFileName(context, uri) ?: "document.jpg"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: return@withContext null

            val maxDim = 640
            val scale = minOf(1f, maxDim.toFloat() / maxOf(original.width, original.height))
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                original
            }

            val out = ByteArrayOutputStream()
            var quality = 72
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            while (out.size() > 180_000 && quality > 35) {
                out.reset()
                quality -= 10
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            if (scaled !== original) scaled.recycle()
            original.recycle()

            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (encoded.length > 420_000) null else EncodedDocument(fileName, encoded)
        } catch (_: Exception) {
            null
        }
    }

suspend fun encodeProfileAvatar(context: Context, uri: Uri): String? =
    withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext null
            val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: return@withContext null

            val maxDim = 320
            val scale = minOf(1f, maxDim.toFloat() / maxOf(original.width, original.height))
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * scale).toInt().coerceAtLeast(1),
                    (original.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                original
            }

            val out = ByteArrayOutputStream()
            var quality = 78
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            while (out.size() > 140_000 && quality > 35) {
                out.reset()
                quality -= 10
                scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            }
            if (scaled !== original) scaled.recycle()
            original.recycle()

            val encoded = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            if (encoded.length > 420_000) null else encoded
        } catch (_: Exception) {
            null
        }
    }

data class PngEncodeResult(
    val document: EncodedDocument?,
    val error: String? = null
)

suspend fun encodePngDocument(context: Context, uri: Uri): PngEncodeResult =
    withContext(Dispatchers.IO) {
        try {
            val mimeType = context.contentResolver.getType(uri)?.lowercase() ?: ""
            val fileName = resolveFileName(context, uri) ?: "enrolment_proof.png"
            val isPng = mimeType == "image/png" || fileName.lowercase().endsWith(".png")
            if (!isPng) {
                return@withContext PngEncodeResult(
                    document = null,
                    error = "Please upload your enrolment proof as a PNG (.png) file."
                )
            }

            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext PngEncodeResult(null, "Could not read the selected PNG file.")

            // Check PNG magic header (89 50 4E 47)
            if (bytes.size < 8 ||
                bytes[0] != 0x89.toByte() ||
                bytes[1] != 0x50.toByte() ||
                bytes[2] != 0x4E.toByte() ||
                bytes[3] != 0x47.toByte()
            ) {
                return@withContext PngEncodeResult(
                    document = null,
                    error = "Selected file is not a valid PNG image."
                )
            }

            val original = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?: return@withContext PngEncodeResult(null, "Could not decode PNG image.")

            val maxDims = intArrayOf(720, 560, 440, 340, 260)
            var finalEncoded: String? = null
            for (maxDim in maxDims) {
                val scale = minOf(1f, maxDim.toFloat() / maxOf(original.width, original.height))
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        original,
                        (original.width * scale).toInt().coerceAtLeast(1),
                        (original.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else {
                    original
                }
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
                if (scaled !== original) scaled.recycle()
                val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
                if (b64.length <= 420_000) {
                    finalEncoded = b64
                    break
                }
            }
            original.recycle()

            if (finalEncoded == null) {
                PngEncodeResult(null, "PNG file is too large even after resizing. Please choose a smaller PNG screenshot.")
            } else {
                val safeName = if (fileName.lowercase().endsWith(".png")) fileName else "$fileName.png"
                PngEncodeResult(EncodedDocument(safeName, finalEncoded), null)
            }
        } catch (_: Exception) {
            PngEncodeResult(null, "Unable to process PNG file.")
        }
    }

fun decodeBase64Bitmap(base64: String): Bitmap? {
    if (base64.isBlank()) return null
    return try {
        val clean = base64.substringAfter("base64,", base64)
        val bytes = Base64.decode(clean, Base64.NO_WRAP)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

private fun resolveFileName(context: Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    } catch (_: Exception) {
        null
    }
}
