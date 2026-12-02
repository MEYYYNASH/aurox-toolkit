package com.example.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import java.util.Locale

enum class QrErrorCorrection(val label: String, val formatBits: Int) {
    L("Low (7%)", 1),
    M("Medium (15%)", 0),
    Q("Quartile (25%)", 3),
    H("High (30%)", 2);

    companion object {
        fun fromName(name: String): QrErrorCorrection = entries.firstOrNull { it.name == name } ?: M
    }
}

enum class QrCornerStyle(val label: String) {
    SQUARE("Sharp"),
    ROUNDED("Rounded"),
    DOTS("Liquid Dots");

    companion object {
        fun fromName(name: String): QrCornerStyle = entries.firstOrNull { it.name == name } ?: ROUNDED
    }
}

enum class QrPayloadType(val label: String) {
    URL("Website URL"),
    TEXT("Plain Text"),
    WIFI("Wi-Fi Network"),
    EMAIL("Email"),
    PHONE("Telephone"),
    SMS("SMS Message"),
    CONTACT("Contact Card"),
    LOCATION("Location"),
    CALENDAR("Calendar Event")
}

data class QrMatrix(
    val size: Int,
    val version: Int,
    val modules: Array<BooleanArray>
)

data class QrStyleConfig(
    val foregroundColor: Int = 0xFF0F172A.toInt(),
    val backgroundColor: Int = 0xFFFFFFFF.toInt(),
    val pixelSize: Int = 900,
    val marginModules: Int = 4,
    val errorCorrection: QrErrorCorrection = QrErrorCorrection.M,
    val cornerStyle: QrCornerStyle = QrCornerStyle.ROUNDED,
    val centerLogo: Bitmap? = null
)

/**
 * Pure-Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, Versions 1..10, ECC L/M/Q/H)
 * with custom Bitmap (PNG) and SVG vector rendering.
 */
object QrCodeEngine {

    // Version specs: [version][ecIndex (0=L,1=M,2=Q,3=H)] -> Triple(totalDataCodewords, ecCodewordsPerBlock, numBlocks)
    // Using versions 1..10 supporting up to 271 UTF-8 bytes at ECC L (plenty for URLs, Wi-Fi, vCards, Calendar events)
    private data class EcBlockSpec(
        val totalCodewords: Int,
        val ecPerBlock: Int,
        val group1Blocks: Int,
        val group1DataCw: Int,
        val group2Blocks: Int = 0,
        val group2DataCw: Int = 0
    ) {
        val totalDataCodewords: Int get() = group1Blocks * group1DataCw + group2Blocks * group2DataCw
    }

