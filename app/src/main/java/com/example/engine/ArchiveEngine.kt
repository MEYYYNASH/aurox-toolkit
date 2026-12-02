package com.example.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

data class ZipEntryInfo(
    val name: String,
    val isDirectory: Boolean,
    val uncompressedSize: Long,
    val compressedSize: Long
)

data class ZipExtractResult(
    val extractedFiles: List<File>,
    val skippedUnsafeEntries: Int
)

object ArchiveEngine {

    suspend fun createZipFromUris(
        context: Context,
        uris: List<Uri>,
        archiveName: String,
        outputDir: File
    ): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            require(uris.isNotEmpty()) { "Select at least one file to compress." }
            if (!outputDir.exists()) outputDir.mkdirs()
            val cleanArchive = archiveName.trim().ifEmpty { "aurox_archive_${System.currentTimeMillis()}" }
            val finalName = if (cleanArchive.endsWith(".zip", true)) cleanArchive else "$cleanArchive.zip"
            val zipFile = File(outputDir, finalName)
            val usedNames = mutableSetOf<String>()

            ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                uris.forEachIndexed { idx, uri ->
                    val rawName = resolveDisplayName(context, uri) ?: "file_${idx + 1}"
                    val safeName = rawName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
                    var uniqueName = safeName
                    var suffix = 1
                    while (!usedNames.add(uniqueName)) {
                        val base = safeName.substringBeforeLast('.', safeName)
                        val ext = safeName.substringAfterLast('.', "")
                        uniqueName = if (ext.isNotEmpty()) "${base}_$suffix.$ext" else "${base}_$suffix"
                        suffix++
                    }
                    zos.putNextEntry(ZipEntry(uniqueName))
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.copyTo(zos)
                    } ?: error("Could not read $rawName")
                    zos.closeEntry()
                }
            }
            zipFile
        }
    }

    suspend fun inspectZip(context: Context, uri: Uri): Result<List<ZipEntryInfo>> = withContext(Dispatchers.IO) {
        runCatching {
            val entries = mutableListOf<ZipEntryInfo>()
            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        var size = entry.size
                        if (size < 0 && !entry.isDirectory) {
                            val buf = ByteArray(4096)
                            var counted = 0L
                            while (true) {
                                val r = zis.read(buf)
                                if (r <= 0) break
                                counted += r
                            }
                            size = counted
                        }
                        entries.add(
                            ZipEntryInfo(
                                name = entry.name,
                                isDirectory = entry.isDirectory,
                                uncompressedSize = size.coerceAtLeast(0L),
                                compressedSize = entry.compressedSize.coerceAtLeast(0L)
                            )
                        )
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: error("Unable to open ZIP archive.")
            entries
        }
    }

    suspend fun extractZipSafely(
        context: Context,
        uri: Uri,
        destDir: File
    ): Result<ZipExtractResult> = withContext(Dispatchers.IO) {
        runCatching {
            if (!destDir.exists()) destDir.mkdirs()
            val canonicalDest = destDir.canonicalPath
            val extracted = mutableListOf<File>()
            var skipped = 0
            val maxTotalBytes = 250L * 1024L * 1024L // 250 MB zip-bomb safety ceiling
            var writtenTotal = 0L

            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zis ->
                    val buffer = ByteArray(8192)
                    var entry = zis.nextEntry
                    while (entry != null) {
                        if (!entry.isDirectory) {
                            val safeRelPath = entry.name.replace('\\', '/')
                            val outFile = File(destDir, safeRelPath)
                            val canonicalOut = outFile.canonicalPath
                            // Zip-Slip path traversal guard
                            if (!canonicalOut.startsWith(canonicalDest + File.separator)) {
                                skipped++
                            } else {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { fos ->
                                    while (true) {
                                        val read = zis.read(buffer)
                                        if (read <= 0) break
                                        writtenTotal += read
                                        if (writtenTotal > maxTotalBytes) {
                                            error("Archive exceeds safety extraction limit (250 MB).")
                                        }
                                        fos.write(buffer, 0, read)
                                    }
                                }
                                extracted.add(outFile)
                            }
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            } ?: error("Unable to open ZIP archive.")

            ZipExtractResult(extractedFiles = extracted, skippedUnsafeEntries = skipped)
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }
}
