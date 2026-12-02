package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.Inflater
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class PdfDocumentInfo(
    val uri: Uri,
    val fileName: String,
    val sizeBytes: Long,
    val pageCount: Int,
    val title: String? = null,
    val author: String? = null,
    val creator: String? = null,
    val producer: String? = null
)

enum class PageNumberPosition(val label: String) {
    BOTTOM_CENTER("Bottom Center"),
    BOTTOM_RIGHT("Bottom Right"),
    TOP_CENTER("Top Center"),
    TOP_RIGHT("Top Right")
}

enum class PdfCompressionPreset(val label: String, val scale: Float, val jpegQuality: Int, val note: String) {
    BALANCED("Balanced", 1.25f, 72, "Good clarity with moderate size reduction"),
    STRONG("Strong", 0.95f, 52, "Smaller file size; softens fine text"),
    HIGH_QUALITY("High Quality", 1.6f, 86, "Preserves crisp visuals with light optimization")
}

data class PdfOperationOutput(
    val outputFile: File,
    val fileName: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val originalSizeBytes: Long? = null
)

object PdfToolsEngine {

    suspend fun inspectPdf(context: Context, uri: Uri): Result<PdfDocumentInfo> = withContext(Dispatchers.IO) {
        runCatching {
            val tempFile = copyUriToTemp(context, uri, "inspect")
            try {
                val pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
                val pageCount = pfd.use { fd ->
                    PdfRenderer(fd).use { renderer -> renderer.pageCount }
                }
                val meta = parseBasicPdfMetadata(tempFile)
                val displayName = resolveName(context, uri) ?: "document.pdf"
                PdfDocumentInfo(
                    uri = uri,
                    fileName = displayName,
                    sizeBytes = tempFile.length(),
                    pageCount = pageCount,
                    title = meta["Title"],
                    author = meta["Author"],
                    creator = meta["Creator"],
                    producer = meta["Producer"]
                )
            } finally {
                tempFile.delete()
            }
        }
    }