    private val versionSpecs: Map<Pair<Int, QrErrorCorrection>, EcBlockSpec> = mapOf(
        // V1 (21x21, 26 cw)
        (1 to QrErrorCorrection.L) to EcBlockSpec(26, 7, 1, 19),
        (1 to QrErrorCorrection.M) to EcBlockSpec(26, 10, 1, 16),
        (1 to QrErrorCorrection.Q) to EcBlockSpec(26, 13, 1, 13),
        (1 to QrErrorCorrection.H) to EcBlockSpec(26, 17, 1, 9),
        // V2 (25x25, 44 cw)
        (2 to QrErrorCorrection.L) to EcBlockSpec(44, 10, 1, 34),
        (2 to QrErrorCorrection.M) to EcBlockSpec(44, 16, 1, 28),
        (2 to QrErrorCorrection.Q) to EcBlockSpec(44, 22, 1, 22),
        (2 to QrErrorCorrection.H) to EcBlockSpec(44, 28, 1, 16),
        // V3 (29x29, 70 cw)
        (3 to QrErrorCorrection.L) to EcBlockSpec(70, 15, 1, 55),
        (3 to QrErrorCorrection.M) to EcBlockSpec(70, 26, 1, 44),
        (3 to QrErrorCorrection.Q) to EcBlockSpec(70, 18, 2, 17),
        (3 to QrErrorCorrection.H) to EcBlockSpec(70, 22, 2, 13),
        // V4 (33x33, 100 cw)
        (4 to QrErrorCorrection.L) to EcBlockSpec(100, 20, 1, 80),
        (4 to QrErrorCorrection.M) to EcBlockSpec(100, 18, 2, 32),
        (4 to QrErrorCorrection.Q) to EcBlockSpec(100, 26, 2, 24),
        (4 to QrErrorCorrection.H) to EcBlockSpec(100, 16, 4, 9),
        // V5 (37x37, 134 cw)
        (5 to QrErrorCorrection.L) to EcBlockSpec(134, 26, 1, 108),
        (5 to QrErrorCorrection.M) to EcBlockSpec(134, 24, 2, 43),
        (5 to QrErrorCorrection.Q) to EcBlockSpec(134, 18, 2, 15, 2, 16),
        (5 to QrErrorCorrection.H) to EcBlockSpec(134, 22, 2, 11, 2, 12),
        // V6 (41x41, 172 cw)
        (6 to QrErrorCorrection.L) to EcBlockSpec(172, 18, 2, 68),
        (6 to QrErrorCorrection.M) to EcBlockSpec(172, 16, 4, 27),
        (6 to QrErrorCorrection.Q) to EcBlockSpec(172, 24, 4, 19),
        (6 to QrErrorCorrection.H) to EcBlockSpec(172, 28, 4, 15),
        // V7 (45x45, 196 cw)
        (7 to QrErrorCorrection.L) to EcBlockSpec(196, 20, 2, 78),
        (7 to QrErrorCorrection.M) to EcBlockSpec(196, 18, 4, 31),
        (7 to QrErrorCorrection.Q) to EcBlockSpec(196, 18, 2, 14, 4, 15),
        (7 to QrErrorCorrection.H) to EcBlockSpec(196, 26, 4, 13, 1, 14),
        // V8 (49x49, 242 cw)
        (8 to QrErrorCorrection.L) to EcBlockSpec(242, 24, 2, 97),
        (8 to QrErrorCorrection.M) to EcBlockSpec(242, 22, 2, 38, 2, 39),
        (8 to QrErrorCorrection.Q) to EcBlockSpec(242, 22, 4, 18, 2, 19),
        (8 to QrErrorCorrection.H) to EcBlockSpec(242, 26, 4, 14, 2, 15),
        // V9 (53x53, 292 cw)
        (9 to QrErrorCorrection.L) to EcBlockSpec(292, 30, 2, 116),
        (9 to QrErrorCorrection.M) to EcBlockSpec(292, 22, 3, 36, 2, 37),
        (9 to QrErrorCorrection.Q) to EcBlockSpec(292, 20, 4, 16, 4, 17),
        (9 to QrErrorCorrection.H) to EcBlockSpec(292, 24, 4, 12, 4, 13),
        // V10 (57x57, 346 cw)
        (10 to QrErrorCorrection.L) to EcBlockSpec(346, 18, 2, 68, 2, 69),
        (10 to QrErrorCorrection.M) to EcBlockSpec(346, 26, 4, 43, 1, 44),
        (10 to QrErrorCorrection.Q) to EcBlockSpec(346, 24, 6, 19, 2, 20),
        (10 to QrErrorCorrection.H) to EcBlockSpec(346, 28, 6, 15, 2, 16)
    )

    private val alignmentPositions: Map<Int, IntArray> = mapOf(
        1 to intArrayOf(),
        2 to intArrayOf(6, 18),
        3 to intArrayOf(6, 22),
        4 to intArrayOf(6, 26),
        5 to intArrayOf(6, 30),
        6 to intArrayOf(6, 34),
        7 to intArrayOf(6, 22, 38),
        8 to intArrayOf(6, 24, 42),
        9 to intArrayOf(6, 26, 46),
        10 to intArrayOf(6, 28, 50)
    )

    private val versionInfoBits: Map<Int, Int> = mapOf(
        7 to 0x07C94,
        8 to 0x085BC,
        9 to 0x09A99,
        10 to 0x0A4D3
    )

