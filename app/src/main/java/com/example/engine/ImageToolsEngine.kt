package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

enum class ImageOutputFormat(
    val label: String,
    val extension: String,
    val mimeType: String,
    val supportsQuality: Boolean
) {
    PNG("PNG", "png", "image/png", false),
    JPG("JPG", "jpg", "image/jpeg", true),
    WEBP("WebP", "webp", "image/webp", true);

    companion object {
        fun fromLabel(label: String): ImageOutputFormat =
            entries.firstOrNull { it.label.equals(label, ignoreCase = true) } ?: WEBP
    }
}

data class ImageMetadata(
    val uri: Uri,
    val fileName: String,
    val format: String,
    val mimeType: String,
    val width: Int,
    val height: Int,
    val sizeBytes: Long
)

data class ImageProcessOptions(
    val format: ImageOutputFormat = ImageOutputFormat.WEBP,
    val quality: Int = 85,
    val targetWidth: Int? = null,
    val targetHeight: Int? = null
)

data class ProcessedImageResult(
    val outputFile: File,
    val fileName: String,
    val format: ImageOutputFormat,
    val width: Int,
    val height: Int,
    val originalBytes: Long,
    val outputBytes: Long
) {
    val savingsPercent: Float
        get() = if (originalBytes <= 0L) 0f else ((originalBytes - outputBytes).toFloat() / originalBytes.toFloat()) * 100f
}

object ImageToolsEngine {

    private const val MAX_DECODE_DIMENSION = 4096

    suspend fun inspectImage(context: Context, uri: Uri): Result<ImageMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            var name = "image_${System.currentTimeMillis()}"
            var size = 0L
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !c.isNull(nameIdx)) name = c.getString(nameIdx)
                    if (sizeIdx >= 0 && !c.isNull(sizeIdx)) size = c.getLong(sizeIdx)
                }
            }
            val mime = resolver.getType(uri) ?: "image/*"
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: error("Cannot open selected image.")

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                error("Unsupported or corrupted image format.")
            }

            val detectedFormat = when {
                mime.contains("png", ignoreCase = true) || name.endsWith(".png", true) -> "PNG"
                mime.contains("webp", ignoreCase = true) || name.endsWith(".webp", true) -> "WebP"
                mime.contains("jpeg", ignoreCase = true) || mime.contains("jpg", ignoreCase = true) ||
                    name.endsWith(".jpg", true) || name.endsWith(".jpeg", true) -> "JPG"
                else -> bounds.outMimeType?.substringAfter('/')?.uppercase(Locale.US) ?: "IMAGE"
            }

            if (size <= 0L) {
                resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0) size = afd.length
                }
            }

            ImageMetadata(
                uri = uri,
                fileName = name,
                format = detectedFormat,
                mimeType = bounds.outMimeType ?: mime,
                width = bounds.outWidth,
                height = bounds.outHeight,
                sizeBytes = size
            )
        }
    }

    suspend fun processImage(
        context: Context,
        metadata: ImageMetadata,
        options: ImageProcessOptions,
        outputDir: File
    ): Result<ProcessedImageResult> = withContext(Dispatchers.IO) {
        runCatching {
            val decoded = decodeSafeBitmap(context, metadata.uri)
                ?: error("Failed to decode image. Format may be unsupported.")

            val targetW = (options.targetWidth ?: decoded.width).coerceIn(16, MAX_DECODE_DIMENSION)
            val targetH = (options.targetHeight ?: decoded.height).coerceIn(16, MAX_DECODE_DIMENSION)

            val resized = if (targetW != decoded.width || targetH != decoded.height) {
                Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                    if (it !== decoded) decoded.recycle()
                }
            } else {
                decoded
            }

            // If exporting to JPEG, flatten transparency onto a clean white background
            val finalBitmap = if (options.format == ImageOutputFormat.JPG && resized.hasAlpha()) {
                val flattened = Bitmap.createBitmap(resized.width, resized.height, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(flattened)
                canvas.drawColor(Color.WHITE)
                canvas.drawBitmap(resized, 0f, 0f, null)
                resized.recycle()
                flattened
            } else {
                resized
            }

            if (!outputDir.exists()) outputDir.mkdirs()
            val baseName = metadata.fileName.substringBeforeLast('.', metadata.fileName)
            val outName = "${baseName}_${System.currentTimeMillis()}.${options.format.extension}"
            val outFile = File(outputDir, outName)

            val compressFormat = when (options.format) {
                ImageOutputFormat.PNG -> Bitmap.CompressFormat.PNG
                ImageOutputFormat.JPG -> Bitmap.CompressFormat.JPEG
                ImageOutputFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
            }

            FileOutputStream(outFile).use { fos ->
                val ok = finalBitmap.compress(compressFormat, options.quality.coerceIn(10, 100), fos)
                if (!ok) error("Image encoding failed.")
            }

            val finalW = finalBitmap.width
            val finalH = finalBitmap.height
            finalBitmap.recycle()

            ProcessedImageResult(
                outputFile = outFile,
                fileName = outName,
                format = options.format,
                width = finalW,
                height = finalH,
                originalBytes = metadata.sizeBytes,
                outputBytes = outFile.length()
            )
        }
    }

    suspend fun bundleResultsToZip(
        results: List<ProcessedImageResult>,
        outputDir: File
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(results.isNotEmpty()) { "No converted images to archive." }
            if (!outputDir.exists()) outputDir.mkdirs()
            val zipFile = File(outputDir, "aurox_batch_images_${System.currentTimeMillis()}.zip")
            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                val usedNames = mutableSetOf<String>()
                results.forEach { res ->
                    if (res.outputFile.exists()) {
                        var entryName = res.fileName
                        var idx = 1
                        while (!usedNames.add(entryName)) {
                            val base = res.fileName.substringBeforeLast('.')
                            val ext = res.fileName.substringAfterLast('.', "")
                            entryName = "${base}_$idx.$ext"
                            idx++
                        }
                        zos.putNextEntry(ZipEntry(entryName))
                        res.outputFile.inputStream().use { it.copyTo(zos) }
                        zos.closeEntry()
                    }
                }
            }
            zipFile
        }
    }

    private fun decodeSafeBitmap(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        var sampleSize = 1
        while (bounds.outWidth / sampleSize > MAX_DECODE_DIMENSION ||
            bounds.outHeight / sampleSize > MAX_DECODE_DIMENSION
        ) {
            sampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        return resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
    }
}
