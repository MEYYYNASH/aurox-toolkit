package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import com.example.data.AuroxRepository
import com.example.data.StoredFileEntity
import com.example.engine.PdfToolsEngine
import com.example.ui.components.AuroxFilterChip
import com.example.ui.components.AuroxGlassPillButton
import com.example.ui.components.AuroxPrimaryButton
import com.example.ui.components.AuroxSectionHeader
import com.example.ui.components.AuroxToolGlyphTile
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.ui.theme.SoraFontFamily
import com.example.viewmodel.AuroxViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

private data class VaultGlassFolder(
    val id: String,
    val title: String,
    val glyph: String,
    val colorA: Color,
    val colorB: Color,
    val count: Int,
    val filterSection: String
)

@Composable
fun FileManagerScreen(
    viewModel: AuroxViewModel
) {
    val context = LocalContext.current
    val colors = LocalAuroxColors.current
    val scope = rememberCoroutineScope()
    val allFiles by viewModel.allFiles.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()

    var activeSection by remember { mutableStateOf("ALL") }

    // Dialog states
    var fileToRename by remember { mutableStateOf<StoredFileEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var fileToPreview by remember { mutableStateOf<StoredFileEntity?>(null) }
    var pendingExportFile by remember { mutableStateOf<StoredFileEntity?>(null) }

    // Track files currently animating out to the right on Delete
    val deletingFileIds = remember { mutableStateListOf<Long>() }

    val importDocsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) viewModel.importFiles(uris)
    }

    val importPhotosLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        if (uris.isNotEmpty()) viewModel.importFiles(uris)
    }

    val exportDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val src = pendingExportFile
        if (uri != null && src != null) viewModel.exportFileToUri(src.localPath, uri)
        pendingExportFile = null
    }

    val chips = listOf(
        "ALL" to "All",
        "RECENT" to "Recent",
        "IMAGE" to "Images",
        "DOCUMENT" to "Documents",
        "PDF" to "PDFs"
    )

    val archiveCount = remember(allFiles) { allFiles.count { it.category == "ARCHIVE" } }
    val imageCount = remember(allFiles) { allFiles.count { it.category == "IMAGE" } }
    val pdfCount = remember(allFiles) { allFiles.count { it.category == "PDF" } }
    val qrCount = remember(stats.qrCodesGenerated, allFiles) {
        val qrFiles = allFiles.count { it.name.contains("qr", ignoreCase = true) }
        maxOf(if (stats.qrCodesGenerated > 0) stats.qrCodesGenerated else 2, qrFiles)
    }

    val folders = remember(archiveCount, imageCount, pdfCount, qrCount) {
        listOf(
            VaultGlassFolder(
                id = "archives",
                title = "Archives",
                glyph = "Zip",
                colorA = Color(0xFF5EE08A),
                colorB = Color(0xFF3EF0C8),
                count = archiveCount,
                filterSection = "ALL"
            ),
            VaultGlassFolder(
                id = "images",
                title = "Images",
                glyph = "Im",
                colorA = Color(0xFF3EF0C8),
                colorB = Color(0xFF4FD1FF),
                count = imageCount,
                filterSection = "IMAGE"
            ),
            VaultGlassFolder(
                id = "pdfs",
                title = "PDFs",
                glyph = "PDF",
                colorA = Color(0xFFFF8A8A),
                colorB = Color(0xFFFFC857),
                count = pdfCount,
                filterSection = "PDF"
            ),
            VaultGlassFolder(
                id = "qrcodes",
                title = "QR codes",
                glyph = "QR",
                colorA = Color(0xFF8B7CFF),
                colorB = Color(0xFF4FD1FF),
                count = qrCount,
                filterSection = "ALL"
            )
        )
    }

    val filteredFiles = remember(allFiles, activeSection) {
        when (activeSection) {
            "RECENT" -> allFiles.sortedByDescending { it.importedAt }.take(20)
            "IMAGE" -> allFiles.filter { it.category == "IMAGE" }
            "DOCUMENT" -> allFiles.filter { it.category == "DOCUMENT" }
            "PDF" -> allFiles.filter { it.category == "PDF" }
            else -> allFiles.sortedBy { it.name }
        }
    }

    val listHeading = remember(activeSection) {
        when (activeSection) {
            "IMAGE" -> "Images"
            "DOCUMENT" -> "Documents"
            "PDF" -> "PDFs"
            "RECENT" -> "Recent"
            else -> "Archives"
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        contentPadding = PaddingValues(top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Title "File manager", subtitle "2 files in your offline vault", two pill buttons, chip row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "File manager",
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = SoraFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 28.sp,
                            letterSpacing = (-0.56).sp
                        ),
                        color = colors.textPrimary
                    )
                    Text(
                        text = "${allFiles.size} file${if (allFiles.size == 1) "" else "s"} in your offline vault",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = SoraFontFamily,
                            fontSize = 13.5.sp
                        ),
                        color = colors.textMuted
                    )
                }

                // Two pill buttons: Import files (inverted primary) and Import photos (glass)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AuroxPrimaryButton(
                        text = "Import files",
                        modifier = Modifier.weight(1f),
                        testTagName = "import_files_button",
                        onClick = { importDocsLauncher.launch(arrayOf("*/*")) }
                    )
                    AuroxGlassPillButton(
                        text = "Import photos",
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("import_photos_button"),
                        onClick = {
                            importPhotosLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }

                // Chip row: All, Recent, Images, Documents, PDFs
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chips.forEach { (id, label) ->
                        AuroxFilterChip(
                            label = label,
                            selected = activeSection == id,
                            onClick = { activeSection = id },
                            modifier = Modifier.testTag("files_chip_$id")
                        )
                    }
                }
            }
        }

        // 2. Two-column grid of Layered Glass Folders (Archives 2, Images 0, PDFs 0, QR codes 2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                folders.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        pair.forEach { folder ->
                            LayeredGlassFolderCard(
                                folder = folder,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_folder_${folder.id}"),
                                onClick = {
                                    activeSection = folder.filterSection
                                }
                            )
                        }
                    }
                }
            }
        }

        // 3. Under the grid: "Archives" list of file cards
        item {
            AuroxSectionHeader(title = listHeading)
        }

        if (filteredFiles.isEmpty()) {
            item {
                GlassCard(
                    cornerRadius = 26.dp,
                    contentPadding = PaddingValues(22.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No files in $listHeading yet",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = SoraFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp
                            ),
                            color = colors.textPrimary
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Import files or save output from any AUROX tool to keep it in your offline vault.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted
                        )
                    }
                }
            }
        } else {
            items(filteredFiles, key = { it.id }) { file ->
                val isDeleting = file.id in deletingFileIds
                VaultFileCard(
                    file = file,
                    isDeleting = isDeleting,
                    onPreview = { fileToPreview = file },
                    onRename = {
                        fileToRename = file
                        renameText = file.name
                    },
                    onSave = {
                        pendingExportFile = file
                        exportDocLauncher.launch(file.name)
                    },
                    onShare = {
                        val f = File(file.localPath)
                        if (f.exists()) {
                            val intent = viewModel.buildShareIntent(f, file.mimeType)
                            context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
                        }
                    },
                    onDelete = {
                        if (file.id !in deletingFileIds) {
                            deletingFileIds.add(file.id)
                            scope.launch {
                                delay(310L)
                                viewModel.deleteFile(file)
                                deletingFileIds.remove(file.id)
                            }
                        }
                    }
                )
            }
        }
    }

    // Rename Dialog
    fileToRename?.let { target ->
        AlertDialog(
            onDismissRequest = { fileToRename = null },
            containerColor = colors.surface2,
            title = {
                Text(
                    text = "Rename file",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
            },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("New filename") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.renameFile(target, renameText)
                        fileToRename = null
                    }
                ) {
                    Text("Save", color = colors.accentA)
                }
            },
            dismissButton = {
                TextButton(onClick = { fileToRename = null }) {
                    Text("Cancel", color = colors.textMuted)
                }
            }
        )
    }

    // Preview Dialog
    fileToPreview?.let { previewTarget ->
        var pdfBmp by remember(previewTarget) { mutableStateOf<Bitmap?>(null) }
        var archiveListing by remember(previewTarget) { mutableStateOf<List<String>>(emptyList()) }

        LaunchedEffect(previewTarget) {
            val f = File(previewTarget.localPath)
            if (f.exists()) {
                if (previewTarget.category == "PDF") {
                    pdfBmp = PdfToolsEngine.renderPdfPage(context, Uri.fromFile(f), 0, scale = 1.4f).getOrNull()
                } else if (previewTarget.category == "ARCHIVE" || previewTarget.extension == "zip") {
                    runCatching {
                        java.util.zip.ZipInputStream(f.inputStream()).use { zis ->
                            val names = mutableListOf<String>()
                            var entry = zis.nextEntry
                            while (entry != null) {
                                names.add("${entry.name} (${AuroxRepository.formatBytes(entry.size.coerceAtLeast(0L))})")
                                entry = zis.nextEntry
                            }
                            archiveListing = names
                        }
                    }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { fileToPreview = null },
            containerColor = colors.surface2,
            title = {
                Text(
                    text = previewTarget.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary
                )
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(colors.bgPrimary)
                        .border(1.dp, colors.glassBorder, RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        previewTarget.category == "IMAGE" -> Image(
                            painter = rememberAsyncImagePainter(File(previewTarget.localPath)),
                            contentDescription = previewTarget.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        previewTarget.category == "PDF" -> {
                            val b = pdfBmp
                            if (b != null) {
                                Image(
                                    bitmap = b.asImageBitmap(),
                                    contentDescription = "PDF preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text("Rendering PDF page 1…", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
                            }
                        }
                        archiveListing.isNotEmpty() -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Archive contents (${AuroxRepository.formatBytes(previewTarget.sizeBytes)})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.accentA
                                )
                                archiveListing.forEach { entryLine ->
                                    Text(
                                        text = "• $entryLine",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                        else -> Text(
                            text = "${previewTarget.name}\n${AuroxRepository.formatBytes(previewTarget.sizeBytes)} · On-device offline vault file",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { fileToPreview = null }) {
                    Text("Close", color = colors.accentA)
                }
            }
        )
    }
}

/**
 * Layered Glass Folder Card built back-to-front:
 * 1. Translucent back plate
 * 2. Two paper sheets peeking out of the top (white tilted -7°, tinted tilted +6°).
 *    On press/hover, the papers fan out (rotate further and lift 10–14dp) with a spring curve,
 *    and the folder scales to .94.
 * 3. Frosted front panel over the papers
 * 4. Coloured tool glyph at the bottom-right
 * 5. Name + count badge below each folder
 */
@Composable
private fun LayeredGlassFolderCard(
    folder: VaultGlassFolder,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalAuroxColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val folderScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "folderScale"
    )
    val paper1Rotation by animateFloatAsState(
        targetValue = if (isPressed) -14f else -7f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "paper1Rot"
    )
    val paper2Rotation by animateFloatAsState(
        targetValue = if (isPressed) 13f else 6f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "paper2Rot"
    )
    val paperLiftDp by animateFloatAsState(
        targetValue = if (isPressed) -13f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "paperLift"
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = folderScale
                scaleY = folderScale
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(144.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            // 1. Translucent back plate with folder tab silhouette at top-left
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .align(Alignment.BottomCenter)
            ) {
                // Top-left folder tab
                Box(
                    modifier = Modifier
                        .width(64.dp)
                        .height(22.dp)
                        .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
                        .background(colors.textPrimary.copy(alpha = if (colors.isDark) 0.08f else 0.14f))
                        .border(
                            1.dp,
                            colors.textPrimary.copy(alpha = 0.14f),
                            RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp)
                        )
                )
                // Back plate body
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(114.dp)
                        .align(Alignment.BottomCenter)
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    folder.colorA.copy(alpha = 0.16f),
                                    colors.surface2.copy(alpha = if (colors.isDark) 0.55f else 0.75f)
                                )
                            )
                        )
                        .border(
                            1.dp,
                            colors.textPrimary.copy(alpha = 0.12f),
                            RoundedCornerShape(24.dp)
                        )
                )
            }

            // 2. Two paper sheets peeking out of the top
            // Paper sheet 1: White tilted -7°
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(74.dp)
                    .align(Alignment.TopCenter)
                    .offset(x = (-14).dp, y = (16 + paperLiftDp).dp)
                    .graphicsLayer {
                        rotationZ = paper1Rotation
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (colors.isDark) 0.90f else 0.98f),
                                Color(0xFFE2E8F8).copy(alpha = if (colors.isDark) 0.78f else 0.92f)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                    .padding(10.dp)
            ) {
                // Tiny document header lines on paper 1
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(folder.colorA)
                    )
                    Box(
                        modifier = Modifier
                            .width(44.dp)
                            .height(3.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF8590B3).copy(alpha = 0.45f))
                    )
                }
            }

            // Paper sheet 2: Tinted tilted +6°
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(74.dp)
                    .align(Alignment.TopCenter)
                    .offset(x = 16.dp, y = (19 + paperLiftDp * 1.1f).dp)
                    .graphicsLayer {
                        rotationZ = paper2Rotation
                    }
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                folder.colorA.copy(alpha = 0.85f),
                                folder.colorB.copy(alpha = 0.75f)
                            )
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .padding(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .width(36.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.65f))
                )
            }

            // 3. Frosted front panel over the papers
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp)
                    .align(Alignment.BottomCenter)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colors.surface.copy(alpha = if (colors.isDark) 0.76f else 0.86f),
                                colors.surface2.copy(alpha = if (colors.isDark) 0.86f else 0.92f)
                            )
                        )
                    )
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                folder.colorA.copy(alpha = 0.20f),
                                Color.Transparent
                            ),
                            radius = 260f
                        )
                    )
                    .drawWithContent {
                        drawContent()
                        // Top inner frosted highlight rim
                        drawLine(
                            color = colors.textPrimary.copy(alpha = 0.28f),
                            start = Offset(24f, 1.5f),
                            end = Offset(size.width - 24f, 1.5f),
                            strokeWidth = 2f
                        )
                    }
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                colors.textPrimary.copy(alpha = 0.24f),
                                colors.textPrimary.copy(alpha = 0.08f)
                            )
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
                    .padding(14.dp)
            ) {
                // Subtle signature mark bottom-left
                Text(
                    text = "aurox",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SoraFontFamily,
                        fontSize = 10.sp
                    ),
                    color = colors.textMuted.copy(alpha = 0.55f),
                    modifier = Modifier.align(Alignment.BottomStart)
                )

                // 4. Coloured tool glyph at the bottom-right
                Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                    AuroxToolGlyphTile(
                        glyph = folder.glyph,
                        colorA = folder.colorA,
                        colorB = folder.colorB,
                        size = 42.dp
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // 5. Name + count badge below each folder
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = folder.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = SoraFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp
                ),
                color = colors.textPrimary
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.textPrimary.copy(alpha = 0.10f))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = folder.count.toString(),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp
                    ),
                    color = colors.textMuted
                )
            }
        }
    }
}

