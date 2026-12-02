package com.example.engine

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class TextStats(
    val characters: Int,
    val charactersNoSpaces: Int,
    val words: Int,
    val lines: Int,
    val paragraphs: Int
)

enum class DiffLineType { SAME, ADDED, REMOVED }
data class DiffLine(val type: DiffLineType, val text: String)

data class JsonTreeNode(
    val key: String,
    val typeLabel: String,
    val valuePreview: String,
    val children: List<JsonTreeNode> = emptyList()
)

data class RgbColor(val r: Int, val g: Int, val b: Int)
data class HslColor(val h: Float, val s: Float, val l: Float)

object TextAndDevEngine {

    private val secureRandom = SecureRandom()

    // region Text Utilities (20 tools)
    fun analyzeText(text: String): TextStats {
        val chars = text.length
        val noSpaces = text.count { !it.isWhitespace() }
        val words = if (text.isBlank()) 0 else text.trim().split(Regex("\\s+")).size
        val lines = if (text.isEmpty()) 0 else text.split('\n').size
        val paragraphs = if (text.isBlank()) 0 else text.trim().split(Regex("\\n\\s*\\n")).size
        return TextStats(chars, noSpaces, words, lines, paragraphs)
    }

    fun toUppercase(s: String): String = s.uppercase(Locale.getDefault())
    fun toLowercase(s: String): String = s.lowercase(Locale.getDefault())

    fun toTitleCase(s: String): String {
        val sb = StringBuilder(s.length)
        var capitalizeNext = true
        for (ch in s) {
            if (ch.isWhitespace() || ch == '-' || ch == '_') {
                sb.append(ch)
                capitalizeNext = true
            } else if (capitalizeNext) {
                sb.append(ch.titlecaseChar())
                capitalizeNext = false
            } else {
                sb.append(ch.lowercaseChar())
            }
        }
        return sb.toString()
    }

    fun toSentenceCase(s: String): String {
        val lower = s.lowercase(Locale.getDefault())
        val sb = StringBuilder(lower.length)
        var cap = true
        for (ch in lower) {
            if (cap && ch.isLetter()) {
                sb.append(ch.titlecaseChar())
                cap = false
            } else {
                sb.append(ch)
                if (ch == '.' || ch == '!' || ch == '?' || ch == '\n') cap = true
            }
        }
        return sb.toString()
    }

    fun removeDuplicateLines(s: String): String =
        s.split('\n').distinct().joinToString("\n")

    fun removeExtraSpaces(s: String): String =
        s.split('\n').joinToString("\n") { it.trim().replace(Regex("[ \\t]+"), " ") }

    fun removeEmptyLines(s: String): String =
        s.split('\n').filter { it.isNotBlank() }.joinToString("\n")

    fun findAndReplace(
        text: String,
        find: String,
        replace: String,
        ignoreCase: Boolean = false,
        useRegex: Boolean = false
    ): Result<String> = runCatching {
        if (find.isEmpty()) return@runCatching text
        if (useRegex) {
            val opts = if (ignoreCase) setOf(RegexOption.IGNORE_CASE) else emptySet()
            Regex(find, opts).replace(text, replace)
        } else {
            text.replace(find, replace, ignoreCase = ignoreCase)
        }
    }

    fun reverseText(s: String): String = s.reversed()

    fun sortLines(s: String, descending: Boolean = false): String {
        val lines = s.split('\n')
        val sorted = if (descending) lines.sortedWith(compareByDescending(String.CASE_INSENSITIVE_ORDER) { it })
        else lines.sortedWith(String.CASE_INSENSITIVE_ORDER)
        return sorted.joinToString("\n")
    }

    fun cleanText(s: String): String {
        return s.replace(Regex("<[^>]*>"), "")
            .replace(Regex("[\\p{Cntrl}&&[^\n\t]]"), "")
            .split('\n')
            .map { it.trim().replace(Regex("[ \\t]+"), " ") }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
    }

