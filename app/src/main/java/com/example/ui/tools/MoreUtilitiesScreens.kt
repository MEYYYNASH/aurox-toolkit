package com.example.ui.tools

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AuroxRepository
import com.example.engine.ArchiveEngine
import com.example.engine.RgbColor
import com.example.engine.TextAndDevEngine
import com.example.engine.ZipEntryInfo
import com.example.ui.components.AuroxPrimaryButton
import com.example.ui.components.AuroxStatusPill
import com.example.ui.components.AuroxToolTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAuroxColors
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.AuroxViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale

@Composable
fun ColorLabScreen(
    viewModel: AuroxViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val colors = LocalAuroxColors.current

    var r by remember { mutableIntStateOf(99) }
    var g by remember { mutableIntStateOf(102) }
    var b by remember { mutableIntStateOf(241) }
    var hexInput by remember { mutableStateOf("#6366F1") }
    var harmony by remember { mutableStateOf("Complementary") }

    val rgb = RgbColor(r, g, b)
    val hsl = remember(r, g, b) { TextAndDevEngine.rgbToHsl(rgb) }
    val hex = remember(r, g, b) { TextAndDevEngine.rgbToHex(rgb) }
    val previewColor = Color(r, g, b)
    val palette = remember(r, g, b, harmony) { TextAndDevEngine.generatePalette(rgb, harmony) }

    Column(modifier = Modifier.fillMaxSize().background(colors.bgPrimary)) {
        AuroxToolTopBar(
            title = "Color & Palette Lab",
            subtitle = "HEX, RGB, HSL Converter & Harmony Generator",
            onBack = onBack,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(previewColor)
                            .border(1.dp, colors.glassBorder, RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        val lum = (0.299 * r + 0.587 * g + 0.114 * b)
                        Text(
                            hex,
                            style = MaterialTheme.typography.headlineMedium,
                            color = if (lum > 150) Color.Black else Color.White
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { v ->
                            hexInput = v
                            TextAndDevEngine.hexToRgb(v).getOrNull()?.let { parsed ->
                                r = parsed.r; g = parsed.g; b = parsed.b
                            }
                        },
                        label = { Text("HEX Code") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Red: $r", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    Slider(value = r.toFloat(), onValueChange = { r = it.toInt(); hexInput = TextAndDevEngine.rgbToHex(RgbColor(r, g, b)) }, valueRange = 0f..255f)
                    Text("Green: $g", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    Slider(value = g.toFloat(), onValueChange = { g = it.toInt(); hexInput = TextAndDevEngine.rgbToHex(RgbColor(r, g, b)) }, valueRange = 0f..255f)
                    Text("Blue: $b", style = MaterialTheme.typography.labelMedium, color = colors.textPrimary)
                    Slider(value = b.toFloat(), onValueChange = { b = it.toInt(); hexInput = TextAndDevEngine.rgbToHex(RgbColor(r, g, b)) }, valueRange = 0f..255f)

                    Spacer(Modifier.height(8.dp))
                    val rgbStr = "rgb($r, $g, $b)"
                    val hslStr = String.format(Locale.US, "hsl(%.0f°, %.0f%%, %.0f%%)", hsl.h, hsl.s, hsl.l)
                    listOf("HEX" to hex, "RGB" to rgbStr, "HSL" to hslStr).forEach { (k, v) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(k, style = MaterialTheme.typography.labelMedium, color = colors.highlight, modifier = Modifier.width(48.dp))
                            Text(v, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 13.sp), color = colors.textPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = {
                                clipboard.setText(AnnotatedString(v))
                                viewModel.postNotification("Copied", "$v copied.")
                            }) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy $k") }
                        }
                    }
                }
            }

            item {
                GlassCard {
                    Text("Color Palette Generator", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Complementary", "Analogous", "Triadic", "Shades").forEach { h ->
                            FilterChip(selected = harmony == h, onClick = { harmony = h }, label = { Text(h) })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    palette.forEach { (label, swatch) ->
                        val swHex = TextAndDevEngine.rgbToHex(swatch)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.bgSecondary)
                                .clickable {
                                    clipboard.setText(AnnotatedString(swHex))
                                    viewModel.postNotification("Swatch Copied", "$label ($swHex) copied.")
                                }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(swatch.r, swatch.g, swatch.b))
                                    .border(1.dp, colors.glassBorder, RoundedCornerShape(10.dp))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(label, style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                                Text(swHex, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp), color = colors.textSecondary)
                            }
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy hex", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CalculatorSuiteScreen(
    viewModel: AuroxViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val colors = LocalAuroxColors.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Scientific Calc, 1=Percentage, 2=Unit Converter

    // Calc state
    var expr by remember { mutableStateOf("") }
    var resultText by remember { mutableStateOf("0") }
    var degreesMode by remember { mutableStateOf(true) }

    // Percentage state
    var pctX by remember { mutableStateOf("25") }
    var pctY by remember { mutableStateOf("400") }

    // Unit converter state
    var unitCat by remember { mutableStateOf(TextAndDevEngine.UnitCategory.LENGTH) }
    var unitFrom by remember { mutableStateOf(unitCat.units.first()) }
    var unitTo by remember { mutableStateOf(unitCat.units[1]) }
    var unitVal by remember { mutableStateOf("100") }

    Column(modifier = Modifier.fillMaxSize().background(colors.bgPrimary)) {
        AuroxToolTopBar(
            title = "Calculator Suite",
            subtitle = "Standard, Scientific, Percentage & Unit Converter",
            onBack = onBack,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = colors.bgSecondary,
            contentColor = colors.accentSecondary
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Scientific") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Percentage") })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Units") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    item {
                        GlassCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = degreesMode,
                                    onClick = { degreesMode = !degreesMode },
                                    label = { Text(if (degreesMode) "DEG" else "RAD") }
                                )
                                Text(
                                    text = expr.ifBlank { "Enter expression" },
                                    style = TextStyle(fontFamily = MonoFontFamily, fontSize = 16.sp),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = resultText,
                                style = MaterialTheme.typography.displayMedium.copy(fontFamily = MonoFontFamily),
                                color = colors.textPrimary,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    item {
                        val rows = listOf(
                            listOf("sin(", "cos(", "tan(", "sqrt("),
                            listOf("log(", "ln(", "(", ")"),
                            listOf("π", "^", "%", "C"),
                            listOf("7", "8", "9", "÷"),
                            listOf("4", "5", "6", "×"),
                            listOf("1", "2", "3", "−"),
                            listOf("0", ".", "⌫", "+")
                        )
                        GlassCard(contentPadding = PaddingValues(10.dp)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                rows.forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        row.forEach { key ->
                                            val isOp = key in setOf("÷", "×", "−", "+", "C", "⌫")
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(50.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(
                                                        if (key == "C") colors.error.copy(alpha = 0.22f)
                                                        else if (isOp) colors.accentPrimary.copy(alpha = 0.22f)
                                                        else colors.bgSecondary
                                                    )
                                                    .clickable {
                                                        when (key) {
                                                            "C" -> { expr = ""; resultText = "0" }
                                                            "⌫" -> if (expr.isNotEmpty()) expr = expr.dropLast(1)
                                                            else -> expr += key
                                                        }
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    key,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = if (key == "C") colors.error else colors.textPrimary
                                                )
                                            }
                                        }
                                    }
                                }
                                AuroxPrimaryButton(
                                    text = "=",
                                    modifier = Modifier.fillMaxWidth(),
                                    testTagName = "calculator_equals_button",
                                    onClick = {
                                        val res = TextAndDevEngine.evaluateExpression(expr, degreesMode)
                                        resultText = if (res.isSuccess) {
                                            val v = res.getOrThrow()
                                            if (v == v.toLong().toDouble()) v.toLong().toString()
                                            else String.format(Locale.US, "%.8f", v).trimEnd('0').trimEnd('.')
                                        } else {
                                            res.exceptionOrNull()?.message ?: "Error"
                                        }
                                    }
                                )
                            }
                        }
                    }
                }

                1 -> {
                    item {
                        val x = pctX.toDoubleOrNull() ?: 0.0
                        val y = pctY.toDoubleOrNull() ?: 0.0
                        val xOfY = (x / 100.0) * y
                        val xIsPctOfY = if (y != 0.0) (x / y) * 100.0 else 0.0
                        val pctChange = if (x != 0.0) ((y - x) / x) * 100.0 else 0.0
                        GlassCard {
                            Text("Percentage Calculator", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedTextField(
                                    value = pctX,
                                    onValueChange = { pctX = it },
                                    label = { Text("Value X") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = pctY,
                                    onValueChange = { pctY = it },
                                    label = { Text("Value Y") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(Modifier.height(14.dp))
                            PctRow("$x% of $y", String.format(Locale.US, "%.4f", xOfY).trimEnd('0').trimEnd('.'))
                            PctRow("$x is what % of $y", String.format(Locale.US, "%.2f%%", xIsPctOfY))
                            PctRow("% change from $x → $y", String.format(Locale.US, "%+.2f%%", pctChange))
                        }
                    }
                }

                else -> {
                    item {
                        GlassCard {
                            Text("Unit Converter", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextAndDevEngine.UnitCategory.entries.forEach { cat ->
                                    FilterChip(
                                        selected = unitCat == cat,
                                        onClick = {
                                            unitCat = cat
                                            unitFrom = cat.units.first()
                                            unitTo = cat.units.getOrElse(1) { cat.units.first() }
                                        },
                                        label = { Text(cat.label) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = unitVal,
                                onValueChange = { unitVal = it },
                                label = { Text("Input Value") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(10.dp))
                            Text("From", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                unitCat.units.forEach { u ->
                                    FilterChip(selected = unitFrom == u, onClick = { unitFrom = u }, label = { Text(u) })
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text("To", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                unitCat.units.forEach { u ->
                                    FilterChip(selected = unitTo == u, onClick = { unitTo = u }, label = { Text(u) })
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            val converted = unitVal.toDoubleOrNull()?.let {
                                TextAndDevEngine.convertUnit(it, unitCat, unitFrom, unitTo)
                            }
                            Text(
                                text = converted?.let { String.format(Locale.US, "%.6f %s", it, unitTo).replace(Regex("0+ "), " ").replace(". ", " ") } ?: "Invalid number",
                                style = MaterialTheme.typography.headlineSmall.copy(fontFamily = MonoFontFamily),
                                color = colors.highlight
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PctRow(label: String, value: String) {
    val colors = LocalAuroxColors.current
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = MonoFontFamily), color = colors.highlight)
    }
}

@Composable
fun SecurityLabScreen(
    viewModel: AuroxViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val colors = LocalAuroxColors.current

    var pwLength by remember { mutableIntStateOf(18) }
    var useUpper by remember { mutableStateOf(true) }
    var useLower by remember { mutableStateOf(true) }
    var useDigits by remember { mutableStateOf(true) }
    var useSymbols by remember { mutableStateOf(true) }
    var password by remember { mutableStateOf(TextAndDevEngine.generateRandomString(18, true, true, true, true)) }

    var tokenFormat by remember { mutableStateOf("HEX") }
    var token by remember { mutableStateOf(TextAndDevEngine.generateRandomToken(24, "HEX")) }

    var hashInput by remember { mutableStateOf("") }
    var encodeInput by remember { mutableStateOf("") }
    var encodeOutput by remember { mutableStateOf("") }

    val entropy = remember(password) { TextAndDevEngine.passwordEntropyBits(password) }
    val strengthLabel = when {
        entropy >= 90 -> "Very Strong (${entropy.toInt()} bits)"
        entropy >= 65 -> "Strong (${entropy.toInt()} bits)"
        entropy >= 45 -> "Moderate (${entropy.toInt()} bits)"
        else -> "Weak (${entropy.toInt()} bits)"
    }
    val strengthColor = when {
        entropy >= 65 -> colors.success
        entropy >= 45 -> colors.warning
        else -> colors.error
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.bgPrimary)) {
        AuroxToolTopBar(
            title = "Security & Hash Lab",
            subtitle = "Passwords, Tokens, SHA-256 Digests & Text Encoding",
            onBack = onBack,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                GlassCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Password Generator", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        AuroxStatusPill(strengthLabel, strengthColor)
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.bgSecondary)
                            .padding(14.dp)
                    ) {
                        Text(password, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 15.sp), color = colors.textPrimary)
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { (entropy / 120.0).toFloat().coerceIn(0.05f, 1f) },
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                        color = strengthColor
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("Length: $pwLength characters", style = MaterialTheme.typography.labelLarge, color = colors.textPrimary)
                    Slider(value = pwLength.toFloat(), onValueChange = {
                        pwLength = it.toInt()
                        password = TextAndDevEngine.generateRandomString(pwLength, useUpper, useLower, useDigits, useSymbols)
                    }, valueRange = 8f..64f)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        ToggleCheck("A-Z", useUpper) { useUpper = it }
                        ToggleCheck("a-z", useLower) { useLower = it }
                        ToggleCheck("0-9", useDigits) { useDigits = it }
                        ToggleCheck("#!@", useSymbols) { useSymbols = it }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AuroxPrimaryButton(
                            text = "Generate",
                            icon = Icons.Rounded.Refresh,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                password = TextAndDevEngine.generateRandomString(pwLength, useUpper, useLower, useDigits, useSymbols)
                                viewModel.logToolActivity("security_tools", "Password Generator", "MORE", "Generated $pwLength-char password")
                            }
                        )
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(password))
                                viewModel.postNotification("Copied", "Password copied to clipboard.")
                            },
                            modifier = Modifier.height(50.dp)
                        ) { Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy password") }
                    }
                }
            }

            item {
                GlassCard {
                    Text("Random Token Generator", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("HEX", "BASE64URL", "ALPHANUM").forEach { fmt ->
                            FilterChip(
                                selected = tokenFormat == fmt,
                                onClick = {
                                    tokenFormat = fmt
                                    token = TextAndDevEngine.generateRandomToken(24, fmt)
                                },
                                label = { Text(fmt) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(token, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp), color = colors.accentSecondary)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { token = TextAndDevEngine.generateRandomToken(24, tokenFormat) }) { Text("Regenerate") }
                        OutlinedButton(onClick = {
                            clipboard.setText(AnnotatedString(token))
                            viewModel.postNotification("Copied", "Token copied.")
                        }) { Text("Copy Token") }
                    }
                }
            }

            item {
                GlassCard {
                    Text("SHA-256 Hash Generator", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Text(
                        "Note: SHA-256 is a one-way cryptographic hash digest, and Base64 is a data encoding format. Neither is encryption.",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = hashInput,
                        onValueChange = { hashInput = it },
                        label = { Text("Text to Hash (SHA-256)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (hashInput.isNotEmpty()) {
                        val sha = remember(hashInput) { TextAndDevEngine.computeHash(hashInput, "SHA-256") }
                        Spacer(Modifier.height(8.dp))
                        Text(sha, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp), color = colors.highlight)
                        OutlinedButton(onClick = {
                            clipboard.setText(AnnotatedString(sha))
                            viewModel.postNotification("Copied", "SHA-256 hash copied.")
                        }) { Text("Copy SHA-256") }
                    }
                }
            }

            item {
                GlassCard {
                    Text("Text Encoding & Decoding (Base64)", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = encodeInput,
                        onValueChange = { encodeInput = it },
                        label = { Text("Input") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { encodeOutput = TextAndDevEngine.encodeBase64(encodeInput) }) { Text("Encode Base64") }
                        OutlinedButton(onClick = {
                            encodeOutput = TextAndDevEngine.decodeBase64(encodeInput).getOrElse { "Error: ${it.message}" }
                        }) { Text("Decode Base64") }
                    }
                    if (encodeOutput.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(encodeOutput, style = TextStyle(fontFamily = MonoFontFamily, fontSize = 12.sp), color = colors.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun ToggleCheck(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun ArchiveStudioScreen(
    viewModel: AuroxViewModel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colors = LocalAuroxColors.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0=Create ZIP, 1=Inspect & Extract ZIP
    val selectedUris = remember { mutableStateListOf<Uri>() }
    var archiveName by remember { mutableStateOf("aurox_bundle.zip") }
    var createdZip by remember { mutableStateOf<File?>(null) }

    var inspectZipUri by remember { mutableStateOf<Uri?>(null) }
    var zipEntries by remember { mutableStateOf<List<ZipEntryInfo>>(emptyList()) }
    var extractedCount by remember { mutableIntStateOf(0) }
    var isWorking by remember { mutableStateOf(false) }

    var pendingExportFile by remember { mutableStateOf<File?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        val src = pendingExportFile
        if (uri != null && src != null) viewModel.exportFileToUri(src.absolutePath, uri)
        pendingExportFile = null
    }

    val pickFilesToZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris.clear()
            selectedUris.addAll(uris)
        }
    }

    val pickZipToInspect = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            inspectZipUri = uri
            extractedCount = 0
            scope.launch {
                isWorking = true
                val res = ArchiveEngine.inspectZip(context, uri)
                if (res.isSuccess) zipEntries = res.getOrThrow()
                else viewModel.postNotification("ZIP Error", res.exceptionOrNull()?.message ?: "Invalid ZIP", true)
                isWorking = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.bgPrimary)) {
        AuroxToolTopBar(
            title = "ZIP Archive Studio",
            subtitle = "Create, Inspect & Safely Extract ZIP Archives",
            onBack = onBack,
            isFavorite = isFavorite,
            onToggleFavorite = onToggleFavorite
        )

        TabRow(selectedTabIndex = selectedTab, containerColor = colors.bgSecondary, contentColor = colors.accentSecondary) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Create ZIP") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Preview & Extract") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (selectedTab == 0) {
                item {
                    GlassCard {
                        Text("Create ZIP Archive", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = archiveName,
                            onValueChange = { archiveName = it },
                            label = { Text("Archive Filename") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { pickFilesToZip.launch(arrayOf("*/*")) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Select Files (${selectedUris.size})") }
                            AuroxPrimaryButton(
                                text = if (isWorking) "Zipping..." else "Create ZIP",
                                icon = Icons.Rounded.FolderZip,
                                enabled = selectedUris.isNotEmpty() && !isWorking,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    scope.launch {
                                        isWorking = true
                                        val res = ArchiveEngine.createZipFromUris(
                                            context = context,
                                            uris = selectedUris.toList(),
                                            archiveName = archiveName,
                                            outputDir = viewModel.repository.exportCacheDir
                                        )
                                        if (res.isSuccess) {
                                            val z = res.getOrThrow()
                                            createdZip = z
                                            viewModel.saveOutputToVault(
                                                z, z.name, "application/zip",
                                                "archive_tools", "ZIP Studio", "ARCHIVE",
                                                "Created ${z.name} (${selectedUris.size} files)"
                                            )
                                        } else {
                                            viewModel.postNotification("ZIP Error", res.exceptionOrNull()?.message ?: "Failed", true)
                                        }
                                        isWorking = false
                                    }
                                }
                            )
                        }
                        createdZip?.let { zip ->
                            Spacer(Modifier.height(12.dp))
                            Text("Created ${zip.name} • ${AuroxRepository.formatBytes(zip.length())}", style = MaterialTheme.typography.bodySmall, color = colors.success)
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AuroxPrimaryButton(
                                    text = "Export ZIP",
                                    icon = Icons.Rounded.Download,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        pendingExportFile = zip
                                        exportLauncher.launch(zip.name)
                                    }
                                )
                                OutlinedButton(
                                    onClick = {
                                        val intent = viewModel.buildShareIntent(zip, "application/zip")
                                        context.startActivity(Intent.createChooser(intent, "Share ZIP"))
                                    },
                                    modifier = Modifier.height(50.dp)
                                ) { Icon(Icons.Rounded.Share, contentDescription = "Share ZIP") }
                            }
                        }
                    }
                }
            } else {
                item {
                    GlassCard {
                        Text("Inspect & Extract ZIP", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                        Text("Includes Zip-Slip path traversal protection and extracts directly into your AUROX Vault.", style = MaterialTheme.typography.bodySmall, color = colors.textSecondary)
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { pickZipToInspect.launch(arrayOf("application/zip", "application/x-zip-compressed", "*/*")) },
                                modifier = Modifier.weight(1f)
                            ) { Text("Select ZIP File") }
                            AuroxPrimaryButton(
                                text = "Extract to Vault",
                                icon = Icons.Rounded.Unarchive,
                                enabled = inspectZipUri != null && !isWorking,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    val uri = inspectZipUri ?: return@AuroxPrimaryButton
                                    scope.launch {
                                        isWorking = true
                                        val tmpExtract = File(viewModel.repository.exportCacheDir, "unzip_${System.currentTimeMillis()}")
                                        val res = ArchiveEngine.extractZipSafely(context, uri, tmpExtract)
                                        if (res.isSuccess) {
                                            val out = res.getOrThrow()
                                            out.extractedFiles.forEach { file ->
                                                viewModel.repository.saveGeneratedFileToVault(file, file.name, "application/octet-stream")
                                            }
                                            extractedCount = out.extractedFiles.size
                                            viewModel.refreshStorage()
                                            viewModel.logToolActivity("archive_tools", "ZIP Extractor", "ARCHIVE", "Extracted $extractedCount file(s) to Vault")
                                            viewModel.postNotification("Extracted", "Extracted $extractedCount file(s) to File Manager.")
                                        } else {
                                            viewModel.postNotification("Extract Failed", res.exceptionOrNull()?.message ?: "Error", true)
                                        }
                                        isWorking = false
                                    }
                                }
                            )
                        }
                        if (extractedCount > 0) {
                            Spacer(Modifier.height(8.dp))
                            AuroxStatusPill("Extracted $extractedCount files to Vault", colors.success)
                        }
                    }
                }
                if (zipEntries.isNotEmpty()) {
                    item {
                        GlassCard {
                            Text("Archive Contents (${zipEntries.size} entries)", style = MaterialTheme.typography.titleSmall, color = colors.textPrimary)
                            Spacer(Modifier.height(8.dp))
                            zipEntries.forEach { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        entry.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (entry.isDirectory) "DIR" else AuroxRepository.formatBytes(entry.uncompressedSize),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = colors.highlight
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
