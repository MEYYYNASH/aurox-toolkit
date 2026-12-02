package com.example.ui.tools

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.QrHistoryEntity
import com.example.engine.QrCodeEngine
import com.example.engine.QrCornerStyle
import com.example.engine.QrErrorCorrection
import com.example.engine.QrMatrix
import com.example.engine.QrPayloadType
import com.example.engine.QrStyleConfig
import com.example.ui.components.AuroxPrimaryButton
import com.example.ui.components.AuroxToolTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.viewmodel.AuroxViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

@Composable
fun QrStudioScreen(
    viewModel: AuroxViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val colors = LocalAuroxColors.current
    val qrHistory by viewModel.qrHistory.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Single, 1=Batch, 2=History
    var payloadType by remember { mutableStateOf(QrPayloadType.URL) }
    val fields = remember { mutableStateMapOf("url" to "https://aurox.app", "encryption" to "WPA") }

    // Customization
    var fgColor by remember { mutableStateOf(Color(0xFF0F172A)) }
    var bgColor by remember { mutableStateOf(Color.White) }
    var pixelSize by remember { mutableIntStateOf(900) }
    var marginModules by remember { mutableIntStateOf(4) }
    var errorCorrection by remember { mutableStateOf(QrErrorCorrection.M) }
    var cornerStyle by remember { mutableStateOf(QrCornerStyle.ROUNDED) }
    var centerLogo by remember { mutableStateOf<Bitmap?>(null) }

    // Output
    var generatedMatrix by remember { mutableStateOf<QrMatrix?>(null) }
    var generatedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var generatedPayload by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Batch mode
    var batchLines by remember { mutableStateOf("https://aurox.app\nHello from AUROX\nmailto:hello@aurox.app") }

    var pendingExportFile by remember { mutableStateOf<File?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val src = pendingExportFile
        if (uri != null && src != null) viewModel.exportFileToUri(src.absolutePath, uri)
        pendingExportFile = null
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val bmp = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                withContext(Dispatchers.Main) {
                    centerLogo = bmp
                    if (bmp != null) errorCorrection = QrErrorCorrection.H
                }
            }
        }
    }

    fun generateNow(saveHistory: Boolean = true) {
        val payloadRes = QrCodeEngine.buildPayload(payloadType, fields)
        if (payloadRes.isFailure) {
            errorMsg = payloadRes.exceptionOrNull()?.message
            return
        }
        val payload = payloadRes.getOrThrow()
        val matrixRes = QrCodeEngine.encode(payload, errorCorrection)
        if (matrixRes.isFailure) {
            errorMsg = matrixRes.exceptionOrNull()?.message
            return
        }
        errorMsg = null
        val matrix = matrixRes.getOrThrow()
        val cfg = QrStyleConfig(
            foregroundColor = fgColor.toArgb(),
            backgroundColor = bgColor.toArgb(),
            pixelSize = pixelSize,
            marginModules = marginModules,
            errorCorrection = errorCorrection,
            cornerStyle = cornerStyle,
            centerLogo = centerLogo
        )
        generatedMatrix = matrix
        generatedBitmap = QrCodeEngine.renderBitmap(matrix, cfg)
        generatedPayload = payload
        if (saveHistory) {
            viewModel.saveQrHistory(
                QrHistoryEntity(
                    qrType = payloadType.label,
                    label = payload.take(48),
                    payload = payload,
                    fgColorHex = String.format(Locale.US, "#%06X", 0xFFFFFF and fgColor.toArgb()),
                    bgColorHex = String.format(Locale.US, "#%06X", 0xFFFFFF and bgColor.toArgb()),
                    errorCorrection = errorCorrection.name,
                    cornerStyle = cornerStyle.name
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
    ) {
        AuroxToolTopBar(
            title = "QR Code Studio",
            subtitle = "Custom PNG & SVG QR Codes with 9 Formats",
            onBack = onBack,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = colors.bgSecondary,
            contentColor = colors.accentSecondary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Create QR") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Batch QR") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("History (${qrHistory.size})") })
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // QR Type Selector
                    item {
                        GlassCard {
                            Text("QR Content Type", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QrPayloadType.entries.forEach { t ->
                                    FilterChip(
                                        selected = payloadType == t,
                                        onClick = { payloadType = t; errorMsg = null },
                                        label = { Text(t.label) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))

                            // Dynamic fields per QR type
                            when (payloadType) {
                                QrPayloadType.URL -> QrField("Website URL", fields["url"].orEmpty()) { fields["url"] = it }
                                QrPayloadType.TEXT -> QrField("Plain Text", fields["text"].orEmpty(), singleLine = false) { fields["text"] = it }
                                QrPayloadType.WIFI -> {
                                    QrField("Network SSID", fields["ssid"].orEmpty()) { fields["ssid"] = it }
                                    Spacer(Modifier.height(8.dp))
                                    QrField("Password", fields["password"].orEmpty()) { fields["password"] = it }
                                    Spacer(Modifier.height(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        listOf("WPA", "WEP", "nopass").forEach { enc ->
                                            FilterChip(
                                                selected = (fields["encryption"] ?: "WPA") == enc,
                                                onClick = { fields["encryption"] = enc },
                                                label = { Text(if (enc == "nopass") "Open" else enc) }
                                            )
                                        }
                                    }
                                }
                                QrPayloadType.EMAIL -> {
                                    QrField("Recipient Email", fields["email"].orEmpty()) { fields["email"] = it }
                                    Spacer(Modifier.height(8.dp))
                                    QrField("Subject", fields["subject"].orEmpty()) { fields["subject"] = it }
                                    Spacer(Modifier.height(8.dp))
                                    QrField("Body", fields["body"].orEmpty(), singleLine = false) { fields["body"] = it }
                                }
                                QrPayloadType.PHONE -> QrField("Phone Number (e.g. +15551234567)", fields["phone"].orEmpty()) { fields["phone"] = it }
                                QrPayloadType.SMS -> {
                                    QrField("Phone Number", fields["phone"].orEmpty()) { fields["phone"] = it }
                                    Spacer(Modifier.height(8.dp))
                                    QrField("Message", fields["message"].orEmpty(), singleLine = false) { fields["message"] = it }
                                }
                                QrPayloadType.CONTACT -> {
                                    QrField("Full Name", fields["name"].orEmpty()) { fields["name"] = it }
                                    Spacer(Modifier.height(8.dp))
                                    QrField("Organization", fields["org"].orEmpty()) { fields["org"] = it }
                                    Spacer(Modifier.height(8.dp))
                                    QrField("Phone", fields["phone"].orEmpty()) { fields["phone"] = it }
                                    Spacer(Modifier.height(8.dp))
                                    QrField("Email", fields["email"].orEmpty()) { fields["email"] = it }
                                }
                                QrPayloadType.LOCATION -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedTextField(
                                            value = fields["lat"].orEmpty(),
                                            onValueChange = { fields["lat"] = it },
                                            label = { Text("Latitude") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = fields["lng"].orEmpty(),
                                            onValueChange = { fields["lng"] = it },
                                            label = { Text("Longitude") },
                                            singleLine = true,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                QrPayloadType.CALENDAR -> {
                                    QrField("Event Title", fields["title"].orEmpty()) { fields["title"] = it }
                                    Spacer(Modifier.height(8.dp))
                                    QrField("Start (YYYYMMDDTHHMMSS)", fields["start"].orEmpty()) { fields["start"] = it }
                                    Spacer(Modifier.height(8.dp))
                                    QrField("End (YYYYMMDDTHHMMSS)", fields["end"].orEmpty()) { fields["end"] = it }
                                    Spacer(Modifier.height(8.dp))
                                    QrField("Location", fields["location"].orEmpty()) { fields["location"] = it }
                                }
                            }

                            errorMsg?.let {
                                Spacer(Modifier.height(8.dp))
                                Text(it, style = MaterialTheme.typography.bodySmall, color = colors.error)
                            }
                        }
                    }

                    // Style & Customization Card
                    item {
                        GlassCard {
                            Text("Style & Customization", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Spacer(Modifier.height(10.dp))

                            Text("Foreground Color", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Spacer(Modifier.height(6.dp))
                            val fgSwatches = listOf(
                                Color(0xFF0F172A), Color(0xFF6366F1), Color(0xFF06B6D4),
                                Color(0xFF0EA5E9), Color(0xFF10B981), Color(0xFFEC4899), Color(0xFFFFFFFF)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                fgSwatches.forEach { c ->
                                    ColorDot(color = c, selected = fgColor == c) { fgColor = c }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Text("Background Color", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Spacer(Modifier.height(6.dp))
                            val bgSwatches = listOf(
                                Color.White, Color(0xFFF1F5F9), Color(0xFFE0F2FE),
                                Color(0xFF080B14), Color(0xFF151F30)
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                bgSwatches.forEach { c ->
                                    ColorDot(color = c, selected = bgColor == c) { bgColor = c }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            Text("Corner Style", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                QrCornerStyle.entries.forEach { style ->
                                    FilterChip(
                                        selected = cornerStyle == style,
                                        onClick = { cornerStyle = style },
                                        label = { Text(style.label) }
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Text("Error Correction", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                QrErrorCorrection.entries.forEach { ec ->
                                    FilterChip(
                                        selected = errorCorrection == ec,
                                        onClick = { errorCorrection = ec },
                                        label = { Text(ec.label) }
                                    )
                                }
                            }

                            Spacer(Modifier.height(8.dp))
                            Text("Resolution: ${pixelSize}px • Quiet Margin: $marginModules modules", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Slider(value = pixelSize.toFloat(), onValueChange = { pixelSize = (it.toInt() / 100) * 100 }, valueRange = 400f..1600f)
                            Slider(value = marginModules.toFloat(), onValueChange = { marginModules = it.toInt() }, valueRange = 1f..8f)

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(onClick = {
                                    logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }) {
                                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (centerLogo == null) "Add Center Logo" else "Change Logo")
                                }
                                if (centerLogo != null) {
                                    OutlinedButton(onClick = { centerLogo = null }) { Text("Remove Logo") }
                                }
                            }

                            Spacer(Modifier.height(12.dp))
                            AuroxPrimaryButton(
                                text = "Generate QR Code",
                                icon = Icons.Rounded.QrCode2,
                                modifier = Modifier.fillMaxWidth(),
                                testTagName = "generate_qr_button",
                                onClick = { generateNow(saveHistory = true) }
                            )
                        }
                    }

                    // Preview & Export Card
                    generatedBitmap?.let { bmp ->
                        val mat = generatedMatrix!!
                        item {
                            GlassCard(accentBorder = colors.accentSecondary) {
                                Text("QR Preview (Version ${mat.version} • ${mat.size}×${mat.size})", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Spacer(Modifier.height(12.dp))
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "Generated QR code",
                                        modifier = Modifier
                                            .size(230.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .border(1.dp, colors.glassBorder, RoundedCornerShape(16.dp))
                                    )
                                }
                                Spacer(Modifier.height(12.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    AuroxPrimaryButton(
                                        text = "PNG",
                                        icon = Icons.Rounded.Download,
                                        modifier = Modifier.weight(1f),
                                        testTagName = "export_qr_png_button",
                                        onClick = {
                                            scope.launch(Dispatchers.IO) {
                                                val f = File(viewModel.repository.exportCacheDir, "aurox_qr_${System.currentTimeMillis()}.png")
                                                FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                                                withContext(Dispatchers.Main) {
                                                    viewModel.saveOutputToVault(
                                                        f, f.name, "image/png",
                                                        "qr_generator", "QR Studio", "QR",
                                                        "Exported PNG QR code"
                                                    )
                                                    pendingExportFile = f
                                                    exportLauncher.launch(f.name)
                                                }
                                            }
                                        }
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            val svg = QrCodeEngine.renderSvg(
                                                mat,
                                                QrStyleConfig(
                                                    foregroundColor = fgColor.toArgb(),
                                                    backgroundColor = bgColor.toArgb(),
                                                    pixelSize = pixelSize,
                                                    marginModules = marginModules,
                                                    errorCorrection = errorCorrection,
                                                    cornerStyle = cornerStyle
                                                )
                                            )
                                            scope.launch(Dispatchers.IO) {
                                                val f = File(viewModel.repository.exportCacheDir, "aurox_qr_${System.currentTimeMillis()}.svg")
                                                f.writeText(svg)
                                                withContext(Dispatchers.Main) {
                                                    viewModel.saveOutputToVault(
                                                        f, f.name, "image/svg+xml",
                                                        "qr_generator", "QR Studio", "QR",
                                                        "Exported SVG vector QR code"
                                                    )
                                                    pendingExportFile = f
                                                    exportLauncher.launch(f.name)
                                                }
                                            }
                                        },
                                        modifier = Modifier.height(50.dp)
                                    ) {
                                        Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("SVG")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch(Dispatchers.IO) {
                                                val f = File(viewModel.repository.exportCacheDir, "aurox_qr_share.png")
                                                FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                                                withContext(Dispatchers.Main) {
                                                    val intent = viewModel.buildShareIntent(f, "image/png")
                                                    context.startActivity(Intent.createChooser(intent, "Share QR Code"))
                                                }
                                            }
                                        },
                                        modifier = Modifier.height(50.dp)
                                    ) {
                                        Icon(Icons.Rounded.Share, contentDescription = "Share QR")
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(generatedPayload))
                                            viewModel.postNotification("Copied", "QR payload copied to clipboard.")
                                        },
                                        modifier = Modifier.height(50.dp)
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy payload")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // BATCH QR GENERATOR
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        GlassCard {
                            Text("Batch QR Generator", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                "Enter one URL or text payload per line. AUROX will generate a PNG + SVG pair for each line and package them into a ZIP archive.",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.textSecondary
                            )
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = batchLines,
                                onValueChange = { batchLines = it },
                                label = { Text("Payloads (one per line)") },
                                modifier = Modifier.fillMaxWidth().height(180.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            AuroxPrimaryButton(
                                text = "Generate Batch ZIP",
                                icon = Icons.Rounded.FolderZip,
                                modifier = Modifier.fillMaxWidth(),
                                testTagName = "batch_qr_zip_button",
                                onClick = {
                                    val items = batchLines.lines().map { it.trim() }.filter { it.isNotEmpty() }
                                    if (items.isEmpty()) {
                                        viewModel.postNotification("Batch QR", "Enter at least one line.", isError = true)
                                        return@AuroxPrimaryButton
                                    }
                                    scope.launch(Dispatchers.IO) {
                                        val cfg = QrStyleConfig(
                                            foregroundColor = fgColor.toArgb(),
                                            backgroundColor = bgColor.toArgb(),
                                            pixelSize = pixelSize,
                                            marginModules = marginModules,
                                            errorCorrection = errorCorrection,
                                            cornerStyle = cornerStyle
                                        )
                                        val zipFile = File(viewModel.repository.exportCacheDir, "aurox_qr_batch_${System.currentTimeMillis()}.zip")
                                        var count = 0
                                        ZipOutputStream(FileOutputStream(zipFile)).use { zos ->
                                            items.forEachIndexed { idx, line ->
                                                val mat = QrCodeEngine.encode(line, errorCorrection).getOrNull() ?: return@forEachIndexed
                                                val bmp = QrCodeEngine.renderBitmap(mat, cfg)
                                                zos.putNextEntry(ZipEntry("qr_${idx + 1}.png"))
                                                bmp.compress(Bitmap.CompressFormat.PNG, 100, zos)
                                                zos.closeEntry()
                                                bmp.recycle()

                                                zos.putNextEntry(ZipEntry("qr_${idx + 1}.svg"))
                                                zos.write(QrCodeEngine.renderSvg(mat, cfg).toByteArray())
                                                zos.closeEntry()
                                                count++
                                            }
                                        }
                                        withContext(Dispatchers.Main) {
                                            viewModel.saveOutputToVault(
                                                zipFile, zipFile.name, "application/zip",
                                                "qr_generator", "Batch QR Studio", "QR",
                                                "Generated $count QR codes (PNG + SVG)"
                                            )
                                            pendingExportFile = zipFile
                                            exportLauncher.launch(zipFile.name)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            else -> {
                // QR HISTORY & FAVORITES
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (qrHistory.isEmpty()) {
                        item {
                            GlassCard {
                                Text("No QR History Yet", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("Generated QR codes are saved locally here so you can favorite or regenerate them anytime.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                    } else {
                        items(qrHistory, key = { it.id }) { entry ->
                            GlassCard(
                                contentPadding = PaddingValues(12.dp),
                                onClick = {
                                    payloadType = QrPayloadType.TEXT
                                    fields["text"] = entry.payload
                                    errorCorrection = QrErrorCorrection.fromName(entry.errorCorrection)
                                    cornerStyle = QrCornerStyle.fromName(entry.cornerStyle)
                                    selectedTab = 0
                                    generateNow(saveHistory = false)
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.qrType, style = MaterialTheme.typography.labelMedium, color = colors.highlight)
                                        Text(
                                            entry.payload,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = colors.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { viewModel.setQrFavorite(entry.id, !entry.isFavorite) }) {
                                        Icon(
                                            if (entry.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = "Favorite QR",
                                            tint = if (entry.isFavorite) Color(0xFFF59E0B) else colors.textSecondary
                                        )
                                    }
                                    IconButton(onClick = { viewModel.deleteQrHistory(entry.id) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete QR history", tint = colors.error)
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

@Composable
private fun QrField(label: String, value: String, singleLine: Boolean = true, onValueChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = singleLine,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun ColorDot(color: Color, selected: Boolean, onClick: () -> Unit) {
    val colors = LocalAuroxColors.current
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 3.dp else 1.dp,
                color = if (selected) colors.highlight else colors.glassBorder,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}
