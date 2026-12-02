package com.example.ui.tools

import android.content.Intent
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.rememberAsyncImagePainter
import com.example.data.AuroxRepository
import com.example.data.UserSettings
import com.example.engine.ImageMetadata
import com.example.engine.ImageOutputFormat
import com.example.engine.ImageProcessOptions
import com.example.engine.ImageToolsEngine
import com.example.engine.ProcessedImageResult
import com.example.ui.components.AuroxPrimaryButton
import com.example.ui.components.AuroxStatusPill
import com.example.ui.components.AuroxToolTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.viewmodel.AuroxViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

private data class BatchImageItem(
    val uri: Uri,
    val metadata: ImageMetadata? = null,
    val status: String = "Queued",
    val result: ProcessedImageResult? = null,
    val error: String? = null
)

@Composable
fun ImageToolkitScreen(
    viewModel: AuroxViewModel,
    settings: UserSettings,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalAuroxColors.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Convert/Compress, 1=Resize, 2=Batch
    var selectedFormat by remember { mutableStateOf(ImageOutputFormat.fromLabel(settings.defaultImageFormat)) }
    var quality by remember { mutableIntStateOf(settings.defaultImageQuality) }

    // Single image state
    var singleMetadata by remember { mutableStateOf<ImageMetadata?>(null) }
    var singleResult by remember { mutableStateOf<ProcessedImageResult?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showAfterPreview by remember { mutableStateOf(true) }
    var zoomScale by remember { mutableFloatStateOf(1f) }

    // Resize fields
    var widthInput by remember { mutableStateOf("") }
    var heightInput by remember { mutableStateOf("") }
    var lockAspect by remember { mutableStateOf(true) }
    var percentScale by remember { mutableIntStateOf(100) }

    // Batch state
    val batchItems = remember { mutableStateListOf<BatchImageItem>() }
    var batchProgress by remember { mutableFloatStateOf(0f) }
    var batchZipFile by remember { mutableStateOf<File?>(null) }

    // SAF export state
    var pendingExportFile by remember { mutableStateOf<File?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("*/*")
    ) { destUri ->
        val src = pendingExportFile
        if (destUri != null && src != null) {
            viewModel.exportFileToUri(src.absolutePath, destUri)
        }
        pendingExportFile = null
    }

    val singlePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            errorMessage = null
            singleResult = null
            scope.launch {
                val res = ImageToolsEngine.inspectImage(context, uri)
                if (res.isSuccess) {
                    val meta = res.getOrThrow()
                    singleMetadata = meta
                    widthInput = meta.width.toString()
                    heightInput = meta.height.toString()
                    percentScale = 100
                    zoomScale = 1f
                } else {
                    errorMessage = res.exceptionOrNull()?.message ?: "Unsupported image."
                }
            }
        }
    }

    val multiPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(25)
    ) { uris ->
        if (uris.isNotEmpty()) {
            batchItems.clear()
            batchZipFile = null
            batchProgress = 0f
            uris.forEach { batchItems.add(BatchImageItem(uri = it)) }
            scope.launch {
                batchItems.forEachIndexed { idx, item ->
                    val meta = ImageToolsEngine.inspectImage(context, item.uri).getOrNull()
                    if (idx < batchItems.size) {
                        batchItems[idx] = item.copy(
                            metadata = meta,
                            status = if (meta != null) "Ready (${meta.width}×${meta.height})" else "Invalid image",
                            error = if (meta == null) "Unsupported format" else null
                        )
                    }
                }
            }
        }
    }

    LaunchedEffect(singleMetadata) {
        singleMetadata?.let {
            widthInput = it.width.toString()
            heightInput = it.height.toString()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
    ) {
        AuroxToolTopBar(
            title = "Image Studio",
            subtitle = "Convert, Compress, Resize & Batch Export",
            onBack = onBack,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = colors.bgSecondary,
            contentColor = colors.accentSecondary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Convert & Compress") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Resize") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Batch (${batchItems.size})") })
        }

        if (selectedTab == 2) {
            // BATCH CONVERTER TAB
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard {
                        Text("Batch Image Converter", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Select multiple images to convert offline and export individually or as a single ZIP archive.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ImageOutputFormat.entries.forEach { fmt ->
                                FilterChip(
                                    selected = selectedFormat == fmt,
                                    onClick = { selectedFormat = fmt },
                                    label = { Text(fmt.label) }
                                )
                            }
                        }
                        if (selectedFormat.supportsQuality) {
                            Spacer(Modifier.height(8.dp))
                            Text("Quality: $quality%", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                            Slider(value = quality.toFloat(), onValueChange = { quality = it.toInt() }, valueRange = 15f..100f)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    multiPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                },
                                modifier = Modifier.weight(1f).testTag("batch_pick_images_button")
                            ) {
                                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Select Images")
                            }
                            AuroxPrimaryButton(
                                text = if (isProcessing) "Working..." else "Convert All",
                                enabled = batchItems.any { it.metadata != null } && !isProcessing,
                                icon = Icons.Rounded.Transform,
                                modifier = Modifier.weight(1f),
                                testTagName = "batch_convert_button",
                                onClick = {
                                    scope.launch {
                                        isProcessing = true
                                        batchProgress = 0f
                                        val doneResults = mutableListOf<ProcessedImageResult>()
                                        val validCount = batchItems.count { it.metadata != null }.coerceAtLeast(1)
                                        var completed = 0
                                        for (idx in batchItems.indices) {
                                            val item = batchItems[idx]
                                            val meta = item.metadata ?: continue
                                            batchItems[idx] = item.copy(status = "Converting...")
                                            val res = ImageToolsEngine.processImage(
                                                context = context,
                                                metadata = meta,
                                                options = ImageProcessOptions(format = selectedFormat, quality = quality),
                                                outputDir = viewModel.repository.exportCacheDir
                                            )
                                            completed++
                                            batchProgress = completed.toFloat() / validCount.toFloat()
                                            if (res.isSuccess) {
                                                val out = res.getOrThrow()
                                                doneResults.add(out)
                                                batchItems[idx] = item.copy(
                                                    status = "Done • ${AuroxRepository.formatBytes(out.outputBytes)}",
                                                    result = out,
                                                    error = null
                                                )
                                            } else {
                                                batchItems[idx] = item.copy(
                                                    status = "Failed",
                                                    error = res.exceptionOrNull()?.message ?: "Error"
                                                )
                                            }
                                        }
                                        if (doneResults.isNotEmpty()) {
                                            viewModel.logToolActivity(
                                                "image_toolkit",
                                                "Image Batch Converter",
                                                "IMAGE",
                                                "Converted ${doneResults.size} images to ${selectedFormat.label}"
                                            )
                                            val zipRes = ImageToolsEngine.bundleResultsToZip(
                                                doneResults,
                                                viewModel.repository.exportCacheDir
                                            )
                                            batchZipFile = zipRes.getOrNull()
                                            viewModel.postNotification(
                                                "Batch Complete",
                                                "Converted ${doneResults.size} images to ${selectedFormat.label}."
                                            )
                                        }
                                        isProcessing = false
                                    }
                                }
                            )
                        }
                        if (isProcessing || batchProgress > 0f) {
                            Spacer(Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { batchProgress },
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                                color = colors.accentSecondary
                            )
                        }
                        batchZipFile?.let { zip ->
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                AuroxPrimaryButton(
                                    text = "Export ZIP (${AuroxRepository.formatBytes(zip.length())})",
                                    icon = Icons.Rounded.FolderZip,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        pendingExportFile = zip
                                        exportLauncher.launch(zip.name)
                                    }
                                )
                                OutlinedButton(
                                    onClick = {
                                        viewModel.saveOutputToVault(
                                            zip, zip.name, "application/zip",
                                            "image_toolkit", "Image Batch ZIP", "ARCHIVE",
                                            "Saved batch ZIP (${batchItems.count { it.result != null }} images)"
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.Save, contentDescription = "Save ZIP to Vault")
                                }
                            }
                        }
                    }
                }

                itemsIndexed(batchItems) { _, item ->
                    GlassCard(contentPadding = PaddingValues(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Image(
                                painter = rememberAsyncImagePainter(item.uri),
                                contentDescription = item.metadata?.fileName ?: "Image thumbnail",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.metadata?.fileName ?: "Image",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.error ?: item.status,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = when {
                                        item.error != null -> colors.error
                                        item.result != null -> colors.success
                                        else -> colors.textSecondary
                                    }
                                )
                            }
                            item.result?.let { out ->
                                IconButton(onClick = {
                                    pendingExportFile = out.outputFile
                                    exportLauncher.launch(out.fileName)
                                }) {
                                    Icon(Icons.Rounded.Download, contentDescription = "Export image", tint = colors.highlight)
                                }
                                IconButton(onClick = {
                                    val intent = viewModel.buildShareIntent(out.outputFile, out.format.mimeType)
                                    context.startActivity(Intent.createChooser(intent, "Share converted image"))
                                }) {
                                    Icon(Icons.Rounded.Share, contentDescription = "Share image", tint = colors.accentSecondary)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // CONVERT/COMPRESS & RESIZE TABS
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = singleMetadata?.fileName ?: "Select an Image",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = singleMetadata?.let {
                                        "${it.format} • ${it.width} × ${it.height} px • ${AuroxRepository.formatBytes(it.sizeBytes)}"
                                    } ?: "Supports PNG, JPG, JPEG, and WebP locally",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.textSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            AuroxPrimaryButton(
                                text = if (singleMetadata == null) "Pick Image" else "Change",
                                icon = Icons.Rounded.AddPhotoAlternate,
                                testTagName = "pick_single_image_button",
                                onClick = {
                                    singlePicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            )
                        }

                        singleMetadata?.let { meta ->
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AuroxStatusPill("MIME: ${meta.mimeType}", colors.highlight)
                                AuroxStatusPill("${meta.width}×${meta.height}", colors.accentSecondary)
                                AuroxStatusPill(AuroxRepository.formatBytes(meta.sizeBytes), colors.accentPrimary)
                            }
                        }

                        errorMessage?.let { err ->
                            Spacer(Modifier.height(8.dp))
                            Text(err, style = MaterialTheme.typography.bodySmall, color = colors.error)
                        }
                    }
                }

                // Controls card
                if (singleMetadata != null) {
                    item {
                        GlassCard {
                            if (selectedTab == 0) {
                                Text("Output Format", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ImageOutputFormat.entries.forEach { fmt ->
                                        FilterChip(
                                            selected = selectedFormat == fmt,
                                            onClick = { selectedFormat = fmt },
                                            label = { Text(fmt.label) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(12.dp))
                                if (selectedFormat.supportsQuality) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Compression Quality", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                        Text("$quality%", style = MaterialTheme.typography.labelLarge, color = colors.highlight)
                                    }
                                    Slider(
                                        value = quality.toFloat(),
                                        onValueChange = { quality = it.toInt() },
                                        valueRange = 10f..100f
                                    )
                                } else {
                                    Text(
                                        "PNG uses lossless compression. Choose JPG or WebP for adjustable quality.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textSecondary
                                    )
                                }
                            } else {
                                // Resize controls
                                val orig = singleMetadata!!
                                val aspect = orig.width.toFloat() / orig.height.coerceAtLeast(1).toFloat()
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Dimensions (px)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                    FilterChip(
                                        selected = lockAspect,
                                        onClick = { lockAspect = !lockAspect },
                                        leadingIcon = {
                                            Icon(
                                                if (lockAspect) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        },
                                        label = { Text(if (lockAspect) "Aspect Locked" else "Freeform") }
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = widthInput,
                                        onValueChange = { v ->
                                            val digits = v.filter { it.isDigit() }
                                            widthInput = digits
                                            if (lockAspect) {
                                                digits.toIntOrNull()?.let { w ->
                                                    heightInput = (w / aspect).toInt().coerceAtLeast(1).toString()
                                                }
                                            }
                                        },
                                        label = { Text("Width") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = heightInput,
                                        onValueChange = { v ->
                                            val digits = v.filter { it.isDigit() }
                                            heightInput = digits
                                            if (lockAspect) {
                                                digits.toIntOrNull()?.let { h ->
                                                    widthInput = (h * aspect).toInt().coerceAtLeast(1).toString()
                                                }
                                            }
                                        },
                                        label = { Text("Height") },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Text("Scale by Percentage: $percentScale%", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(25, 50, 75, 100, 150).forEach { pct ->
                                        FilterChip(
                                            selected = percentScale == pct,
                                            onClick = {
                                                percentScale = pct
                                                widthInput = ((orig.width * pct) / 100).coerceAtLeast(16).toString()
                                                heightInput = ((orig.height * pct) / 100).coerceAtLeast(16).toString()
                                            },
                                            label = { Text("$pct%") }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("Presets", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(
                                        "Avatar 512" to (512 to 512),
                                        "Square 1080" to (1080 to 1080),
                                        "HD 720p" to (1280 to 720),
                                        "Full HD" to (1920 to 1080)
                                    ).forEach { (label, dims) ->
                                        FilterChip(
                                            selected = false,
                                            onClick = {
                                                lockAspect = false
                                                widthInput = dims.first.toString()
                                                heightInput = dims.second.toString()
                                            },
                                            label = { Text(label) }
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            AuroxPrimaryButton(
                                text = if (isProcessing) "Processing..." else if (selectedTab == 0) "Convert & Compress" else "Resize Image",
                                icon = Icons.Rounded.Transform,
                                enabled = !isProcessing,
                                modifier = Modifier.fillMaxWidth(),
                                testTagName = "process_single_image_button",
                                onClick = {
                                    val meta = singleMetadata ?: return@AuroxPrimaryButton
                                    scope.launch {
                                        isProcessing = true
                                        errorMessage = null
                                        val w = if (selectedTab == 1) widthInput.toIntOrNull() else null
                                        val h = if (selectedTab == 1) heightInput.toIntOrNull() else null
                                        val res = ImageToolsEngine.processImage(
                                            context = context,
                                            metadata = meta,
                                            options = ImageProcessOptions(
                                                format = selectedFormat,
                                                quality = quality,
                                                targetWidth = w,
                                                targetHeight = h
                                            ),
                                            outputDir = viewModel.repository.exportCacheDir
                                        )
                                        if (res.isSuccess) {
                                            val out = res.getOrThrow()
                                            singleResult = out
                                            showAfterPreview = true
                                            viewModel.logToolActivity(
                                                "image_toolkit",
                                                "Image Studio",
                                                "IMAGE",
                                                "Converted ${meta.fileName} → ${out.format.label} (${out.width}×${out.height}, ${AuroxRepository.formatBytes(out.outputBytes)})"
                                            )
                                            if (settings.defaultSaveToVault) {
                                                viewModel.saveOutputToVault(
                                                    out.outputFile,
                                                    out.fileName,
                                                    out.format.mimeType,
                                                    "image_toolkit",
                                                    "Image Studio",
                                                    "IMAGE",
                                                    "Saved ${out.fileName}"
                                                )
                                            } else {
                                                viewModel.postNotification("Image Ready", "Created ${out.fileName}")
                                            }
                                        } else {
                                            errorMessage = res.exceptionOrNull()?.message ?: "Processing failed."
                                        }
                                        isProcessing = false
                                    }
                                }
                            )
                        }
                    }

                    // Before / After Preview & Export Card
                    item {
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (singleResult != null && showAfterPreview) "After Preview" else "Original Preview",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.textPrimary
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (singleResult != null) {
                                        FilterChip(
                                            selected = showAfterPreview,
                                            onClick = { showAfterPreview = !showAfterPreview },
                                            leadingIcon = { Icon(Icons.Rounded.Compare, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text(if (showAfterPreview) "After" else "Before") }
                                        )
                                    }
                                    IconButton(onClick = { zoomScale = (zoomScale - 0.25f).coerceAtLeast(1f) }) {
                                        Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out", tint = colors.textSecondary)
                                    }
                                    IconButton(onClick = { zoomScale = (zoomScale + 0.25f).coerceAtMost(3f) }) {
                                        Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in", tint = colors.textSecondary)
                                    }
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(230.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(colors.bgPrimary)
                                    .border(1.dp, colors.glassBorder, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                val model: Any? = if (singleResult != null && showAfterPreview) {
                                    singleResult!!.outputFile
                                } else {
                                    singleMetadata?.uri
                                }
                                Image(
                                    painter = rememberAsyncImagePainter(model),
                                    contentDescription = "Image preview",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer(scaleX = zoomScale, scaleY = zoomScale)
                                )
                            }

                            singleResult?.let { out ->
                                Spacer(Modifier.height(12.dp))
                                val deltaText = if (out.savingsPercent >= 0f) {
                                    String.format(Locale.US, "Reduced by %.1f%%", out.savingsPercent)
                                } else {
                                    String.format(Locale.US, "+%.1f%% larger", -out.savingsPercent)
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = colors.success, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "${AuroxRepository.formatBytes(out.originalBytes)} → ${AuroxRepository.formatBytes(out.outputBytes)}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.textPrimary
                                        )
                                    }
                                    AuroxStatusPill(
                                        deltaText,
                                        if (out.savingsPercent >= 0f) colors.success else colors.warning
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AuroxPrimaryButton(
                                        text = "Export",
                                        icon = Icons.Rounded.Download,
                                        modifier = Modifier.weight(1f),
                                        testTagName = "export_converted_image_button",
                                        onClick = {
                                            pendingExportFile = out.outputFile
                                            exportLauncher.launch(out.fileName)
                                        }
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            val share = viewModel.buildShareIntent(out.outputFile, out.format.mimeType)
                                            context.startActivity(Intent.createChooser(share, "Share Image"))
                                        },
                                        modifier = Modifier.height(50.dp)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
