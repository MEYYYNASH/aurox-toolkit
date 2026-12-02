package com.example.ui.tools

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FindReplace
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.DiffLineType
import com.example.engine.TextAndDevEngine
import com.example.ui.components.AuroxPrimaryButton
import com.example.ui.components.AuroxStatusPill
import com.example.ui.components.AuroxToolTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.AuroxViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun TextToolkitScreen(
    viewModel: AuroxViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val colors = LocalAuroxColors.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Editor & 19 Tools, 1=Text Compare Diff
    var text by remember { mutableStateOf("") }
    val undoStack = remember { mutableStateListOf<String>() }
    val redoStack = remember { mutableStateListOf<String>() }

    // Find & replace
    var findQuery by remember { mutableStateOf("") }
    var replaceWith by remember { mutableStateOf("") }
    var ignoreCase by remember { mutableStateOf(true) }
    var useRegex by remember { mutableStateOf(false) }

    // Diff compare
    var leftText by remember { mutableStateOf("AUROX v1.0\nFast offline utilities\nLocal privacy") }
    var rightText by remember { mutableStateOf("AUROX v1.1\nFast offline utilities\nLocal privacy\nGitHub Release Updater") }

    var pendingTxtFile by remember { mutableStateOf<File?>(null) }
    val exportTxt = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        val f = pendingTxtFile
        if (uri != null && f != null) viewModel.exportFileToUri(f.absolutePath, uri)
        pendingTxtFile = null
    }

    fun applyTransform(label: String, newText: String) {
        if (newText == text) return
        undoStack.add(text)
        if (undoStack.size > 40) undoStack.removeAt(0)
        redoStack.clear()
        text = newText
        viewModel.logToolActivity("text_toolkit", "Text Toolkit", "TEXT", "Applied $label")
    }

    val stats = remember(text) { TextAndDevEngine.analyzeText(text) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
    ) {
        AuroxToolTopBar(
            title = "Text Toolkit",
            subtitle = "20 Fast Offline Text & Diff Utilities",
            onBack = onBack,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = colors.bgSecondary,
            contentColor = colors.accentSecondary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Text Editor & Tools") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Text Comparison") })
        }

        if (selectedTab == 0) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Counter Bar
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AuroxStatusPill("${stats.words} words", colors.accentPrimary)
                        AuroxStatusPill("${stats.characters} chars", colors.accentSecondary)
                        AuroxStatusPill("${stats.charactersNoSpaces} no-space", colors.highlight)
                        AuroxStatusPill("${stats.lines} lines", colors.success)
                    }
                }

                // Editor Card
                item {
                    GlassCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Workspace", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Row {
                                IconButton(
                                    enabled = undoStack.isNotEmpty(),
                                    onClick = {
                                        if (undoStack.isNotEmpty()) {
                                            redoStack.add(text)
                                            text = undoStack.removeAt(undoStack.lastIndex)
                                        }
                                    }
                                ) { Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo") }
                                IconButton(
                                    enabled = redoStack.isNotEmpty(),
                                    onClick = {
                                        if (redoStack.isNotEmpty()) {
                                            undoStack.add(text)
                                            text = redoStack.removeAt(redoStack.lastIndex)
                                        }
                                    }
                                ) { Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo") }
                                IconButton(onClick = {
                                    clipboard.getText()?.text?.let { applyTransform("Paste", it) }
                                }) { Icon(Icons.Rounded.ContentPaste, contentDescription = "Paste") }
                                IconButton(onClick = {
                                    clipboard.setText(AnnotatedString(text))
                                    viewModel.postNotification("Copied", "Text copied to clipboard.")
                                }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy") }
                                IconButton(onClick = { applyTransform("Clear", "") }) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear", tint = colors.error)
                                }
                            }
                        }

                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            placeholder = { Text("Type or paste your text here...") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .testTag("text_toolkit_editor")
                        )

                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = {
                                    applyTransform("Random Text", TextAndDevEngine.generateRandomText(2))
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Random Text") }
                            AuroxPrimaryButton(
                                text = "Download TXT",
                                icon = Icons.Rounded.Download,
                                enabled = text.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                                testTagName = "download_txt_button",
                                onClick = {
                                    scope.launch(Dispatchers.IO) {
                                        val f = File(viewModel.repository.exportCacheDir, "aurox_text_${System.currentTimeMillis()}.txt")
                                        f.writeText(text)
                                        withContext(Dispatchers.Main) {
                                            viewModel.saveOutputToVault(
                                                f, f.name, "text/plain",
                                                "text_toolkit", "Text Toolkit", "TEXT",
                                                "Exported ${stats.words} words to ${f.name}"
                                            )
                                            pendingTxtFile = f
                                            exportTxt.launch(f.name)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                // Case & Formatting Chips
                item {
                    GlassCard {
                        Text("Case & Cleaning Transforms", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        val transforms: List<Pair<String, () -> Unit>> = listOf(
                            "UPPERCASE" to { applyTransform("Uppercase", TextAndDevEngine.toUppercase(text)) },
                            "lowercase" to { applyTransform("Lowercase", TextAndDevEngine.toLowercase(text)) },
                            "Title Case" to { applyTransform("Title Case", TextAndDevEngine.toTitleCase(text)) },
                            "Sentence case" to { applyTransform("Sentence Case", TextAndDevEngine.toSentenceCase(text)) },
                            "Dedupe Lines" to { applyTransform("Remove Duplicate Lines", TextAndDevEngine.removeDuplicateLines(text)) },
                            "Trim Spaces" to { applyTransform("Remove Extra Spaces", TextAndDevEngine.removeExtraSpaces(text)) },
                            "Remove Empty Lines" to { applyTransform("Remove Empty Lines", TextAndDevEngine.removeEmptyLines(text)) },
                            "Sort A → Z" to { applyTransform("Sort A-Z", TextAndDevEngine.sortLines(text, false)) },
                            "Sort Z → A" to { applyTransform("Sort Z-A", TextAndDevEngine.sortLines(text, true)) },
                            "Reverse Text" to { applyTransform("Reverse Text", TextAndDevEngine.reverseText(text)) },
                            "Text Cleaner" to { applyTransform("Text Cleaner", TextAndDevEngine.cleanText(text)) }
                        )
                        FlowChipGrid(transforms)
                    }
                }

                // Encoding Transforms
                item {
                    GlassCard {
                        Text("Base64 & URL Encoding", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Text("Standard data encoding utilities (not encryption).", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Spacer(Modifier.height(8.dp))
                        val encodings: List<Pair<String, () -> Unit>> = listOf(
                            "Text → Base64" to { applyTransform("Base64 Encode", TextAndDevEngine.encodeBase64(text)) },
                            "Base64 → Text" to {
                                val res = TextAndDevEngine.decodeBase64(text)
                                if (res.isSuccess) applyTransform("Base64 Decode", res.getOrThrow())
                                else viewModel.postNotification("Base64 Error", res.exceptionOrNull()?.message ?: "Invalid Base64", true)
                            },
                            "URL Encode" to { applyTransform("URL Encode", TextAndDevEngine.encodeUrl(text)) },
                            "URL Decode" to {
                                val res = TextAndDevEngine.decodeUrl(text)
                                if (res.isSuccess) applyTransform("URL Decode", res.getOrThrow())
                                else viewModel.postNotification("URL Error", res.exceptionOrNull()?.message ?: "Invalid URL encoding", true)
                            }
                        )
                        FlowChipGrid(encodings)
                    }
                }

                // Find & Replace
                item {
                    GlassCard {
                        Text("Find & Replace", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = findQuery,
                                onValueChange = { findQuery = it },
                                label = { Text("Find") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = replaceWith,
                                onValueChange = { replaceWith = it },
                                label = { Text("Replace") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            FilterChip(selected = ignoreCase, onClick = { ignoreCase = !ignoreCase }, label = { Text("Ignore Case") })
                            FilterChip(selected = useRegex, onClick = { useRegex = !useRegex }, label = { Text("Regex") })
                            Spacer(Modifier.weight(1f))
                            AuroxPrimaryButton(
                                text = "Replace All",
                                icon = Icons.Rounded.FindReplace,
                                enabled = findQuery.isNotEmpty(),
                                onClick = {
                                    val res = TextAndDevEngine.findAndReplace(text, findQuery, replaceWith, ignoreCase, useRegex)
                                    if (res.isSuccess) applyTransform("Find & Replace", res.getOrThrow())
                                    else viewModel.postNotification("Regex Error", res.exceptionOrNull()?.message ?: "Invalid pattern", true)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            // TEXT COMPARISON DIFF TAB
            val diffLines = remember(leftText, rightText) { TextAndDevEngine.compareTexts(leftText, rightText) }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    GlassCard {
                        Text("Original Text", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = leftText,
                            onValueChange = { leftText = it },
                            modifier = Modifier.fillMaxWidth().height(110.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text("Modified Text", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                        Spacer(Modifier.height(6.dp))
                        OutlinedTextField(
                            value = rightText,
                            onValueChange = { rightText = it },
                            modifier = Modifier.fillMaxWidth().height(110.dp)
                        )
                    }
                }
                item {
                    GlassCard {
                        val added = diffLines.count { it.type == DiffLineType.ADDED }
                        val removed = diffLines.count { it.type == DiffLineType.REMOVED }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Diff Result", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Spacer(Modifier.weight(1f))
                            AuroxStatusPill("+$added", colors.success)
                            AuroxStatusPill("-$removed", colors.error)
                        }
                        Spacer(Modifier.height(8.dp))
                        diffLines.forEach { line ->
                            val bg = when (line.type) {
                                DiffLineType.ADDED -> colors.success.copy(alpha = 0.16f)
                                DiffLineType.REMOVED -> colors.error.copy(alpha = 0.16f)
                                DiffLineType.SAME -> Color.Transparent
                            }
                            val prefix = when (line.type) {
                                DiffLineType.ADDED -> "+ "
                                DiffLineType.REMOVED -> "- "
                                DiffLineType.SAME -> "  "
                            }
                            Text(
                                text = "$prefix${line.text}",
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp),
                                color = colors.textPrimary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(bg)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlowChipGrid(actions: List<Pair<String, () -> Unit>>) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        actions.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                pair.forEach { (label, action) ->
                    AssistChip(
                        onClick = action,
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
