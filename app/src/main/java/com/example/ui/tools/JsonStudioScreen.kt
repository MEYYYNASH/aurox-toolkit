package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.JsonTreeNode
import com.example.engine.TextAndDevEngine
import com.example.ui.components.AuroxPrimaryButton
import com.example.ui.components.AuroxStatusPill
import com.example.ui.components.AuroxToolTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.AuroxViewModel

@Composable
fun JsonStudioScreen(
    viewModel: AuroxViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val colors = LocalAuroxColors.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Formatter/Validator, 1=Tree Viewer
    var jsonInput by remember {
        mutableStateOf(
            """{"app":"AUROX","version":"1.0.0","offline":true,"modules":["Image","PDF","QR","Text","Dev"]}"""
        )
    }
    var indentSpaces by remember { mutableIntStateOf(2) }
    val validationResult = remember(jsonInput) { TextAndDevEngine.buildJsonTree(jsonInput) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
    ) {
        AuroxToolTopBar(
            title = "JSON Studio",
            subtitle = "Format, Beautify, Minify, Validate & Tree Viewer",
            onBack = onBack,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = colors.bgSecondary,
            contentColor = colors.accentSecondary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Format & Validate") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Tree Explorer") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (validationResult.isSuccess) {
                        AuroxStatusPill("Valid JSON", colors.success)
                    } else {
                        AuroxStatusPill("Invalid JSON", colors.error)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(2, 4).forEach { sp ->
                            FilterChip(
                                selected = indentSpaces == sp,
                                onClick = { indentSpaces = sp },
                                label = { Text("$sp spaces") }
                            )
                        }
                    }
                }
            }

            if (selectedTab == 0) {
                item {
                    GlassCard {
                        OutlinedTextField(
                            value = jsonInput,
                            onValueChange = { jsonInput = it },
                            textStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 13.sp, color = colors.textPrimary),
                            label = { Text("JSON Input / Output") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                                .testTag("json_input_field")
                        )
                        if (validationResult.isFailure) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                validationResult.exceptionOrNull()?.message ?: "Syntax error",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.error
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            AuroxPrimaryButton(
                                text = "Beautify",
                                icon = Icons.Rounded.AutoFixHigh,
                                modifier = Modifier.weight(1f),
                                testTagName = "json_beautify_button",
                                onClick = {
                                    val res = TextAndDevEngine.formatJson(jsonInput, indentSpaces)
                                    if (res.isSuccess) {
                                        jsonInput = res.getOrThrow()
                                        viewModel.logToolActivity("json_tools", "JSON Studio", "DEV", "Formatted JSON ($indentSpaces spaces)")
                                    } else {
                                        viewModel.postNotification("JSON Error", res.exceptionOrNull()?.message ?: "Invalid JSON", true)
                                    }
                                }
                            )
                            OutlinedButton(
                                onClick = {
                                    val res = TextAndDevEngine.minifyJson(jsonInput)
                                    if (res.isSuccess) {
                                        jsonInput = res.getOrThrow()
                                        viewModel.logToolActivity("json_tools", "JSON Studio", "DEV", "Minified JSON")
                                    } else {
                                        viewModel.postNotification("JSON Error", res.exceptionOrNull()?.message ?: "Invalid JSON", true)
                                    }
                                },
                                modifier = Modifier.weight(1f).height(50.dp)
                            ) {
                                Icon(Icons.Rounded.Compress, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Minify")
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(jsonInput))
                                    viewModel.postNotification("Copied", "JSON copied to clipboard.")
                                },
                                modifier = Modifier.height(50.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy JSON")
                            }
                        }
                    }
                }
            } else {
                item {
                    GlassCard {
                        val root = validationResult.getOrNull()
                        if (root == null) {
                            Text(
                                "Fix JSON syntax errors in the Format tab to inspect the collapsible tree.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.error
                            )
                        } else {
                            JsonTreeRow(node = root, depth = 0)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JsonTreeRow(node: JsonTreeNode, depth: Int) {
    val colors = LocalAuroxColors.current
    var expanded by remember(node) { mutableStateOf(depth < 2) }
    val hasChildren = node.children.isNotEmpty()

    Column(modifier = Modifier.fillMaxWidth().padding(start = (depth * 14).dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = hasChildren) { expanded = !expanded }
                .padding(vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasChildren) {
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandMore else Icons.Rounded.ExpandLess,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    tint = colors.highlight,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                Spacer(Modifier.width(18.dp))
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = node.key,
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 13.sp),
                color = colors.accentSecondary
            )
            Text(
                text = " : ",
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 13.sp),
                color = colors.textSecondary
            )
            Text(
                text = node.valuePreview,
                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 13.sp),
                color = when (node.typeLabel) {
                    "String" -> colors.success
                    "Number" -> colors.warning
                    "Boolean" -> colors.accentPrimary
                    else -> colors.textPrimary
                }
            )
        }
        if (expanded && hasChildren) {
            node.children.forEach { child ->
                JsonTreeRow(node = child, depth = depth + 1)
            }
        }
    }
}