    fun compareTexts(left: String, right: String): List<DiffLine> {
        val a = if (left.isEmpty()) emptyList() else left.split('\n')
        val b = if (right.isEmpty()) emptyList() else right.split('\n')
        val m = a.size
        val n = b.size
        // LCS DP table (bounded for smooth mobile performance)
        if (m * n > 250_000) {
            val out = mutableListOf<DiffLine>()
            val max = maxOf(m, n)
            for (i in 0 until max) {
                val la = a.getOrNull(i)
                val lb = b.getOrNull(i)
                when {
                    la == lb && la != null -> out.add(DiffLine(DiffLineType.SAME, la))
                    else -> {
                        if (la != null) out.add(DiffLine(DiffLineType.REMOVED, la))
                        if (lb != null) out.add(DiffLine(DiffLineType.ADDED, lb))
                    }
                }
            }
            return out
        }
        val dp = Array(m + 1) { IntArray(n + 1) }
        for (i in m - 1 downTo 0) {
            for (j in n - 1 downTo 0) {
                dp[i][j] = if (a[i] == b[j]) dp[i + 1][j + 1] + 1 else maxOf(dp[i + 1][j], dp[i][j + 1])
            }
        }
        val res = mutableListOf<DiffLine>()
        var i = 0
        var j = 0
        while (i < m && j < n) {
            when {
                a[i] == b[j] -> {
                    res.add(DiffLine(DiffLineType.SAME, a[i]))
                    i++; j++
                }
                dp[i + 1][j] >= dp[i][j + 1] -> {
                    res.add(DiffLine(DiffLineType.REMOVED, a[i]))
                    i++
                }
                else -> {
                    res.add(DiffLine(DiffLineType.ADDED, b[j]))
                    j++
                }
            }
        }
        while (i < m) res.add(DiffLine(DiffLineType.REMOVED, a[i++]))
        while (j < n) res.add(DiffLine(DiffLineType.ADDED, b[j++]))
        return res
    }

    fun generateRandomText(paragraphs: Int = 2): String {
        val bank = listOf(
            "Aurox processes every document directly on your device with fast local execution and clean typography.",
            "Modern engineering toolkits unify file conversion, data inspection, and formatting inside one focused workspace.",
            "Structured workflows eliminate context switching while keeping sensitive project assets private and offline.",
            "Precision interfaces balance glass-inspired depth with crisp contrast and effortless touch ergonomics.",
            "Reliable utilities validate inputs transparently, surface clear feedback, and produce standard output formats.",
            "Modular architectures keep everyday tools responsive across phones, tablets, and desktop form factors."
        )
        return (1..paragraphs.coerceIn(1, 10)).joinToString("\n\n") {
            bank.shuffled(secureRandom).take(3).joinToString(" ")
        }
    }