    fun encode(text: String, ecLevel: QrErrorCorrection = QrErrorCorrection.M): Result<QrMatrix> = runCatching {
        require(text.isNotEmpty()) { "QR content cannot be empty." }
        val payloadBytes = text.toByteArray(Charsets.UTF_8)

        // Pick smallest version 1..10 that fits byte mode payload
        var selectedVersion = -1
        var selectedSpec: EcBlockSpec? = null
        for (v in 1..10) {
            val spec = versionSpecs[v to ecLevel] ?: continue
            val countBits = if (v <= 9) 8 else 16
            val neededBits = 4 + countBits + payloadBytes.size * 8
            if (neededBits <= spec.totalDataCodewords * 8) {
                selectedVersion = v
                selectedSpec = spec
                break
            }
        }
        require(selectedVersion != -1 && selectedSpec != null) {
            "Content is too long (${payloadBytes.size} bytes) for error correction ${ecLevel.label}. Shorten text or lower error correction."
        }

        val dataCodewords = buildDataCodewords(payloadBytes, selectedVersion, selectedSpec.totalDataCodewords)
        val interleaved = interleaveBlocks(dataCodewords, selectedSpec)

        val size = selectedVersion * 4 + 17
        val baseModules = Array(size) { BooleanArray(size) }
        val isFunction = Array(size) { BooleanArray(size) }

        drawFunctionPatterns(baseModules, isFunction, selectedVersion)
        placeDataBits(baseModules, isFunction, interleaved)

        // Evaluate all 8 masks and choose lowest penalty
        var bestPenalty = Int.MAX_VALUE
        var bestMask = 0
        var bestModules = baseModules

        for (mask in 0..7) {
            val candidate = Array(size) { r -> baseModules[r].clone() }
            applyMask(candidate, isFunction, mask)
            drawFormatBits(candidate, ecLevel.formatBits, mask)
            val penalty = computePenalty(candidate)
            if (penalty < bestPenalty) {
                bestPenalty = penalty
                bestMask = mask
                bestModules = candidate
            }
        }
        drawFormatBits(bestModules, ecLevel.formatBits, bestMask)

        QrMatrix(size = size, version = selectedVersion, modules = bestModules)
    }

    fun renderBitmap(matrix: QrMatrix, config: QrStyleConfig): Bitmap {
        val margin = config.marginModules.coerceIn(1, 10)
        val totalModules = matrix.size + margin * 2
        val dim = config.pixelSize.coerceIn(256, 2048)
        val moduleSize = dim.toFloat() / totalModules.toFloat()

        val bitmap = Bitmap.createBitmap(dim, dim, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(config.backgroundColor)

        val fgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.foregroundColor
            style = Paint.Style.FILL
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = config.backgroundColor
            style = Paint.Style.FILL
        }

        for (r in 0 until matrix.size) {
            for (c in 0 until matrix.size) {
                if (!matrix.modules[r][c]) continue
                val left = (c + margin) * moduleSize
                val top = (r + margin) * moduleSize
                val isFinder = isFinderRegion(r, c, matrix.size)

                when {
                    isFinder && config.cornerStyle != QrCornerStyle.SQUARE -> {
                        val rad = moduleSize * 0.25f
                        canvas.drawRoundRect(
                            RectF(left, top, left + moduleSize + 0.5f, top + moduleSize + 0.5f),
                            rad, rad, fgPaint
                        )
                    }
                    config.cornerStyle == QrCornerStyle.SQUARE -> {
                        canvas.drawRect(left, top, left + moduleSize + 0.6f, top + moduleSize + 0.6f, fgPaint)
                    }
                    config.cornerStyle == QrCornerStyle.ROUNDED -> {
                        val inset = moduleSize * 0.06f
                        val rad = moduleSize * 0.34f
                        canvas.drawRoundRect(
                            RectF(left + inset, top + inset, left + moduleSize - inset, top + moduleSize - inset),
                            rad, rad, fgPaint
                        )
                    }
                    config.cornerStyle == QrCornerStyle.DOTS -> {
                        canvas.drawCircle(
                            left + moduleSize / 2f,
                            top + moduleSize / 2f,
                            moduleSize * 0.44f,
                            fgPaint
                        )
                    }
                }
            }
        }

        config.centerLogo?.let { logo ->
            val logoSize = (dim * 0.20f).toInt()
            val pad = (dim * 0.025f).toInt()
            val cx = dim / 2f
            val cy = dim / 2f
            val halfBg = (logoSize / 2f) + pad
            canvas.drawRoundRect(
                RectF(cx - halfBg, cy - halfBg, cx + halfBg, cy + halfBg),
                dim * 0.04f, dim * 0.04f, bgPaint
            )
            val dst = RectF(cx - logoSize / 2f, cy - logoSize / 2f, cx + logoSize / 2f, cy + logoSize / 2f)
            canvas.drawBitmap(logo, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        return bitmap
    }

    fun renderSvg(matrix: QrMatrix, config: QrStyleConfig): String {
        val margin = config.marginModules.coerceIn(1, 10)
        val total = matrix.size + margin * 2
        val fgHex = colorToHex(config.foregroundColor)
        val bgHex = colorToHex(config.backgroundColor)
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8"?>""").append('\n')
        sb.append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $total $total" width="${config.pixelSize}" height="${config.pixelSize}" shape-rendering="geometricPrecision">""").append('\n')
        sb.append("""  <rect width="$total" height="$total" fill="$bgHex"/>""").append('\n')
        sb.append("""  <g fill="$fgHex">""").append('\n')
        for (r in 0 until matrix.size) {
            for (c in 0 until matrix.size) {
                if (!matrix.modules[r][c]) continue
                val x = c + margin
                val y = r + margin
                val isFinder = isFinderRegion(r, c, matrix.size)
                when {
                    config.cornerStyle == QrCornerStyle.DOTS && !isFinder -> {
                        sb.append("""    <circle cx="${x + 0.5}" cy="${y + 0.5}" r="0.44"/>""").append('\n')
                    }
                    config.cornerStyle == QrCornerStyle.ROUNDED && !isFinder -> {
                        sb.append("""    <rect x="${x + 0.05}" y="${y + 0.05}" width="0.9" height="0.9" rx="0.32" ry="0.32"/>""").append('\n')
                    }
                    else -> {
                        sb.append("""    <rect x="$x" y="$y" width="1.02" height="1.02"/>""").append('\n')
                    }
                }
            }
        }
        sb.append("  </g>\n</svg>\n")
        return sb.toString()
    }

