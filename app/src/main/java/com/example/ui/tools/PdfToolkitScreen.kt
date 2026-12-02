package com.example.ui.tools

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CallSplit
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MergeType
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextSnippet
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AuroxRepository
import com.example.engine.PageNumberPosition
import com.example.engine.PdfCompressionPreset
import com.example.engine.PdfDocumentInfo
import com.example.engine.PdfOperationOutput
import com.example.engine.PdfToolsEngine
import com.example.ui.components.AuroxPrimaryButton
import com.example.ui.components.AuroxStatusPill
import com.example.ui.components.AuroxToolTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.viewmodel.AuroxViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun PdfToolkitScreen(
    viewModel: AuroxViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val colors = LocalAuroxColors.current

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Preview & Info", "Organize Pages", "Merge & Split", "Images → PDF", "Text & Optimize")

    // Loaded single PDF state
    var pdfInfo by remember { mutableStateOf<PdfDocumentInfo?>(null) }
    var currentPageIdx by remember { mutableIntStateOf(0) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var zoomScale by remember { mutableFloatStateOf(1f) }

    // Page plan state for Extract / Rotate / Delete / Reorder / Number
    val pageOrder = remember { mutableStateListOf<Int>() }
    val selectedPages = remember { mutableStateListOf<Int>() }
    val pageRotations = remember { mutableStateMapOf<Int, Int>() }
    var addPageNumbers by remember { mutableStateOf(false) }
    var numberPosition by remember { mutableStateOf(PageNumberPosition.BOTTOM_CENTER) }
    var numberPrefix by remember { mutableStateOf("Page ") }

    // Merge / Split / Images state
    val mergeUris = remember { mutableStateListOf<Uri>() }
    var pagesPerSplit by remember { mutableIntStateOf(1) }
    val imageUris = remember { mutableStateListOf<Uri>() }

    // Text & Optimize state
    var extractedText by remember { mutableStateOf<String?>(null) }
    var compressionPreset by remember { mutableStateOf(PdfCompressionPreset.BALANCED) }

    // Common progress & output state
    var isWorking by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0f) }
    var lastOutput by remember { mutableStateOf<PdfOperationOutput?>(null) }
    var lastZipOutput by remember { mutableStateOf<File?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var pendingExportFile by remember { mutableStateOf<File?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val src = pendingExportFile
        if (uri != null && src != null) viewModel.exportFileToUri(src.absolutePath, uri)
        pendingExportFile = null
    }

    val pickSinglePdf = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                isWorking = true
                errorMsg = null
                extractedText = null
                lastOutput = null
                val res = PdfToolsEngine.inspectPdf(context, uri)
                if (res.isSuccess) {
                    val info = res.getOrThrow()
                    pdfInfo = info
                    currentPageIdx = 0
                    zoomScale = 1f
                    pageOrder.clear()
                    selectedPages.clear()
                    pageRotations.clear()
                    for (i in 0 until info.pageCount) {
                        pageOrder.add(i)
                        selectedPages.add(i)
                    }
                } else {
                    errorMsg = res.exceptionOrNull()?.message ?: "Unable to open PDF."
                }
                isWorking = false
            }
        }
    }

    val pickMultiplePdfs = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            mergeUris.addAll(uris)
        }
    }

    val pickImagesForPdf = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(30)) { uris ->
        if (uris.isNotEmpty()) {
            imageUris.clear()
            imageUris.addAll(uris)
        }
    }

    LaunchedEffect(pdfInfo, currentPageIdx) {
        val info = pdfInfo ?: return@LaunchedEffect
        val rendered = PdfToolsEngine.renderPdfPage(context, info.uri, currentPageIdx, scale = 1.6f)
        previewBitmap = rendered.getOrNull()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
    ) {
        AuroxToolTopBar(
            title = "PDF Studio",
            subtitle = "Merge, Split, Organize, Convert & Inspect PDFs",
            onBack = onBack,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite
        )

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = colors.bgSecondary,
            contentColor = colors.accentSecondary,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
            }
        }

        if (isWorking) {
            LinearProgressIndicator(
                progress = { if (progress > 0f) progress else 0.5f },
                modifier = Modifier.fillMaxWidth(),
                color = colors.accentSecondary
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Active PDF Selector for tabs 0, 1, 4 (and split in tab 2)
            if (selectedTab != 3) {
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pdfInfo?.fileName ?: "Open a PDF Document",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = pdfInfo?.let {
                                        "${it.pageCount} pages • ${AuroxRepository.formatBytes(it.sizeBytes)}"
                                    } ?: "Processed 100% locally on your device",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            AuroxPrimaryButton(
                                text = if (pdfInfo == null) "Select PDF" else "Change",
                                icon = Icons.Rounded.PictureAsPdf,
                                testTagName = "pick_pdf_button",
                                onClick = { pickSinglePdf.launch(arrayOf("application/pdf")) }
                            )
                        }
                        errorMsg?.let {
                            Spacer(Modifier.height(8.dp))
                            Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error)
                        }
                    }
                }
            }

            when (selectedTab) {
                0 -> {
                    // PREVIEW & INFO
                    pdfInfo?.let { info ->
                        item {
                            GlassCard {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Page ${currentPageIdx + 1} of ${info.pageCount}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = colors.textPrimary
                                    )
                                    Row {
                                        IconButton(
                                            enabled = currentPageIdx > 0,
                                            onClick = { currentPageIdx-- }
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Previous page")
                                        }
                                        IconButton(
                                            enabled = currentPageIdx < info.pageCount - 1,
                                            onClick = { currentPageIdx++ }
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Next page")
                                        }
                                        IconButton(onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(1f) }) {
                                            Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
                                        }
                                        IconButton(onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(3f) }) {
                                            Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
                                        }
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(320.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.bgPrimary)
                                        .border(1.dp, colors.glassBorder, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val bmp = previewBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "PDF page preview",
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                                        )
                                    } else {
                                        Text("Rendering page...", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                                    }
                                }
                            }
                        }

                        item {
                            GlassCard {
                                Text("PDF Metadata & Information", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Spacer(Modifier.height(8.dp))
                                InfoRow("File Name", info.fileName)
                                InfoRow("Pages", "${info.pageCount}")
                                InfoRow("File Size", AuroxRepository.formatBytes(info.sizeBytes))
                                InfoRow("Title", info.title ?: "Not specified")
                                InfoRow("Author", info.author ?: "Not specified")
                                InfoRow("Creator", info.creator ?: "Not specified")
                                InfoRow("Producer", info.producer ?: "Not specified")
                            }
                        }
                    }
                }

                1 -> {
                    // ORGANIZE: EXTRACT / ROTATE / DELETE / REORDER / PAGE NUMBERS
                    pdfInfo?.let { info ->
                        item {
                            GlassCard {
                                Text("Page Organizer", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text(
                                    "Uncheck pages to delete or extract only checked pages. Rotate or reorder pages below.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        selectedPages.clear()
                                        selectedPages.addAll(pageOrder)
                                    }) { Text("Select All") }
                                    OutlinedButton(onClick = {
                                        selectedPages.clear()
                                    }) { Text("Clear") }
                                    OutlinedButton(onClick = {
                                        selectedPages.forEach { p ->
                                            pageRotations[p] = ((pageRotations[p] ?: 0) + 90) % 360
                                        }
                                    }) { Text("Rotate Selected +90°") }
                                }
                                Spacer(Modifier.height(10.dp))

                                pageOrder.forEachIndexed { pos, origPage ->
                                    val checked = origPage in selectedPages
                                    val rot = pageRotations[origPage] ?: 0
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(colors.bgSecondary)
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = checked,
                                            onCheckedChange = { isChecked ->
                                                if (isChecked) selectedPages.add(origPage) else selectedPages.remove(origPage)
                                            }
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Page ${origPage + 1}", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                            if (rot != 0) {
                                                Text("Rotated ${rot}°", style = MaterialTheme.typography.labelSmall, color = colors.highlight)
                                            }
                                        }
                                        IconButton(onClick = {
                                            pageRotations[origPage] = (rot + 90) % 360
                                        }) {
                                            Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = "Rotate 90 degrees", tint = colors.accentSecondary)
                                        }
                                        IconButton(
                                            enabled = pos > 0,
                                            onClick = {
                                                val tmp = pageOrder[pos - 1]
                                                pageOrder[pos - 1] = pageOrder[pos]
                                                pageOrder[pos] = tmp
                                            }
                                        ) {
                                            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move page up")
                                        }
                                        IconButton(
                                            enabled = pos < pageOrder.lastIndex,
                                            onClick = {
                                                val tmp = pageOrder[pos + 1]
                                                pageOrder[pos + 1] = pageOrder[pos]
                                                pageOrder[pos] = tmp
                                            }
                                        ) {
                                            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move page down")
                                        }
                                    }
                                }

                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Add Page Numbers", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    Switch(checked = addPageNumbers, onCheckedChange = { addPageNumbers = it })
                                }
                                if (addPageNumbers) {
                                    Spacer(Modifier.height(8.dp))
                                    OutlinedTextField(
                                        value = numberPrefix,
                                        onValueChange = { numberPrefix = it },
                                        label = { Text("Prefix (e.g. 'Page ')") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        PageNumberPosition.entries.forEach { posOpt ->
                                            FilterChip(
                                                selected = numberPosition == posOpt,
                                                onClick = { numberPosition = posOpt },
                                                label = { Text(posOpt.label) }
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(14.dp))
                                val keptPages = pageOrder.filter { it in selectedPages }
                                AuroxPrimaryButton(
                                    text = "Build Updated PDF (${keptPages.size} pages)",
                                    enabled = keptPages.isNotEmpty() && !isWorking,
                                    modifier = Modifier.fillMaxWidth(),
                                    testTagName = "build_organized_pdf_button",
                                    onClick = {
                                        scope.launch {
                                            isWorking = true
                                            progress = 0f
                                            errorMsg = null
                                            val res = PdfToolsEngine.rebuildPdfWithPlan(
                                                context = context,
                                                uri = info.uri,
                                                pageIndicesZeroBased = keptPages,
                                                rotationsByPage = pageRotations.toMap(),
                                                addPageNumbers = addPageNumbers,
                                                numberPosition = numberPosition,
                                                numberPrefix = numberPrefix,
                                                outputNamePrefix = "aurox_organized",
                                                outputDir = viewModel.repository.exportCacheDir,
                                                onProgress = { progress = it }
                                            )
                                            if (res.isSuccess) {
                                                val out = res.getOrThrow()
                                                lastOutput = out
                                                viewModel.saveOutputToVault(
                                                    out.outputFile, out.fileName, "application/pdf",
                                                    "pdf_toolkit", "PDF Organizer", "PDF",
                                                    "Built organized PDF (${out.pageCount} pages)"
                                                )
                                            } else {
                                                errorMsg = res.exceptionOrNull()?.message ?: "PDF build failed."
                                            }
                                            isWorking = false
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                2 -> {
                    // MERGE & SPLIT
                    item {
                        GlassCard {
                            Text("Merge Multiple PDFs", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                "Combine 2 or more PDF files in order into a single document.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { pickMultiplePdfs.launch(arrayOf("application/pdf")) }
                                ) { Text("Add PDFs (${mergeUris.size})") }
                                if (mergeUris.isNotEmpty()) {
                                    OutlinedButton(onClick = { mergeUris.clear() }) { Text("Clear List") }
                                }
                            }
                            if (mergeUris.isNotEmpty()) {
                                Spacer(Modifier.height(8.dp))
                                mergeUris.forEachIndexed { idx, uri ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            "${idx + 1}. ${uri.lastPathSegment?.substringAfterLast('/') ?: "PDF Document"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = colors.textPrimary,
                                            modifier = Modifier.weight(1f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        IconButton(onClick = { mergeUris.removeAt(idx) }) {
                                            Icon(Icons.Rounded.Delete, contentDescription = "Remove", tint = colors.error)
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            AuroxPrimaryButton(
                                text = "Merge ${mergeUris.size} PDFs",
                                icon = Icons.Rounded.MergeType,
                                enabled = mergeUris.size >= 2 && !isWorking,
                                modifier = Modifier.fillMaxWidth(),
                                testTagName = "merge_pdfs_button",
                                onClick = {
                                    scope.launch {
                                        isWorking = true
                                        progress = 0f
                                        val res = PdfToolsEngine.mergePdfs(
                                            context = context,
                                            uris = mergeUris.toList(),
                                            outputDir = viewModel.repository.exportCacheDir,
                                            onProgress = { progress = it }
                                        )
                                        if (res.isSuccess) {
                                            val out = res.getOrThrow()
                                            lastOutput = out
                                            viewModel.saveOutputToVault(
                                                out.outputFile, out.fileName, "application/pdf",
                                                "pdf_toolkit", "Merge PDF", "PDF",
                                                "Merged ${mergeUris.size} PDFs (${out.pageCount} pages)"
                                            )
                                        } else {
                                            errorMsg = res.exceptionOrNull()?.message
                                        }
                                        isWorking = false
                                    }
                                }
                            )
                        }
                    }

                    item {
                        GlassCard {
                            Text("Split PDF into Separate Files", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                "Splits the currently selected PDF above into chunks packaged in a ZIP archive.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1, 2, 3, 5).forEach { n ->
                                    FilterChip(
                                        selected = pagesPerSplit == n,
                                        onClick = { pagesPerSplit = n },
                                        label = { Text("$n pg/file") }
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            AuroxPrimaryButton(
                                text = "Split PDF to ZIP",
                                icon = Icons.Rounded.CallSplit,
                                enabled = pdfInfo != null && !isWorking,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    val info = pdfInfo ?: return@AuroxPrimaryButton
                                    scope.launch {
                                        isWorking = true
                                        progress = 0f
                                        val res = PdfToolsEngine.splitPdfToZip(
                                            context = context,
                                            uri = info.uri,
                                            pagesPerSplit = pagesPerSplit,
                                            outputDir = viewModel.repository.exportCacheDir,
                                            onProgress = { progress = it }
                                        )
                                        if (res.isSuccess) {
                                            val zip = res.getOrThrow()
                                            lastZipOutput = zip
                                            viewModel.saveOutputToVault(
                                                zip, zip.name, "application/zip",
                                                "pdf_toolkit", "Split PDF", "PDF",
                                                "Split ${info.fileName} ($pagesPerSplit page(s) per PDF)"
                                            )
                                        } else {
                                            errorMsg = res.exceptionOrNull()?.message
                                        }
                                        isWorking = false
                                    }
                                }
                            )
                        }
                    }
                }

                3 -> {
                    // IMAGES TO PDF
                    item {
                        GlassCard {
                            Text("Images to PDF", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                "Convert multiple photos or screenshots into a clean multi-page A4 PDF document.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        pickImagesForPdf.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Pick Images (${imageUris.size})")
                                }
                                AuroxPrimaryButton(
                                    text = "Create PDF",
                                    enabled = imageUris.isNotEmpty() && !isWorking,
                                    modifier = Modifier.weight(1f),
                                    testTagName = "images_to_pdf_button",
                                    onClick = {
                                        scope.launch {
                                            isWorking = true
                                            progress = 0f
                                            val res = PdfToolsEngine.imagesToPdf(
                                                context = context,
                                                imageUris = imageUris.toList(),
                                                outputDir = viewModel.repository.exportCacheDir,
                                                onProgress = { progress = it }
                                            )
                                            if (res.isSuccess) {
                                                val out = res.getOrThrow()
                                                lastOutput = out
                                                viewModel.saveOutputToVault(
                                                    out.outputFile, out.fileName, "application/pdf",
                                                    "pdf_toolkit", "Images to PDF", "PDF",
                                                    "Created PDF from ${imageUris.size} images"
                                                )
                                            } else {
                                                errorMsg = res.exceptionOrNull()?.message
                                            }
                                            isWorking = false
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                4 -> {
                    // EXTRACT TEXT & PDF COMPRESSION
                    item {
                        GlassCard {
                            Text("Extract Selectable Text", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                "Extracts embedded text from digital PDFs. Scanned image-only PDFs require OCR and cannot automatically produce searchable text.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            AuroxPrimaryButton(
                                text = "Extract Text from PDF",
                                icon = Icons.Rounded.TextSnippet,
                                enabled = pdfInfo != null && !isWorking,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    val info = pdfInfo ?: return@AuroxPrimaryButton
                                    scope.launch {
                                        isWorking = true
                                        val res = PdfToolsEngine.extractSelectableText(context, info.uri)
                                        extractedText = if (res.isSuccess) {
                                            val t = res.getOrThrow()
                                            t.ifBlank { "No embedded selectable text streams were found. This document may be a scanned image PDF or use custom font encoding." }
                                        } else {
                                            "Extraction error: ${res.exceptionOrNull()?.message}"
                                        }
                                        viewModel.logToolActivity("pdf_toolkit", "PDF Text Extractor", "PDF", "Inspected text streams in ${info.fileName}")
                                        isWorking = false
                                    }
                                }
                            )
                            extractedText?.let { txt ->
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = txt,
                                    onValueChange = {},
                                    readOnly = true,
                                    modifier = Modifier.fillMaxWidth().height(160.dp)
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(onClick = {
                                    clipboard.setText(AnnotatedString(txt))
                                    viewModel.postNotification("Copied", "Extracted text copied to clipboard.")
                                }) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Copy Extracted Text")
                                }
                            }
                        }
                    }

                    item {
                        GlassCard {
                            Text("PDF Optimization & Compression", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                "Re-encodes PDF pages with optimized JPEG compression. Actual size reduction depends heavily on document content (image-rich PDFs shrink more than pure text PDFs).",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                PdfCompressionPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = compressionPreset == preset,
                                        onClick = { compressionPreset = preset },
                                        label = { Text(preset.label) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(compressionPreset.note, style = MaterialTheme.typography.labelSmall, color = colors.highlight)
                            Spacer(Modifier.height(10.dp))
                            AuroxPrimaryButton(
                                text = "Optimize PDF",
                                icon = Icons.Rounded.Compress,
                                enabled = pdfInfo != null && !isWorking,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    val info = pdfInfo ?: return@AuroxPrimaryButton
                                    scope.launch {
                                        isWorking = true
                                        progress = 0f
                                        val res = PdfToolsEngine.rebuildPdfWithPlan(
                                            context = context,
                                            uri = info.uri,
                                            pageIndicesZeroBased = (0 until info.pageCount).toList(),
                                            outputNamePrefix = "aurox_optimized",
                                            scale = compressionPreset.scale,
                                            jpegRecompressQuality = compressionPreset.jpegQuality,
                                            outputDir = viewModel.repository.exportCacheDir,
                                            onProgress = { progress = it }
                                        )
                                        if (res.isSuccess) {
                                            val out = res.getOrThrow()
                                            lastOutput = out
                                            viewModel.saveOutputToVault(
                                                out.outputFile, out.fileName, "application/pdf",
                                                "pdf_toolkit", "PDF Optimizer", "PDF",
                                                "Optimized ${info.fileName} (${AuroxRepository.formatBytes(info.sizeBytes)} → ${AuroxRepository.formatBytes(out.sizeBytes)})"
                                            )
                                        } else {
                                            errorMsg = res.exceptionOrNull()?.message
                                        }
                                        isWorking = false
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Output Result Card
            lastOutput?.let { out ->
                item {
                    GlassCard(accentBorder = colors.success) {
                        Text("Output PDF Ready", style = MaterialTheme.typography.titleMedium, color = colors.success)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${out.fileName} • ${out.pageCount} pages • ${AuroxRepository.formatBytes(out.sizeBytes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textPrimary
                        )
                        out.originalSizeBytes?.let { orig ->
                            Text(
                                "Original: ${AuroxRepository.formatBytes(orig)} → Output: ${AuroxRepository.formatBytes(out.sizeBytes)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            AuroxPrimaryButton(
                                text = "Export PDF",
                                icon = Icons.Rounded.Download,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    pendingExportFile = out.outputFile
                                    exportLauncher.launch(out.fileName)
                                }
                            )
                            OutlinedButton(
                                onClick = {
                                    val share = viewModel.buildShareIntent(out.outputFile, "application/pdf")
                                    context.startActivity(Intent.createChooser(share, "Share PDF"))
                                },
                                modifier = Modifier.height(50.dp)
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = "Share PDF")
                            }
                        }
                    }
                }
            }

            lastZipOutput?.let { zip ->
                item {
                    GlassCard(accentBorder = colors.accentSecondary) {
                        Text("Split Archive Ready", style = MaterialTheme.typography.titleMedium, color = colors.accentSecondary)
                        Text("${zip.name} • ${AuroxRepository.formatBytes(zip.length())}", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        AuroxPrimaryButton(
                            text = "Export Split ZIP",
                            icon = Icons.Rounded.Download,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                pendingExportFile = zip
                                exportLauncher.launch(zip.name)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    val colors = LocalAuroxColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