    suspend fun renderPdfPage(
        context: Context,
        uri: Uri,
        pageIndex: Int,
        scale: Float = 1.5f
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        runCatching {
            val tempFile = copyUriToTemp(context, uri, "render")
            try {
                ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        require(pageIndex in 0 until renderer.pageCount) { "Page index out of bounds." }
                        renderer.openPage(pageIndex).use { page ->
                            val w = (page.width * scale).toInt().coerceIn(200, 2400)
                            val h = (page.height * scale).toInt().coerceIn(200, 3200)
                            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                            bitmap.eraseColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bitmap
                        }
                    }
                }
            } finally {
                tempFile.delete()
            }
        }
    }

    suspend fun mergePdfs(
        context: Context,
        uris: List<Uri>,
        outputDir: File,
        onProgress: (Float) -> Unit = {}
    ): Result<PdfOperationOutput> = withContext(Dispatchers.IO) {
        runCatching {
            require(uris.size >= 2) { "Select at least 2 PDF files to merge." }
            val pdfDoc = PdfDocument()
            var totalPages = 0
            val tempFiles = uris.mapIndexed { idx, uri -> copyUriToTemp(context, uri, "merge_$idx") }
            try {
                tempFiles.forEachIndexed { fileIdx, file ->
                    ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                        PdfRenderer(pfd).use { renderer ->
                            for (p in 0 until renderer.pageCount) {
                                renderer.openPage(p).use { srcPage ->
                                    appendRenderedPage(pdfDoc, srcPage, ++totalPages, rotationDegrees = 0, scale = 1.5f)
                                }
                            }
                        }
                    }
                    onProgress((fileIdx + 1).toFloat() / tempFiles.size.toFloat())
                }
                writePdfDocument(pdfDoc, outputDir, "aurox_merged_${System.currentTimeMillis()}.pdf", totalPages)
            } finally {
                pdfDoc.close()
                tempFiles.forEach { it.delete() }
            }
        }
    }

    suspend fun rebuildPdfWithPlan(
        context: Context,
        uri: Uri,
        pageIndicesZeroBased: List<Int>,
        rotationsByPage: Map<Int, Int> = emptyMap(),
        addPageNumbers: Boolean = false,
        numberPosition: PageNumberPosition = PageNumberPosition.BOTTOM_CENTER,
        numberPrefix: String = "Page ",
        outputNamePrefix: String = "aurox_edited",
        scale: Float = 1.5f,
        jpegRecompressQuality: Int? = null,
        outputDir: File,
        onProgress: (Float) -> Unit = {}
    ): Result<PdfOperationOutput> = withContext(Dispatchers.IO) {
        runCatching {
            require(pageIndicesZeroBased.isNotEmpty()) { "At least one page must remain in the PDF." }
            val tempFile = copyUriToTemp(context, uri, "edit")
            val origBytes = tempFile.length()
            val pdfDoc = PdfDocument()
            try {
                ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val totalOut = pageIndicesZeroBased.size
                        pageIndicesZeroBased.forEachIndexed { outIdx, srcIdx ->
                            if (srcIdx in 0 until renderer.pageCount) {
                                renderer.openPage(srcIdx).use { srcPage ->
                                    val rot = rotationsByPage[srcIdx] ?: 0
                                    val label = if (addPageNumbers) "$numberPrefix${outIdx + 1} / $totalOut" else null
                                    appendRenderedPage(
                                        pdfDoc = pdfDoc,
                                        srcPage = srcPage,
                                        pageNumber = outIdx + 1,
                                        rotationDegrees = rot,
                                        scale = scale,
                                        pageNumberLabel = label,
                                        numberPosition = numberPosition,
                                        jpegRecompressQuality = jpegRecompressQuality
                                    )
                                }
                            }
                            onProgress((outIdx + 1).toFloat() / totalOut.toFloat())
                        }
                    }
                }
                writePdfDocument(
                    pdfDoc,
                    outputDir,
                    "${outputNamePrefix}_${System.currentTimeMillis()}.pdf",
                    pageIndicesZeroBased.size,
                    origBytes
                )
            } finally {
                pdfDoc.close()
                tempFile.delete()
            }
        }
    }

    suspend fun splitPdfToZip(
        context: Context,
        uri: Uri,
        pagesPerSplit: Int,
        outputDir: File,
        onProgress: (Float) -> Unit = {}
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val chunk = pagesPerSplit.coerceAtLeast(1)
            val tempFile = copyUriToTemp(context, uri, "split")
            if (!outputDir.exists()) outputDir.mkdirs()
            val zipFile = File(outputDir, "aurox_split_pdfs_${System.currentTimeMillis()}.zip")
            try {
                ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        val total = renderer.pageCount
                        require(total > 0) { "PDF has no pages." }
                        val chunks = (0 until total).chunked(chunk)
                        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                            chunks.forEachIndexed { chunkIdx, indices ->
                                val partDoc = PdfDocument()
                                try {
                                    indices.forEachIndexed { localIdx, pageIdx ->
                                        renderer.openPage(pageIdx).use { page ->
                                            appendRenderedPage(partDoc, page, localIdx + 1, 0, 1.4f)
                                        }
                                    }
                                    val baos = ByteArrayOutputStream()
                                    partDoc.writeTo(baos)
                                    val start = indices.first() + 1
                                    val end = indices.last() + 1
                                    val entryName = if (start == end) "page_$start.pdf" else "pages_${start}_to_${end}.pdf"
                                    zos.putNextEntry(ZipEntry(entryName))
                                    zos.write(baos.toByteArray())
                                    zos.closeEntry()
                                } finally {
                                    partDoc.close()
                                }
                                onProgress((chunkIdx + 1).toFloat() / chunks.size.toFloat())
                            }
                        }
                    }
                }
                zipFile
            } finally {
                tempFile.delete()
            }
        }
    }

    suspend fun imagesToPdf(
        context: Context,
        imageUris: List<Uri>,
        outputDir: File,
        onProgress: (Float) -> Unit = {}
    ): Result<PdfOperationOutput> = withContext(Dispatchers.IO) {
        runCatching {
            require(imageUris.isNotEmpty()) { "Select at least one image." }
            val pdfDoc = PdfDocument()
            // Standard A4 in PDF points (72 dpi): 595 x 842
            val a4Width = 595
            val a4Height = 842
            val margin = 28
            try {
                imageUris.forEachIndexed { index, uri ->
                    val bitmap = decodeImageBounded(context, uri, 1800)
                        ?: error("Failed to decode image #${index + 1}.")
                    try {
                        val landscape = bitmap.width > bitmap.height
                        val pageW = if (landscape) a4Height else a4Width
                        val pageH = if (landscape) a4Width else a4Height
                        val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, index + 1).create()
                        val page = pdfDoc.startPage(pageInfo)
                        val canvas = page.canvas
                        canvas.drawColor(Color.WHITE)

                        val availW = (pageW - margin * 2).toFloat()
                        val availH = (pageH - margin * 2).toFloat()
                        val ratio = minOf(availW / bitmap.width.toFloat(), availH / bitmap.height.toFloat())
                        val drawW = (bitmap.width * ratio).toInt()
                        val drawH = (bitmap.height * ratio).toInt()
                        val left = (pageW - drawW) / 2
                        val top = (pageH - drawH) / 2
                        canvas.drawBitmap(bitmap, null, Rect(left, top, left + drawW, top + drawH), Paint(Paint.FILTER_BITMAP_FLAG))
                        pdfDoc.finishPage(page)
                    } finally {
                        bitmap.recycle()
                    }
                    onProgress((index + 1).toFloat() / imageUris.size.toFloat())
                }
                writePdfDocument(pdfDoc, outputDir, "aurox_images_${System.currentTimeMillis()}.pdf", imageUris.size)
            } finally {
                pdfDoc.close()
            }
        }
    }

    /**
     * Extracts selectable text operators from uncompressed and FlateDecode PDF streams.
     * Note: Scanned image-only PDFs do not contain selectable text streams and require OCR.
     */
    suspend fun extractSelectableText(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val tempFile = copyUriToTemp(context, uri, "text")
            try {
                val bytes = tempFile.readBytes()
                val rawLatin = String(bytes, Charsets.ISO_8859_1)
                val extracted = StringBuilder()

                // Inspect every stream...endstream block
                var pos = 0
                while (pos < rawLatin.length) {
                    val streamStart = rawLatin.indexOf("stream", pos)
                    if (streamStart < 0) break
                    val dictWindow = rawLatin.substring((streamStart - 300).coerceAtLeast(0), streamStart)
                    var dataStart = streamStart + 6
                    if (dataStart < rawLatin.length && rawLatin[dataStart] == '\r') dataStart++
                    if (dataStart < rawLatin.length && rawLatin[dataStart] == '\n') dataStart++
                    val streamEnd = rawLatin.indexOf("endstream", dataStart)
                    if (streamEnd < 0) break

                    val slice = bytes.copyOfRange(dataStart, streamEnd)
                    val decodedStreamText = if (dictWindow.contains("/FlateDecode")) {
                        inflateStream(slice)?.let { String(it, Charsets.ISO_8859_1) }
                    } else {
                        String(slice, Charsets.ISO_8859_1)
                    }

                    if (decodedStreamText != null && decodedStreamText.contains("BT") && decodedStreamText.contains("ET")) {
                        val textChunk = parsePdfTextOperators(decodedStreamText)
                        if (textChunk.isNotBlank()) {
                            extracted.append(textChunk).append("\n\n")
                        }
                    }
                    pos = streamEnd + 9
                }

                // Fallback: scan direct text blocks if streams were inline
                if (extracted.isBlank()) {
                    val direct = parsePdfTextOperators(rawLatin)
                    if (direct.isNotBlank()) extracted.append(direct)
                }

                extracted.toString().trim()
            } finally {
                tempFile.delete()
            }
        }
    }

    private fun appendRenderedPage(
        pdfDoc: PdfDocument,
        srcPage: PdfRenderer.Page,
        pageNumber: Int,
        rotationDegrees: Int,
        scale: Float,
        pageNumberLabel: String? = null,
        numberPosition: PageNumberPosition = PageNumberPosition.BOTTOM_CENTER,
        jpegRecompressQuality: Int? = null
    ) {
        val normRot = ((rotationDegrees % 360) + 360) % 360
        val renderW = (srcPage.width * scale).toInt().coerceIn(200, 2200)
        val renderH = (srcPage.height * scale).toInt().coerceIn(200, 2800)
        val rendered = Bitmap.createBitmap(renderW, renderH, Bitmap.Config.ARGB_8888)
        rendered.eraseColor(Color.WHITE)
        srcPage.render(rendered, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

        val rotated = if (normRot != 0) {
            val matrix = Matrix().apply { postRotate(normRot.toFloat()) }
            Bitmap.createBitmap(rendered, 0, 0, rendered.width, rendered.height, matrix, true).also {
                if (it !== rendered) rendered.recycle()
            }
        } else {
            rendered
        }

        val finalBitmap = if (jpegRecompressQuality != null) {
            val baos = ByteArrayOutputStream()
            rotated.compress(Bitmap.CompressFormat.JPEG, jpegRecompressQuality.coerceIn(30, 95), baos)
            val compressedBytes = baos.toByteArray()
            rotated.recycle()
            BitmapFactory.decodeByteArray(compressedBytes, 0, compressedBytes.size)
        } else {
            rotated
        }

        val outPageW = if (normRot == 90 || normRot == 270) srcPage.height else srcPage.width
        val outPageH = if (normRot == 90 || normRot == 270) srcPage.width else srcPage.height
        val pageInfo = PdfDocument.PageInfo.Builder(outPageW, outPageH, pageNumber).create()
        val destPage = pdfDoc.startPage(pageInfo)
        val canvas = destPage.canvas
        canvas.drawBitmap(finalBitmap, null, Rect(0, 0, outPageW, outPageH), Paint(Paint.FILTER_BITMAP_FLAG))

        if (!pageNumberLabel.isNullOrBlank()) {
            drawPageNumber(canvas, outPageW, outPageH, pageNumberLabel, numberPosition)
        }

        pdfDoc.finishPage(destPage)
        finalBitmap.recycle()
    }

    private fun drawPageNumber(
        canvas: Canvas,
        pageW: Int,
        pageH: Int,
        label: String,
        position: PageNumberPosition
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.DKGRAY
            textSize = 11f
        }
        val marginX = 24f
        val marginY = 22f
        val textW = paint.measureText(label)
        val x = when (position) {
            PageNumberPosition.BOTTOM_CENTER, PageNumberPosition.TOP_CENTER -> (pageW - textW) / 2f
            PageNumberPosition.BOTTOM_RIGHT, PageNumberPosition.TOP_RIGHT -> pageW - textW - marginX
        }
        val y = when (position) {
            PageNumberPosition.BOTTOM_CENTER, PageNumberPosition.BOTTOM_RIGHT -> pageH - marginY
            PageNumberPosition.TOP_CENTER, PageNumberPosition.TOP_RIGHT -> marginY + 8f
        }
        canvas.drawText(label, x, y, paint)
    }

    private fun writePdfDocument(
        pdfDoc: PdfDocument,
        outputDir: File,
        fileName: String,
        pageCount: Int,
        originalSizeBytes: Long? = null
    ): PdfOperationOutput {
        if (!outputDir.exists()) outputDir.mkdirs()
        val outFile = File(outputDir, fileName)
        FileOutputStream(outFile).use { fos -> pdfDoc.writeTo(fos) }
        return PdfOperationOutput(
            outputFile = outFile,
            fileName = fileName,
            pageCount = pageCount,
            sizeBytes = outFile.length(),
            originalSizeBytes = originalSizeBytes
        )
    }

    private fun parseBasicPdfMetadata(file: File): Map<String, String> {
        val result = mutableMapOf<String, String>()
        val raw = runCatching {
            val bytes = file.readBytes()
            val maxScan = bytes.size.coerceAtMost(200_000)
            // Scan start and tail where Info dictionary usually resides
            val head = String(bytes, 0, maxScan.coerceAtMost(bytes.size), Charsets.ISO_8859_1)
            val tailStart = (bytes.size - maxScan).coerceAtLeast(0)
            val tail = String(bytes, tailStart, bytes.size - tailStart, Charsets.ISO_8859_1)
            head + "\n" + tail
        }.getOrDefault("")

        listOf("Title", "Author", "Creator", "Producer", "Subject").forEach { key ->
            val regex = Regex("/$key\\s*\\(([^)]{1,200})\\)")
            regex.find(raw)?.groupValues?.getOrNull(1)?.let { value ->
                val cleaned = unescapePdfLiteral(value).trim()
                if (cleaned.isNotBlank()) result[key] = cleaned
            }
        }
        return result
    }

    private fun inflateStream(data: ByteArray): ByteArray? {
        return runCatching {
            val inflater = Inflater()
            inflater.setInput(data)
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            var safety = 0
            while (!inflater.finished() && safety < 4000) {
                val count = inflater.inflate(buf)
                if (count == 0) {
                    if (inflater.needsInput() || inflater.needsDictionary()) break
                } else {
                    out.write(buf, 0, count)
                }
                safety++
            }
            inflater.end()
            out.toByteArray()
        }.getOrNull()
    }

    private fun parsePdfTextOperators(content: String): String {
        val sb = StringBuilder()
        val btRegex = Regex("BT(.*?)ET", setOf(RegexOption.DOT_MATCHES_ALL))
        val tjRegex = Regex("\\((?:\\\\.|[^\\\\()])*\\)\\s*(?:Tj|'|\\\")")
        val tjArrayRegex = Regex("\\[(.*?)\\]\\s*TJ", setOf(RegexOption.DOT_MATCHES_ALL))
        val literalRegex = Regex("\\((?:\\\\.|[^\\\\()])*\\)")

        btRegex.findAll(content).forEach { blockMatch ->
            val block = blockMatch.groupValues[1]
            val line = StringBuilder()
            tjRegex.findAll(block).forEach { m ->
                val lit = literalRegex.find(m.value)?.value ?: return@forEach
                line.append(unescapePdfLiteral(lit.drop(1).dropLast(1)))
            }
            tjArrayRegex.findAll(block).forEach { arrMatch ->
                literalRegex.findAll(arrMatch.groupValues[1]).forEach { lit ->
                    line.append(unescapePdfLiteral(lit.value.drop(1).dropLast(1)))
                }
            }
            val cleaned = line.toString().replace(Regex("[\\p{Cntrl}&&[^\n\t]]"), "").trim()
            if (cleaned.isNotEmpty()) sb.append(cleaned).append('\n')
        }
        return sb.toString().trim()
    }

    private fun unescapePdfLiteral(s: String): String {
        return s.replace("\\n", "\n")
            .replace("\\r", "\r")
            .replace("\\t", "\t")
            .replace("\\(", "(")
            .replace("\\)", ")")
            .replace("\\\\", "\\")
    }

    private fun copyUriToTemp(context: Context, uri: Uri, tag: String): File {
        val f = File(context.cacheDir, "pdf_tmp_${tag}_${System.nanoTime()}.pdf")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(f).use { output -> input.copyTo(output) }
        } ?: error("Unable to read selected PDF.")
        return f
    }

    private fun decodeImageBounded(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    private fun resolveName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }
}