    fun encodeBase64(s: String): String = Base64.encodeToString(s.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

    fun decodeBase64(s: String): Result<String> = runCatching {
        val cleaned = s.trim()
        require(cleaned.isNotEmpty()) { "Enter Base64 text to decode." }
        String(Base64.decode(cleaned, Base64.DEFAULT), Charsets.UTF_8)
    }

    fun encodeUrl(s: String): String = URLEncoder.encode(s, "UTF-8").replace("+", "%20")

    fun decodeUrl(s: String): Result<String> = runCatching {
        URLDecoder.decode(s, "UTF-8")
    }

    fun textToHex(s: String): String =
        s.toByteArray(Charsets.UTF_8).joinToString(" ") { String.format(Locale.US, "%02X", it) }

    fun hexToText(hex: String): Result<String> = runCatching {
        val clean = hex.replace(Regex("\\s+"), "").removePrefix("0x").removePrefix("0X")
        require(clean.isNotEmpty() && clean.length % 2 == 0) { "Hex string must have an even number of hex digits." }
        val bytes = ByteArray(clean.length / 2) { idx ->
            clean.substring(idx * 2, idx * 2 + 2).toInt(16).toByte()
        }
        String(bytes, Charsets.UTF_8)
    }
    // endregion

    // region JSON Tools
    fun formatJson(raw: String, indentSpaces: Int = 2): Result<String> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "Enter JSON content to format." }
        when (val parsed = JSONTokener(trimmed).nextValue()) {
            is JSONObject -> parsed.toString(indentSpaces)
            is JSONArray -> parsed.toString(indentSpaces)
            else -> error("Root JSON value must be an object {} or array [].")
        }
    }

    fun minifyJson(raw: String): Result<String> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "Enter JSON content to minify." }
        when (val parsed = JSONTokener(trimmed).nextValue()) {
            is JSONObject -> parsed.toString()
            is JSONArray -> parsed.toString()
            else -> error("Root JSON value must be an object {} or array [].")
        }
    }

    fun buildJsonTree(raw: String): Result<JsonTreeNode> = runCatching {
        val trimmed = raw.trim()
        require(trimmed.isNotEmpty()) { "Enter JSON content." }
        val parsed = JSONTokener(trimmed).nextValue()
        buildNode("root", parsed)
    }

    private fun buildNode(key: String, value: Any?): JsonTreeNode {
        return when (value) {
            is JSONObject -> {
                val children = mutableListOf<JsonTreeNode>()
                val keys = value.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    children.add(buildNode(k, value.opt(k)))
                }
                JsonTreeNode(key, "Object", "{${children.size} keys}", children)
            }
            is JSONArray -> {
                val children = (0 until value.length()).map { i -> buildNode("[$i]", value.opt(i)) }
                JsonTreeNode(key, "Array", "[${children.size} items]", children)
            }
            JSONObject.NULL, null -> JsonTreeNode(key, "Null", "null")
            is String -> JsonTreeNode(key, "String", "\"$value\"")
            is Boolean -> JsonTreeNode(key, "Boolean", value.toString())
            is Number -> JsonTreeNode(key, "Number", value.toString())
            else -> JsonTreeNode(key, "Value", value.toString())
        }
    }
    // endregion

    // region Web Code Formatters (HTML / CSS / JS)
    fun formatHtml(raw: String): String {
        val voidTags = setOf("area", "base", "br", "col", "embed", "hr", "img", "input", "link", "meta", "param", "source", "track", "wbr")
        val tokens = Regex("(<[^>]+>|[^<]+)").findAll(raw.trim()).map { it.value.trim() }.filter { it.isNotEmpty() }.toList()
        val sb = StringBuilder()
        var indent = 0
        for (token in tokens) {
            if (token.startsWith("</")) {
                indent = (indent - 1).coerceAtLeast(0)
                sb.append("  ".repeat(indent)).append(token).append('\n')
            } else if (token.startsWith("<") && !token.startsWith("<!") && !token.startsWith("<?")) {
                val tagName = token.drop(1).takeWhile { it.isLetterOrDigit() }.lowercase(Locale.US)
                val selfClosing = token.endsWith("/>") || tagName in voidTags
                sb.append("  ".repeat(indent)).append(token).append('\n')
                if (!selfClosing) indent++
            } else {
                sb.append("  ".repeat(indent)).append(token).append('\n')
            }
        }
        return sb.toString().trimEnd()
    }

    fun formatCss(raw: String): String {
        val cleaned = raw.replace(Regex("\\s+"), " ").trim()
        val sb = StringBuilder()
        var indent = 0
        var i = 0
        while (i < cleaned.length) {
            when (val ch = cleaned[i]) {
                '{' -> {
                    sb.append(" {\n")
                    indent++
                    sb.append("  ".repeat(indent))
                }
                ';' -> {
                    sb.append(";\n")
                    if (i + 1 < cleaned.length && cleaned[i + 1] != '}') {
                        sb.append("  ".repeat(indent))
                    }
                }
                '}' -> {
                    indent = (indent - 1).coerceAtLeast(0)
                    if (sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                    sb.append("  ".repeat(indent)).append("}\n")
                    if (indent == 0) sb.append('\n')
                }
                else -> {
                    if (!(ch == ' ' && (sb.isEmpty() || sb.endsWith("\n") || sb.endsWith("  ")))) {
                        sb.append(ch)
                    }
                }
            }
            i++
        }
        return sb.toString().trim()
    }

    fun formatJavaScript(raw: String): String {
        val sb = StringBuilder()
        var indent = 0
        var inString: Char? = null
        var escaped = false
        val src = raw.trim().replace(Regex("\\r\\n?"), "\n")
        for (ch in src) {
            if (inString != null) {
                sb.append(ch)
                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == inString) {
                    inString = null
                }
                continue
            }
            when (ch) {
                '\'', '"', '`' -> {
                    inString = ch
                    sb.append(ch)
                }
                '{' -> {
                    if (sb.isNotEmpty() && sb.last() != ' ' && sb.last() != '\n') sb.append(' ')
                    sb.append("{\n")
                    indent++
                    sb.append("  ".repeat(indent))
                }
                '}' -> {
                    indent = (indent - 1).coerceAtLeast(0)
                    if (sb.isNotEmpty() && sb.last() != '\n') sb.append('\n')
                    sb.append("  ".repeat(indent)).append("}")
                }
                ';' -> {
                    sb.append(";\n").append("  ".repeat(indent))
                }
                '\n' -> {
                    if (sb.isNotEmpty() && !sb.endsWith("\n")) {
                        sb.append('\n').append("  ".repeat(indent))
                    }
                }
                else -> {
                    if (!(ch == ' ' && sb.endsWith("  ") && sb.lines().lastOrNull()?.isBlank() == true)) {
                        sb.append(ch)
                    }
                }
            }
        }
        return sb.toString().lines().joinToString("\n") { it.trimEnd() }.trim()
    }
    // endregion

    // region Dev & Security Generators
    fun generateUuid(): String = UUID.randomUUID().toString()

    fun generateRandomString(
        length: Int,
        upper: Boolean = true,
        lower: Boolean = true,
        digits: Boolean = true,
        symbols: Boolean = false
    ): String {
        val pool = buildString {
            if (upper) append("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
            if (lower) append("abcdefghijklmnopqrstuvwxyz")
            if (digits) append("0123456789")
            if (symbols) append("!@#\$%^&*()-_=+[]{}?")
        }.ifEmpty { "abcdefghijklmnopqrstuvwxyz0123456789" }
        val len = length.coerceIn(4, 128)
        return (1..len).map { pool[secureRandom.nextInt(pool.length)] }.joinToString("")
    }

    fun passwordEntropyBits(password: String): Double {
        if (password.isEmpty()) return 0.0
        var pool = 0
        if (password.any { it in 'a'..'z' }) pool += 26
        if (password.any { it in 'A'..'Z' }) pool += 26
        if (password.any { it.isDigit() }) pool += 10
        if (password.any { !it.isLetterOrDigit() }) pool += 32
        if (pool == 0) return 0.0
        return password.length * log2(pool.toDouble())
    }

    fun generateRandomToken(byteLength: Int, format: String = "HEX"): String {
        val bytes = ByteArray(byteLength.coerceIn(8, 64))
        secureRandom.nextBytes(bytes)
        return when (format) {
            "BASE64URL" -> Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            "ALPHANUM" -> generateRandomString(byteLength * 2, upper = true, lower = true, digits = true, symbols = false)
            else -> bytes.joinToString("") { String.format(Locale.US, "%02x", it) }
        }
    }

    fun computeHash(input: String, algorithm: String): String {
        val digest = MessageDigest.getInstance(algorithm).digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { String.format(Locale.US, "%02x", it) }
    }

    fun epochToFormattedDates(epochInput: Long): Pair<String, String> {
        val millis = if (abs(epochInput) < 10_000_000_000L) epochInput * 1000L else epochInput
        val date = Date(millis)
        val utcFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val localFmt = SimpleDateFormat("EEE, MMM dd yyyy • HH:mm:ss z", Locale.getDefault())
        return utcFmt.format(date) to localFmt.format(date)
    }

    fun parseCsv(raw: String): List<List<String>> {
        if (raw.isBlank()) return emptyList()
        val rows = mutableListOf<List<String>>()
        val currentRow = mutableListOf<String>()
        val cell = StringBuilder()
        var inQuotes = false
        var i = 0
        val text = raw.replace("\r\n", "\n").replace('\r', '\n')
        while (i < text.length) {
            val ch = text[i]
            if (inQuotes) {
                if (ch == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        cell.append('"')
                        i++
                    } else {
                        inQuotes = false
                    }
                } else {
                    cell.append(ch)
                }
            } else {
                when (ch) {
                    '"' -> inQuotes = true
                    ',' -> {
                        currentRow.add(cell.toString().trim())
                        cell.clear()
                    }
                    '\n' -> {
                        currentRow.add(cell.toString().trim())
                        cell.clear()
                        if (currentRow.any { it.isNotEmpty() }) rows.add(currentRow.toList())
                        currentRow.clear()
                    }
                    else -> cell.append(ch)
                }
            }
            i++
        }
        currentRow.add(cell.toString().trim())
        if (currentRow.any { it.isNotEmpty() }) rows.add(currentRow.toList())
        return rows
    }
    // endregion

    // region Color Conversion & Palette
    fun hexToRgb(hex: String): Result<RgbColor> = runCatching {
        val clean = hex.trim().removePrefix("#")
        val normalized = when (clean.length) {
            3 -> clean.map { "$it$it" }.joinToString("")
            6 -> clean
            else -> error("HEX must be 3 or 6 hex digits (e.g. #6366F1).")
        }
        val r = normalized.substring(0, 2).toInt(16)
        val g = normalized.substring(2, 4).toInt(16)
        val b = normalized.substring(4, 6).toInt(16)
        RgbColor(r, g, b)
    }

    fun rgbToHex(rgb: RgbColor): String =
        String.format(Locale.US, "#%02X%02X%02X", rgb.r.coerceIn(0, 255), rgb.g.coerceIn(0, 255), rgb.b.coerceIn(0, 255))

    fun rgbToHsl(rgb: RgbColor): HslColor {
        val r = rgb.r / 255f
        val g = rgb.g / 255f
        val b = rgb.b / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val l = (max + min) / 2f
        val d = max - min
        if (d == 0f) return HslColor(0f, 0f, l * 100f)
        val s = if (l > 0.5f) d / (2f - max - min) else d / (max + min)
        var h = when (max) {
            r -> ((g - b) / d) + (if (g < b) 6f else 0f)
            g -> ((b - r) / d) + 2f
            else -> ((r - g) / d) + 4f
        }
        h *= 60f
        return HslColor(h, s * 100f, l * 100f)
    }

    fun hslToRgb(hsl: HslColor): RgbColor {
        val h = ((hsl.h % 360f) + 360f) % 360f
        val s = (hsl.s / 100f).coerceIn(0f, 1f)
        val l = (hsl.l / 100f).coerceIn(0f, 1f)
        val c = (1f - abs(2f * l - 1f)) * s
        val x = c * (1f - abs(((h / 60f) % 2f) - 1f))
        val m = l - c / 2f
        val (r1, g1, b1) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        return RgbColor(
            ((r1 + m) * 255f).roundToInt().coerceIn(0, 255),
            ((g1 + m) * 255f).roundToInt().coerceIn(0, 255),
            ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
        )
    }

    fun generatePalette(baseRgb: RgbColor, harmony: String): List<Pair<String, RgbColor>> {
        val hsl = rgbToHsl(baseRgb)
        return when (harmony) {
            "Complementary" -> listOf(
                "Base" to baseRgb,
                "Tint" to hslToRgb(hsl.copy(l = (hsl.l + 18f).coerceAtMost(92f))),
                "Shade" to hslToRgb(hsl.copy(l = (hsl.l - 18f).coerceAtLeast(10f))),
                "Complement" to hslToRgb(hsl.copy(h = (hsl.h + 180f) % 360f)),
                "Comp Tint" to hslToRgb(hsl.copy(h = (hsl.h + 180f) % 360f, l = (hsl.l + 15f).coerceAtMost(90f)))
            )
            "Analogous" -> listOf(
                "-40°" to hslToRgb(hsl.copy(h = (hsl.h + 320f) % 360f)),
                "-20°" to hslToRgb(hsl.copy(h = (hsl.h + 340f) % 360f)),
                "Base" to baseRgb,
                "+20°" to hslToRgb(hsl.copy(h = (hsl.h + 20f) % 360f)),
                "+40°" to hslToRgb(hsl.copy(h = (hsl.h + 40f) % 360f))
            )
            "Triadic" -> listOf(
                "Base" to baseRgb,
                "Triad 1" to hslToRgb(hsl.copy(h = (hsl.h + 120f) % 360f)),
                "Triad 2" to hslToRgb(hsl.copy(h = (hsl.h + 240f) % 360f)),
                "Soft" to hslToRgb(hsl.copy(s = (hsl.s * 0.6f), l = (hsl.l + 20f).coerceAtMost(90f))),
                "Deep" to hslToRgb(hsl.copy(l = (hsl.l - 22f).coerceAtLeast(10f)))
            )
            else -> listOf(
                "Lightest" to hslToRgb(hsl.copy(l = 88f)),
                "Light" to hslToRgb(hsl.copy(l = 70f)),
                "Base" to baseRgb,
                "Dark" to hslToRgb(hsl.copy(l = 32f)),
                "Deepest" to hslToRgb(hsl.copy(l = 16f))
            )
        }
    }
    // endregion

    // region Scientific Expression Evaluator & Unit Converter
    fun evaluateExpression(expr: String, degreesMode: Boolean = true): Result<Double> = runCatching {
        val cleaned = expr.replace("×", "*").replace("÷", "/").replace("−", "-").replace("π", "pi")
        require(cleaned.isNotBlank()) { "Expression is empty." }
        val parser = MathParser(cleaned, degreesMode)
        val value = parser.parse()
        require(!value.isNaN() && !value.isInfinite()) { "Math domain error or division by zero." }
        value
    }

    private class MathParser(private val str: String, private val degrees: Boolean) {
        private var pos = -1
        private var ch = 0

        private fun nextChar() {
            ch = if (++pos < str.length) str[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            while (ch == ' '.code) nextChar()
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < str.length) error("Unexpected character: '${ch.toChar()}'")
            return x
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> x / parseFactor()
                    eat('%'.code) -> x % parseFactor()
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                require(eat(')'.code)) { "Missing closing parenthesis." }
            } else if (ch in '0'.code..'9'.code || ch == '.'.code) {
                while (ch in '0'.code..'9'.code || ch == '.'.code) nextChar()
                x = str.substring(startPos, pos).toDouble()
            } else if (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) {
                while (ch in 'a'.code..'z'.code || ch in 'A'.code..'Z'.code) nextChar()
                val func = str.substring(startPos, pos).lowercase(Locale.US)
                x = when (func) {
                    "pi" -> PI
                    "e" -> Math.E
                    else -> {
                        val arg = parseFactor()
                        val rad = if (degrees) Math.toRadians(arg) else arg
                        when (func) {
                            "sqrt" -> sqrt(arg)
                            "sin" -> sin(rad)
                            "cos" -> cos(rad)
                            "tan" -> tan(rad)
                            "asin" -> if (degrees) Math.toDegrees(asin(arg)) else asin(arg)
                            "acos" -> if (degrees) Math.toDegrees(acos(arg)) else acos(arg)
                            "atan" -> if (degrees) Math.toDegrees(atan(arg)) else atan(arg)
                            "log" -> log10(arg)
                            "ln" -> ln(arg)
                            "abs" -> abs(arg)
                            else -> error("Unknown function: $func")
                        }
                    }
                }
            } else {
                error("Invalid syntax near position $pos")
            }
            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }

    enum class UnitCategory(val label: String, val units: List<String>) {
        LENGTH("Length", listOf("Meters (m)", "Kilometers (km)", "Centimeters (cm)", "Miles (mi)", "Feet (ft)", "Inches (in)")),
        WEIGHT("Weight", listOf("Kilograms (kg)", "Grams (g)", "Pounds (lb)", "Ounces (oz)")),
        TEMP("Temperature", listOf("Celsius (°C)", "Fahrenheit (°F)", "Kelvin (K)")),
        DATA("Data Storage", listOf("Bytes (B)", "Kilobytes (KB)", "Megabytes (MB)", "Gigabytes (GB)", "Terabytes (TB)")),
        SPEED("Speed", listOf("m/s", "km/h", "mph", "knots"))
    }

    fun convertUnit(value: Double, category: UnitCategory, from: String, to: String): Double {
        if (from == to) return value
        if (category == UnitCategory.TEMP) {
            val celsius = when (from) {
                "Fahrenheit (°F)" -> (value - 32.0) * 5.0 / 9.0
                "Kelvin (K)" -> value - 273.15
                else -> value
            }
            return when (to) {
                "Fahrenheit (°F)" -> celsius * 9.0 / 5.0 + 32.0
                "Kelvin (K)" -> celsius + 273.15
                else -> celsius
            }
        }
        val toBase: Map<String, Double> = when (category) {
            UnitCategory.LENGTH -> mapOf(
                "Meters (m)" to 1.0,
                "Kilometers (km)" to 1000.0,
                "Centimeters (cm)" to 0.01,
                "Miles (mi)" to 1609.344,
                "Feet (ft)" to 0.3048,
                "Inches (in)" to 0.0254
            )
            UnitCategory.WEIGHT -> mapOf(
                "Kilograms (kg)" to 1.0,
                "Grams (g)" to 0.001,
                "Pounds (lb)" to 0.45359237,
                "Ounces (oz)" to 0.0283495231
            )
            UnitCategory.DATA -> mapOf(
                "Bytes (B)" to 1.0,
                "Kilobytes (KB)" to 1024.0,
                "Megabytes (MB)" to 1024.0 * 1024.0,
                "Gigabytes (GB)" to 1024.0 * 1024.0 * 1024.0,
                "Terabytes (TB)" to 1024.0 * 1024.0 * 1024.0 * 1024.0
            )
            UnitCategory.SPEED -> mapOf(
                "m/s" to 1.0,
                "km/h" to 1.0 / 3.6,
                "mph" to 0.44704,
                "knots" to 0.514444
            )
            UnitCategory.TEMP -> emptyMap()
        }
        val baseValue = value * (toBase[from] ?: 1.0)
        return baseValue / (toBase[to] ?: 1.0)
    }
    // endregion
}