    fun buildPayload(
        type: QrPayloadType,
        fields: Map<String, String>
    ): Result<String> = runCatching {
        when (type) {
            QrPayloadType.URL -> {
                val raw = fields["url"].orEmpty().trim()
                require(raw.isNotEmpty()) { "Enter a website URL." }
                val normalized = if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) raw else "https://$raw"
                require(normalized.contains('.')) { "Enter a valid domain (e.g. https://example.com)." }
                normalized
            }
            QrPayloadType.TEXT -> {
                val text = fields["text"].orEmpty().trim()
                require(text.isNotEmpty()) { "Enter text to encode." }
                text
            }
            QrPayloadType.WIFI -> {
                val ssid = fields["ssid"].orEmpty().trim()
                val pass = fields["password"].orEmpty()
                val enc = fields["encryption"].orEmpty().ifBlank { "WPA" }
                require(ssid.isNotEmpty()) { "Enter a Wi-Fi network SSID." }
                val escSsid = escapeWifi(ssid)
                val escPass = escapeWifi(pass)
                if (enc == "nopass") "WIFI:T:nopass;S:$escSsid;;"
                else "WIFI:T:$enc;S:$escSsid;P:$escPass;;"
            }
            QrPayloadType.EMAIL -> {
                val to = fields["email"].orEmpty().trim()
                val subject = fields["subject"].orEmpty().trim()
                val body = fields["body"].orEmpty().trim()
                require(to.contains('@') && to.contains('.')) { "Enter a valid email address." }
                val params = buildList {
                    if (subject.isNotEmpty()) add("subject=${java.net.URLEncoder.encode(subject, "UTF-8").replace("+", "%20")}")
                    if (body.isNotEmpty()) add("body=${java.net.URLEncoder.encode(body, "UTF-8").replace("+", "%20")}")
                }
                if (params.isEmpty()) "mailto:$to" else "mailto:$to?${params.joinToString("&")}"
            }
            QrPayloadType.PHONE -> {
                val phone = fields["phone"].orEmpty().trim()
                require(phone.any { it.isDigit() }) { "Enter a valid telephone number." }
                "tel:${phone.replace(" ", "")}"
            }
            QrPayloadType.SMS -> {
                val phone = fields["phone"].orEmpty().trim()
                val msg = fields["message"].orEmpty().trim()
                require(phone.any { it.isDigit() }) { "Enter a recipient phone number." }
                "SMSTO:${phone.replace(" ", "")}:$msg"
            }
            QrPayloadType.CONTACT -> {
                val name = fields["name"].orEmpty().trim()
                val phone = fields["phone"].orEmpty().trim()
                val email = fields["email"].orEmpty().trim()
                val org = fields["org"].orEmpty().trim()
                require(name.isNotEmpty()) { "Enter a contact name." }
                buildString {
                    appendLine("BEGIN:VCARD")
                    appendLine("VERSION:3.0")
                    appendLine("FN:$name")
                    if (org.isNotEmpty()) appendLine("ORG:$org")
                    if (phone.isNotEmpty()) appendLine("TEL:$phone")
                    if (email.isNotEmpty()) appendLine("EMAIL:$email")
                    append("END:VCARD")
                }
            }
            QrPayloadType.LOCATION -> {
                val lat = fields["lat"].orEmpty().trim().toDoubleOrNull()
                val lng = fields["lng"].orEmpty().trim().toDoubleOrNull()
                require(lat != null && lat in -90.0..90.0) { "Latitude must be between -90 and 90." }
                require(lng != null && lng in -180.0..180.0) { "Longitude must be between -180 and 180." }
                String.format(Locale.US, "geo:%.6f,%.6f", lat, lng)
            }
            QrPayloadType.CALENDAR -> {
                val title = fields["title"].orEmpty().trim()
                val start = fields["start"].orEmpty().trim() // YYYYMMDDTHHMMSS
                val end = fields["end"].orEmpty().trim()
                val loc = fields["location"].orEmpty().trim()
                require(title.isNotEmpty()) { "Enter an event title." }
                require(start.length >= 8) { "Enter start date (e.g. 20261215T090000)." }
                val finalEnd = end.ifBlank { start }
                buildString {
                    appendLine("BEGIN:VEVENT")
                    appendLine("SUMMARY:$title")
                    appendLine("DTSTART:$start")
                    appendLine("DTEND:$finalEnd")
                    if (loc.isNotEmpty()) appendLine("LOCATION:$loc")
                    append("END:VEVENT")
                }
            }
        }
    }

    private fun escapeWifi(s: String): String =
        s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace(":", "\\:")

    private fun colorToHex(color: Int): String = String.format(Locale.US, "#%06X", 0xFFFFFF and color)

    private fun isFinderRegion(r: Int, c: Int, size: Int): Boolean {
        return (r < 7 && c < 7) || (r < 7 && c >= size - 7) || (r >= size - 7 && c < 7)
    }

    private fun buildDataCodewords(payload: ByteArray, version: Int, totalDataCw: Int): ByteArray {
        val bits = mutableListOf<Boolean>()
        fun appendBits(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits.add(((value shr i) and 1) == 1)
        }
        // Mode indicator: Byte mode = 0100
        appendBits(0b0100, 4)
        val countBits = if (version <= 9) 8 else 16
        appendBits(payload.size, countBits)
        for (b in payload) appendBits(b.toInt() and 0xFF, 8)

        val maxBits = totalDataCw * 8
        val terminator = minOf(4, maxBits - bits.size)
        repeat(terminator) { bits.add(false) }
        while (bits.size % 8 != 0) bits.add(false)

        val result = ByteArray(totalDataCw)
        var byteIdx = 0
        var i = 0
        while (i < bits.size && byteIdx < totalDataCw) {
            var v = 0
            for (b in 0..7) v = (v shl 1) or (if (bits[i + b]) 1 else 0)
            result[byteIdx++] = v.toByte()
            i += 8
        }
        var padToggle = true
        while (byteIdx < totalDataCw) {
            result[byteIdx++] = if (padToggle) 0xEC.toByte() else 0x11.toByte()
            padToggle = !padToggle
        }
        return result
    }

    private fun interleaveBlocks(data: ByteArray, spec: EcBlockSpec): ByteArray {
        val dataBlocks = mutableListOf<ByteArray>()
        val ecBlocks = mutableListOf<ByteArray>()
        val gen = rsGeneratorPoly(spec.ecPerBlock)
        var offset = 0

        repeat(spec.group1Blocks) {
            val block = data.copyOfRange(offset, offset + spec.group1DataCw)
            offset += spec.group1DataCw
            dataBlocks.add(block)
            ecBlocks.add(rsComputeRemainder(block, gen))
        }
        repeat(spec.group2Blocks) {
            val block = data.copyOfRange(offset, offset + spec.group2DataCw)
            offset += spec.group2DataCw
            dataBlocks.add(block)
            ecBlocks.add(rsComputeRemainder(block, gen))
        }

        val out = ByteArray(spec.totalCodewords)
        var pos = 0
        val maxDataLen = maxOf(spec.group1DataCw, spec.group2DataCw)
        for (i in 0 until maxDataLen) {
            for (b in dataBlocks) if (i < b.size) out[pos++] = b[i]
        }
        for (i in 0 until spec.ecPerBlock) {
            for (b in ecBlocks) out[pos++] = b[i]
        }
        return out
    }

    // GF(256) with primitive polynomial 0x11D
    private fun gfMul(a: Int, b: Int): Int {
        var x = a
        var y = b
        var res = 0
        repeat(8) {
            if ((y and 1) != 0) res = res xor x
            val hi = (x and 0x80) != 0
            x = (x shl 1) and 0xFF
            if (hi) x = x xor 0x1D
            y = y ushr 1
        }
        return res
    }

    private fun rsGeneratorPoly(degree: Int): IntArray {
        var poly = intArrayOf(1)
        var root = 1
        repeat(degree) {
            val next = IntArray(poly.size + 1)
            for (i in poly.indices) {
                next[i] = next[i] xor poly[i]
                next[i + 1] = next[i + 1] xor gfMul(poly[i], root)
            }
            poly = next
            root = gfMul(root, 2)
        }
        return poly
    }

    private fun rsComputeRemainder(data: ByteArray, gen: IntArray): ByteArray {
        val degree = gen.size - 1
        val rem = IntArray(degree)
        for (b in data) {
            val factor = (b.toInt() and 0xFF) xor rem[0]
            System.arraycopy(rem, 1, rem, 0, degree - 1)
            rem[degree - 1] = 0
            for (i in 0 until degree) {
                rem[i] = rem[i] xor gfMul(gen[i + 1], factor)
            }
        }
        return ByteArray(degree) { rem[it].toByte() }
    }

    private fun drawFunctionPatterns(modules: Array<BooleanArray>, isFunc: Array<BooleanArray>, version: Int) {
        val size = modules.size
        fun setFunc(r: Int, c: Int, dark: Boolean) {
            if (r in 0 until size && c in 0 until size) {
                modules[r][c] = dark
                isFunc[r][c] = true
            }
        }

        // Timing patterns
        for (i in 0 until size) {
            setFunc(6, i, i % 2 == 0)
            setFunc(i, 6, i % 2 == 0)
        }

        // 3 Finder patterns + separators
        fun drawFinder(cr: Int, cc: Int) {
            for (dr in -4..4) {
                for (dc in -4..4) {
                    val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                    val dark = dist != 2 && dist != 4
                    setFunc(cr + dr, cc + dc, dark)
                }
            }
        }
        drawFinder(3, 3)
        drawFinder(3, size - 4)
        drawFinder(size - 4, 3)

        // Alignment patterns
        val align = alignmentPositions[version] ?: intArrayOf()
        for (r in align) {
            for (c in align) {
                if ((r == 6 && c == 6) || (r == 6 && c == size - 7) || (r == size - 7 && c == 6)) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dist = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
                        setFunc(r + dr, c + dc, dist != 1)
                    }
                }
            }
        }

        // Reserve format info areas + dark module
        for (i in 0..8) {
            setFunc(8, i, false)
            setFunc(i, 8, false)
        }
        for (i in 0..7) {
            setFunc(8, size - 1 - i, false)
            setFunc(size - 1 - i, 8, false)
        }
        setFunc(size - 8, 8, true) // Dark module

        // Version info for V7..V10
        val vBits = versionInfoBits[version]
        if (vBits != null) {
            for (i in 0 until 18) {
                val bit = ((vBits ushr i) and 1) == 1
                val a = size - 11 + (i % 3)
                val b = i / 3
                setFunc(a, b, bit)
                setFunc(b, a, bit)
            }
        }
    }

    private fun placeDataBits(modules: Array<BooleanArray>, isFunc: Array<BooleanArray>, data: ByteArray) {
        val size = modules.size
        var bitIdx = 0
        val totalBits = data.size * 8
        var col = size - 1
        var upward = true

        while (col >= 1) {
            if (col == 6) col-- // Skip vertical timing column
            for (step in 0 until size) {
                val r = if (upward) size - 1 - step else step
                for (dc in 0..1) {
                    val c = col - dc
                    if (!isFunc[r][c]) {
                        val dark = if (bitIdx < totalBits) {
                            ((data[bitIdx ushr 3].toInt() ushr (7 - (bitIdx and 7))) and 1) == 1
                        } else false
                        modules[r][c] = dark
                        bitIdx++
                    }
                }
            }
            col -= 2
            upward = !upward
        }
    }

    private fun applyMask(modules: Array<BooleanArray>, isFunc: Array<BooleanArray>, mask: Int) {
        val size = modules.size
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (isFunc[r][c]) continue
                val invert = when (mask) {
                    0 -> (r + c) % 2 == 0
                    1 -> r % 2 == 0
                    2 -> c % 3 == 0
                    3 -> (r + c) % 3 == 0
                    4 -> ((r / 2) + (c / 3)) % 2 == 0
                    5 -> ((r * c) % 2) + ((r * c) % 3) == 0
                    6 -> ((((r * c) % 2) + ((r * c) % 3)) % 2) == 0
                    7 -> ((((r + c) % 2) + ((r * c) % 3)) % 2) == 0
                    else -> false
                }
                if (invert) modules[r][c] = !modules[r][c]
            }
        }
    }

    private fun drawFormatBits(modules: Array<BooleanArray>, ecFormatBits: Int, mask: Int) {
        val size = modules.size
        val data = (ecFormatBits shl 3) or mask
        var rem = data
        repeat(10) { rem = (rem shl 1) xor ((rem ushr 9) * 0x537) }
        val bits = ((data shl 10) or rem) xor 0x5412

        // First copy around top-left finder
        for (i in 0..5) modules[8][i] = ((bits ushr (14 - i)) and 1) == 1
        modules[8][7] = ((bits ushr 8) and 1) == 1
        modules[8][8] = ((bits ushr 7) and 1) == 1
        modules[7][8] = ((bits ushr 6) and 1) == 1
        for (i in 9..14) modules[14 - i][8] = ((bits ushr (14 - i)) and 1) == 1

        // Second copy along bottom-left & top-right
        for (i in 0..6) modules[size - 1 - i][8] = ((bits ushr (14 - i)) and 1) == 1
        for (i in 7..14) modules[8][size - 15 + i] = ((bits ushr (14 - i)) and 1) == 1
        modules[size - 8][8] = true
    }

    private fun computePenalty(modules: Array<BooleanArray>): Int {
        val size = modules.size
        var penalty = 0

        // Rule 1: Adjacent runs of 5+
        for (r in 0 until size) {
            var runLen = 1
            for (c in 1 until size) {
                if (modules[r][c] == modules[r][c - 1]) runLen++
                else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }
        for (c in 0 until size) {
            var runLen = 1
            for (r in 1 until size) {
                if (modules[r][c] == modules[r - 1][c]) runLen++
                else {
                    if (runLen >= 5) penalty += 3 + (runLen - 5)
                    runLen = 1
                }
            }
            if (runLen >= 5) penalty += 3 + (runLen - 5)
        }

        // Rule 2: 2x2 blocks
        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val color = modules[r][c]
                if (color == modules[r][c + 1] && color == modules[r + 1][c] && color == modules[r + 1][c + 1]) {
                    penalty += 3
                }
            }
        }

        // Rule 4: Dark/light ratio balance
        var dark = 0
        for (r in 0 until size) for (c in 0 until size) if (modules[r][c]) dark++
        val pct = (dark * 100) / (size * size)
        val dev = kotlin.math.abs(pct - 50) / 5
        penalty += dev * 10

        return penalty
    }
}
