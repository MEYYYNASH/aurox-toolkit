package com.example.ui.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.TextAndDevEngine
import com.example.ui.components.AuroxPrimaryButton
import com.example.ui.components.AuroxToolTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.AuroxViewModel

@Composable
fun DevUtilitiesScreen(
    viewModel: AuroxViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val colors = LocalAuroxColors.current

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Code Formatter", "Encoders", "UUID & Hashes", "Timestamp", "CSV Viewer")

    // Code formatter
    var codeLang by remember { mutableStateOf("HTML") }
    var codeInput by remember { mutableStateOf("<div class=\"card\"><h2>AUROX</h2><p>Fast toolkit</p></div>") }

    // Encoders
    var encInput by remember { mutableStateOf("Hello AUROX 2026") }
    var encOutput by remember { mutableStateOf("") }

    // UUID & Hashes
    var uuidList by remember { mutableStateOf(List(5) { TextAndDevEngine.generateUuid() }) }
    var randomStr by remember { mutableStateOf(TextAndDevEngine.generateRandomString(24, symbols = false)) }
    var hashInput by remember { mutableStateOf("AUROX Toolkit") }

    // Timestamp
    var epochInput by remember { mutableStateOf((System.currentTimeMillis() / 1000L).toString()) }

    // CSV
    var csvInput by remember {
        mutableStateOf("Tool,Category,Offline,Format\nImage Studio,Image,Yes,PNG/JPG/WebP\nPDF Studio,PDF,Yes,PDF\nQR Studio,QR,Yes,PNG/SVG")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bgPrimary)
    ) {
        AuroxToolTopBar(
            title = "Developer Suite",
            subtitle = "HTML/CSS/JS, Hex/Base64/URL, UUID, Hash, Epoch & CSV",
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    // HTML / CSS / JS FORMATTER
                    item {
                        GlassCard {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("HTML", "CSS", "JavaScript").forEach { lang ->
                                    FilterChip(
                                        selected = codeLang == lang,
                                        onClick = {
                                            codeLang = lang
                                            codeInput = when (lang) {
                                                "CSS" -> ".aurox-card{background:#151F30;border-radius:16px;padding:16px;color:#F8FAFC;}"
                                                "JavaScript" -> "function greet(name){const msg=`Welcome to ${'$'}{name}`;return msg;}"
                                                else -> "<section><h1>AUROX</h1><p>Offline Toolkit</p></section>"
                                            }
                                        },
                                        label = { Text(lang) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = codeInput,
                                onValueChange = { codeInput = it },
                                textStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 13.sp, color = colors.textPrimary),
                                modifier = Modifier.fillMaxWidth().height(230.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AuroxPrimaryButton(
                                    text = "Format $codeLang",
                                    icon = Icons.Rounded.AutoFixHigh,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        codeInput = when (codeLang) {
                                            "CSS" -> TextAndDevEngine.formatCss(codeInput)
                                            "JavaScript" -> TextAndDevEngine.formatJavaScript(codeInput)
                                            else -> TextAndDevEngine.formatHtml(codeInput)
                                        }
                                        viewModel.logToolActivity("dev_utilities", "Code Formatter", "DEV", "Formatted $codeLang snippet")
                                    }
                                )
                                OutlinedButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(codeInput))
                                        viewModel.postNotification("Copied", "$codeLang copied to clipboard.")
                                    },
                                    modifier = Modifier.height(50.dp)
                                ) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy") }
                            }
                        }
                    }
                }

                1 -> {
                    // ENCODERS (BASE64, URL, HEX)
                    item {
                        GlassCard {
                            Text("Data Encoding & Decoding", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("Encoders convert text formats (Base64, Hex, URL) and are not cryptographic encryption.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = encInput,
                                onValueChange = { encInput = it },
                                label = { Text("Input") },
                                modifier = Modifier.fillMaxWidth().height(110.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(onClick = { encOutput = TextAndDevEngine.encodeBase64(encInput) }) { Text("Base64 Enc") }
                                OutlinedButton(onClick = {
                                    encOutput = TextAndDevEngine.decodeBase64(encInput).getOrElse { "Error: ${it.message}" }
                                }) { Text("Base64 Dec") }
                                OutlinedButton(onClick = { encOutput = TextAndDevEngine.textToHex(encInput) }) { Text("Text → Hex") }
                                OutlinedButton(onClick = {
                                    encOutput = TextAndDevEngine.hexToText(encInput).getOrElse { "Error: ${it.message}" }
                                }) { Text("Hex → Text") }
                                OutlinedButton(onClick = { encOutput = TextAndDevEngine.encodeUrl(encInput) }) { Text("URL Enc") }
                                OutlinedButton(onClick = {
                                    encOutput = TextAndDevEngine.decodeUrl(encInput).getOrElse { "Error: ${it.message}" }
                                }) { Text("URL Dec") }
                            }
                            if (encOutput.isNotEmpty()) {
                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = encOutput,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Output") },
                                    textStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 13.sp, color = colors.textPrimary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(6.dp))
                                OutlinedButton(onClick = {
                                    clipboard.setText(AnnotatedString(encOutput))
                                    viewModel.postNotification("Copied", "Encoded output copied.")
                                }) { Text("Copy Output") }
                            }
                        }
                    }
                }

                2 -> {
                    // UUID, RANDOM STRING & HASHES
                    item {
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("UUID v4 Generator", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                IconButton(onClick = { uuidList = List(5) { TextAndDevEngine.generateUuid() } }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate UUIDs", tint = colors.highlight)
                                }
                            }
                            uuidList.forEach { uuid ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        uuid,
                                        style = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp),
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(uuid))
                                        viewModel.postNotification("Copied", "UUID copied.")
                                    }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy UUID", tint = colors.textSecondary) }
                                }
                            }
                        }
                    }

                    item {
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Random String", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                IconButton(onClick = { randomStr = TextAndDevEngine.generateRandomString(28) }) {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Regenerate string", tint = colors.highlight)
                                }
                            }
                            Text(
                                randomStr,
                                style = TextStyle(fontFamily = MonoFontFamily, fontSize = 13.sp),
                                color = colors.accentSecondary
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(onClick = {
                                clipboard.setText(AnnotatedString(randomStr))
                                viewModel.postNotification("Copied", "Random string copied.")
                            }) { Text("Copy String") }
                        }
                    }

                    item {
                        GlassCard {
                            Text("Cryptographic Hash Digests", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text("One-way hash digests for integrity checks (hashing is not encryption).", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = hashInput,
                                onValueChange = { hashInput = it },
                                label = { Text("Input Text") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            listOf("SHA-256", "SHA-512", "SHA-1", "MD5").forEach { algo ->
                                val digest = remember(hashInput, algo) { TextAndDevEngine.computeHash(hashInput, algo) }
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(algo, style = MaterialTheme.typography.labelMedium, color = colors.highlight)
                                        Text(
                                            digest,
                                            style = TextStyle(fontFamily = MonoFontFamily, fontSize = 11.sp),
                                            color = colors.textPrimary
                                        )
                                    }
                                    IconButton(onClick = {
                                        clipboard.setText(AnnotatedString(digest))
                                        viewModel.postNotification("Copied", "$algo digest copied.")
                                    }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $algo") }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // TIMESTAMP CONVERTER
                    item {
                        GlassCard {
                            Text("Unix Timestamp Converter", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = epochInput,
                                onValueChange = { epochInput = it.filter { ch -> ch.isDigit() || ch == '-' } },
                                label = { Text("Unix Epoch (seconds or ms)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            OutlinedButton(onClick = { epochInput = (System.currentTimeMillis() / 1000L).toString() }) {
                                Text("Set Current Time (Now)")
                            }
                            Spacer(Modifier.height(10.dp))
                            val parsed = epochInput.toLongOrNull()
                            if (parsed != null) {
                                val (utc, local) = TextAndDevEngine.epochToFormattedDates(parsed)
                                Text("UTC (ISO-8601)", style = MaterialTheme.typography.labelMedium, color = colors.highlight)
                                Text(utc, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 14.sp), color = colors.textPrimary)
                                Spacer(Modifier.height(8.dp))
                                Text("Local Time", style = MaterialTheme.typography.labelMedium, color = colors.accentSecondary)
                                Text(local, style = MaterialTheme.typography.bodyMedium, color = colors.textPrimary)
                            } else {
                                Text("Enter a valid numeric Unix timestamp.", style = MaterialTheme.typography.bodySmall, color = colors.error)
                            }
                        }
                    }
                }

                else -> {
                    // CSV VIEWER
                    item {
                        val rows = remember(csvInput) { TextAndDevEngine.parseCsv(csvInput) }
                        GlassCard {
                            Text("CSV Table Viewer", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = csvInput,
                                onValueChange = { csvInput = it },
                                label = { Text("Paste CSV Data") },
                                textStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp, color = colors.textPrimary),
                                modifier = Modifier.fillMaxWidth().height(130.dp)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("${rows.size} row(s) parsed", style = MaterialTheme.typography.labelMedium, color = colors.highlight)
                            Spacer(Modifier.height(6.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, colors.glassBorder, RoundedCornerShape(10.dp))
                            ) {
                                rows.forEachIndexed { rIdx, row ->
                                    Row(
                                        modifier = Modifier
                                            .background(if (rIdx == 0) colors.accentPrimary.copy(alpha = 0.22f) else if (rIdx % 2 == 0) colors.bgSecondary else colors.cardSurface)
                                            .padding(horizontal = 8.dp, vertical = 6.dp)
                                    ) {
                                        row.forEach { cell ->
                                            Text(
                                                text = cell,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontWeight = if (rIdx == 0) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = colors.textPrimary,
                                                modifier = Modifier.width(120.dp)
                                            )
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
}
