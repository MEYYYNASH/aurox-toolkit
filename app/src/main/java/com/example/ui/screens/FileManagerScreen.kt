package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.rememberAsyncImagePainter
import com.example.R
import com.example.data.AuroxRepository
import com.example.data.FileSortOrder
import com.example.data.FolderEntity
import com.example.data.StoredFileEntity
import com.example.engine.PdfToolsEngine
import com.example.ui.components.AuroxConfirmDialog
import com.example.ui.components.AuroxEmptyState
import com.example.ui.components.AuroxIconBadge
import com.example.ui.components.AuroxPrimaryButton
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.viewmodel.AuroxViewModel
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun FileManagerScreen(
    viewModel: AuroxViewModel
) {
    val context = LocalContext.current
    val colors = LocalAuroxColors.current
    val allFiles by viewModel.allFiles.collectAsStateWithLifecycle()
    val allFolders by viewModel.allFolders.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var activeSection by remember { mutableStateOf("ALL") }
    var activeFolder by remember { mutableStateOf<FolderEntity?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOrder by remember(settings.fileSortOrder) { mutableStateOf(settings.fileSortOrder) }

    // Dialog states
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderName by remember { mutableStateOf("") }
    var fileToRename by remember { mutableStateOf<StoredFileEntity?>(null) }
    var renameText by remember { mutableStateOf("") }
    var fileToDelete by remember { mutableStateOf<StoredFileEntity?>(null) }
    var fileToInspect by remember { mutableStateOf<StoredFileEntity?>(null) }
    var fileToPreview by remember { mutableStateOf<StoredFileEntity?>(null) }
    var pendingExportFile by remember { mutableStateOf<StoredFileEntity?>(null) }

    val importDocsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) viewModel.importFiles(uris, activeFolder?.id)
    }

    val importPhotosLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(20)) { uris ->
        if (uris.isNotEmpty()) viewModel.importFiles(uris, activeFolder?.id)
    }

    val exportDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { uri ->
        val src = pendingExportFile
        if (uri != null && src != null) viewModel.exportFileToUri(src.localPath, uri)
        pendingExportFile = null
    }

    val sections = listOf(
        "ALL" to "All Files",
        "RECENT" to "Recent",
        "IMAGE" to "Images",
        "DOCUMENT" to "Documents",
        "PDF" to "PDFs",
        "ARCHIVE" to "Archives",
        "FAVORITES" to "Favorites",
        "FOLDERS" to "Folders"
    )

    val filteredFiles = remember(allFiles, activeSection, activeFolder, searchQuery, sortOrder) {
        val base = when {
            activeFolder != null -> allFiles.filter { it.folderId == activeFolder!!.id }
            activeSection == "RECENT" -> allFiles.sortedByDescending { it.importedAt }.take(20)
            activeSection == "FAVORITES" -> allFiles.filter { it.isFavorite }
            activeSection in setOf("IMAGE", "DOCUMENT", "PDF", "ARCHIVE") -> allFiles.filter { it.category == activeSection }
            else -> allFiles
        }
        val searched = if (searchQuery.isBlank()) base else base.filter {
            it.name.contains(searchQuery, ignoreCase = true) || it.extension.contains(searchQuery, ignoreCase = true)
        }
        when (sortOrder) {
            FileSortOrder.DATE_DESC -> searched.sortedByDescending { it.importedAt }
            FileSortOrder.NAME_ASC -> searched.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
            FileSortOrder.SIZE_DESC -> searched.sortedByDescending { it.sizeBytes }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPrimary),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header & Actions
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = activeFolder?.name ?: "File Manager",
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${allFiles.size} local file(s) • Offline Vault",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (activeFolder != null) {
                            OutlinedButton(onClick = { activeFolder = null }) { Text("All") }
                        }
                        IconButton(
                            onClick = { showNewFolderDialog = true },
                            modifier = Modifier.testTag("create_folder_button")
                        ) {
                            Icon(Icons.Rounded.CreateNewFolder, contentDescription = "Create folder", tint = colors.highlight)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    AuroxPrimaryButton(
                        text = "Import Files",
                        icon = Icons.Rounded.Add,
                        modifier = Modifier.weight(1f),
                        testTagName = "import_files_button",
                        onClick = { importDocsLauncher.launch(arrayOf("*/*")) }
                    )
                    OutlinedButton(
                        onClick = {
                            importPhotosLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        modifier = Modifier.weight(1f).height(50.dp)
                    ) {
                        Icon(Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Import Photos")
                    }
                }
            }
        }

        // Search & Sort
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search vault files...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("file_search_input")
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    sections.forEach { (id, label) ->
                        FilterChip(
                            selected = activeSection == id && activeFolder == null,
                            onClick = {
                                activeFolder = null
                                activeSection = id
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FileSortOrder.entries.forEach { order ->
                        FilterChip(
                            selected = sortOrder == order,
                            onClick = {
                                sortOrder = order
                                viewModel.setFileSortOrder(order)
                            },
                            label = { Text(order.label) }
                        )
                    }
                }
            }
        }

        // Folders View
        if (activeSection == "FOLDERS" && activeFolder == null) {
            if (allFolders.isEmpty()) {
                item {
                    AuroxEmptyState(
                        title = "No Folders Created Yet",
                        message = "Organize your imported documents, converted images, and archives into custom folders.",
                        illustrationRes = R.drawable.img_empty_vault_1796211628937,
                        actionLabel = "Create Folder",
                        onAction = { showNewFolderDialog = true }
                    )
                }
            } else {
                items(allFolders, key = { it.id }) { folder ->
                    val count = allFiles.count { it.folderId == folder.id }
                    GlassCard(
                        contentPadding = PaddingValues(14.dp),
                        onClick = { activeFolder = folder }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            AuroxIconBadge(Icons.Rounded.Folder, colors.accentSecondary, "Folder")
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(folder.name, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                Text("$count item(s)", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                            IconButton(onClick = { viewModel.deleteFolder(folder.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete folder", tint = colors.error)
                            }
                        }
                    }
                }
            }
        } else {
            // Files List
            if (filteredFiles.isEmpty()) {
                item {
                    AuroxEmptyState(
                        title = if (searchQuery.isBlank()) "Your Local Vault is Empty" else "No Matching Files",
                        message = if (searchQuery.isBlank()) {
                            "Import photos, PDFs, or archives—or export outputs from any AUROX tool to keep them stored offline here."
                        } else {
                            "Try clearing your search or switching category filters."
                        },
                        illustrationRes = R.drawable.img_empty_vault_1796211628937,
                        actionLabel = if (searchQuery.isBlank()) "Import Files" else null,
                        onAction = if (searchQuery.isBlank()) {
                            { importDocsLauncher.launch(arrayOf("*/*")) }
                        } else null
                    )
                }
            } else {
                items(filteredFiles, key = { it.id }) { file ->
                    FileVaultRow(
                        file = file,
                        onPreview = { fileToPreview = file },
                        onInfo = { fileToInspect = file },
                        onFavorite = { viewModel.toggleFileFavorite(file) },
                        onRename = {
                            fileToRename = file
                            renameText = file.name
                        },
                        onShare = {
                            val f = File(file.localPath)
                            if (f.exists()) {
                                val intent = viewModel.buildShareIntent(f, file.mimeType)
                                context.startActivity(Intent.createChooser(intent, "Share ${file.name}"))
                            }
                        },
                        onExport = {
                            pendingExportFile = file
                            exportDocLauncher.launch(file.name)
                        },
                        onDelete = { fileToDelete = file }
                    )
                }
            }
        }
    }

    // Create Folder Dialog
    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            containerColor = colors.cardElevated,
            title = { Text("Create Folder", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = newFolderName,
                    onValueChange = { newFolderName = it },
                    label = { Text("Folder Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createFolder(newFolderName)
                    newFolderName = ""
                    showNewFolderDialog = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Rename Dialog
    fileToRename?.let { target ->
        AlertDialog(
            onDismissRequest = { fileToRename = null },
            containerColor = colors.cardElevated,
            title = { Text("Rename File", color = colors.textPrimary) },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    label = { Text("New Filename") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameFile(target, renameText)
                    fileToRename = null
                }) { Text("Rename") }
            },
            dismissButton = {
                TextButton(onClick = { fileToRename = null }) { Text("Cancel") }
            }
        )
    }

    // Delete Confirmation
    fileToDelete?.let { target ->
        AuroxConfirmDialog(
            title = "Delete File?",
            message = "Permanently remove \"${target.name}\" from AUROX local storage?",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = {
                viewModel.deleteFile(target)
                fileToDelete = null
            },
            onDismiss = { fileToDelete = null }
        )
    }

    // File Info Dialog
    fileToInspect?.let { info ->
        val fmt = remember { SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.getDefault()) }
        AlertDialog(
            onDismissRequest = { fileToInspect = null },
            containerColor = colors.cardElevated,
            title = { Text("File Information", color = colors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Name: ${info.name}", style = MaterialTheme.typography.bodySmall, color = colors.textPrimary)
                    Text("Extension: .${info.extension.ifBlank { "none" }}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("Size: ${AuroxRepository.formatBytes(info.sizeBytes)}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("MIME: ${info.mimeType}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("Category: ${info.category}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("Imported: ${fmt.format(Date(info.importedAt))}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                    Text("Modified: ${fmt.format(Date(info.lastModified))}", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                }
            },
            confirmButton = {
                TextButton(onClick = { fileToInspect = null }) { Text("Close") }
            }
        )
    }

    // Image / PDF Preview Dialog
    fileToPreview?.let { previewTarget ->
        var pdfBmp by remember(previewTarget) { mutableStateOf<Bitmap?>(null) }
        LaunchedEffect(previewTarget) {
            if (previewTarget.category == "PDF") {
                val f = File(previewTarget.localPath)
                if (f.exists()) {
                    pdfBmp = PdfToolsEngine.renderPdfPage(context, Uri.fromFile(f), 0, scale = 1.4f).getOrNull()
                }
            }
        }
        AlertDialog(
            onDismissRequest = { fileToPreview = null },
            containerColor = colors.cardElevated,
            title = {
                Text(previewTarget.name, maxLines = 1, overflow = TextOverflow.Ellipsis, color = colors.textPrimary)
            },
            text = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.bgPrimary)
                        .border(1.dp, colors.glassBorder, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    when (previewTarget.category) {
                        "IMAGE" -> Image(
                            painter = rememberAsyncImagePainter(File(previewTarget.localPath)),
                            contentDescription = previewTarget.name,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        "PDF" -> {
                            val b = pdfBmp
                            if (b != null) {
                                Image(bitmap = b.asImageBitmap(), contentDescription = "PDF preview", contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
                            } else {
                                Text("Rendering PDF page 1...", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            }
                        }
                        else -> Text(
                            "Inline preview supports Images & PDFs.\nUse Export or Share to open this ${previewTarget.extension.uppercase()} file.",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { fileToPreview = null }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun FileVaultRow(
    file: StoredFileEntity,
    onPreview: () -> Unit,
    onInfo: () -> Unit,
    onFavorite: () -> Unit,
    onRename: () -> Unit,
    onShare: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = LocalAuroxColors.current
    val (icon, tint) = when (file.category) {
        "IMAGE" -> Icons.Rounded.Image to Color(0xFF06B6D4)
        "PDF" -> Icons.Rounded.PictureAsPdf to Color(0xFFEF4444)
        "ARCHIVE" -> Icons.Rounded.FolderZip to Color(0xFF14B8A6)
        "DOCUMENT" -> Icons.Rounded.Description to Color(0xFF38BDF8)
        else -> Icons.Rounded.InsertDriveFile to colors.accentPrimary
    }

    GlassCard(contentPadding = PaddingValues(12.dp), onClick = onPreview) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            AuroxIconBadge(icon = icon, accentColor = tint, contentDescription = file.category, size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${file.category} • ${AuroxRepository.formatBytes(file.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary
                )
            }
            IconButton(onClick = onFavorite) {
                Icon(
                    if (file.isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                    contentDescription = "Favorite file",
                    tint = if (file.isFavorite) Color(0xFFF59E0B) else colors.textSecondary
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPreview) { Icon(Icons.Rounded.Visibility, contentDescription = "Preview", tint = colors.highlight) }
            IconButton(onClick = onInfo) { Icon(Icons.Rounded.Info, contentDescription = "Info", tint = colors.textSecondary) }
            IconButton(onClick = onRename) { Icon(Icons.Rounded.DriveFileRenameOutline, contentDescription = "Rename", tint = colors.textSecondary) }
            IconButton(onClick = onExport) { Icon(Icons.Rounded.Download, contentDescription = "Export", tint = colors.accentSecondary) }
            IconButton(onClick = onShare) { Icon(Icons.Rounded.Share, contentDescription = "Share", tint = colors.accentPrimary) }
            IconButton(onClick = onDelete) { Icon(Icons.Rounded.Delete, contentDescription = "Delete", tint = colors.error) }
        }
    }
}