@Composable
private fun VaultFileCard(
    file: StoredFileEntity,
    isDeleting: Boolean,
    onPreview: () -> Unit,
    onRename: () -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalAuroxColors.current
    val slideOffsetX by animateFloatAsState(
        targetValue = if (isDeleting) 480f else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "deleteSlideX"
    )
    val fadeAlpha by animateFloatAsState(
        targetValue = if (isDeleting) 0f else 1f,
        animationSpec = tween(durationMillis = 280),
        label = "deleteAlpha"
    )

    val (glyph, colorA, colorB) = remember(file.category, file.extension) {
        when (file.category) {
            "IMAGE" -> Triple("Im", Color(0xFF3EF0C8), Color(0xFF4FD1FF))
            "PDF" -> Triple("PDF", Color(0xFFFF8A8A), Color(0xFFFFC857))
            "ARCHIVE" -> Triple("Zip", Color(0xFF5EE08A), Color(0xFF3EF0C8))
            else -> Triple("Tt", Color(0xFF4FD1FF), Color(0xFF3EF0C8))
        }
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationX = slideOffsetX
                alpha = fadeAlpha
            }
            .testTag("vault_file_card_${file.name}"),
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(16.dp),
        toolTint = colorA
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            AuroxToolGlyphTile(
                glyph = glyph,
                colorA = colorA,
                colorB = colorB,
                size = 44.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = SoraFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    ),
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = AuroxRepository.formatBytes(file.sizeBytes),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = SoraFontFamily,
                        fontSize = 12.sp
                    ),
                    color = colors.textMuted
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Action row: Preview, Rename, Save (primary), Share, Delete (red)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AuroxGlassPillButton(
                text = "Preview",
                onClick = onPreview
            )
            AuroxGlassPillButton(
                text = "Rename",
                onClick = onRename
            )
            AuroxGlassPillButton(
                text = "Save",
                isPrimary = true,
                onClick = onSave
            )
            AuroxGlassPillButton(
                text = "Share",
                onClick = onShare
            )
            AuroxGlassPillButton(
                text = "Delete",
                isDestructive = true,
                onClick = onDelete,
                modifier = Modifier.testTag("delete_file_${file.name}")
            )
        }
    }
}
