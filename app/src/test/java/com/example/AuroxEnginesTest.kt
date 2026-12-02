package com.example

import com.example.engine.QrCodeEngine
import com.example.engine.QrErrorCorrection
import com.example.engine.QrPayloadType
import com.example.engine.QrStyleConfig
import com.example.engine.RgbColor
import com.example.engine.TextAndDevEngine
import com.example.updater.GitHubUpdateEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuroxEnginesTest {

    @Test
    fun semVerComparison_handlesStableBetaAndNeverDowngrades() {
        assertTrue(GitHubUpdateEngine.isRemoteNewer("1.0.0", "1.0.1"))
        assertTrue(GitHubUpdateEngine.isRemoteNewer("1.0.0", "v1.1.0"))
        assertTrue(GitHubUpdateEngine.isRemoteNewer("1.0.0-beta.1", "1.0.0"))
        assertTrue(GitHubUpdateEngine.isRemoteNewer("1.0.0-beta.1", "1.0.0-beta.2"))
        assertFalse(GitHubUpdateEngine.isRemoteNewer("1.0.0", "1.0.0"))
        assertFalse(GitHubUpdateEngine.isRemoteNewer("1.0.1", "1.0.0"))
        assertFalse(GitHubUpdateEngine.isRemoteNewer("1.0.0", "1.0.0-beta.1"))
    }

    @Test
    fun qrCodeEngine_encodesValidMatrixAndSvg() {
        val payload = QrCodeEngine.buildPayload(QrPayloadType.URL, mapOf("url" to "aurox.app")).getOrThrow()
        assertEquals("https://aurox.app", payload)
        val matrix = QrCodeEngine.encode(payload, QrErrorCorrection.M).getOrThrow()
        assertTrue(matrix.size >= 21)
        val svg = QrCodeEngine.renderSvg(matrix, QrStyleConfig())
        assertTrue(svg.contains("<svg"))
        assertTrue(svg.contains("</svg>"))
    }

    @Test
    fun textAndDevEngine_performsAccurateTransformsAndMath() {
        assertEquals("Hello World", TextAndDevEngine.toTitleCase("hello world"))
        assertEquals("a\nb", TextAndDevEngine.removeDuplicateLines("a\nb\na"))
        assertEquals(14.0, TextAndDevEngine.evaluateExpression("2 + 3 * 4").getOrThrow(), 1e-6)
        assertEquals(1.0, TextAndDevEngine.evaluateExpression("sin(90)", degreesMode = true).getOrThrow(), 1e-6)
        assertEquals(212.0, TextAndDevEngine.convertUnit(100.0, TextAndDevEngine.UnitCategory.TEMP, "Celsius (°C)", "Fahrenheit (°F)"), 1e-6)
        val rgb = TextAndDevEngine.hexToRgb("#6366F1").getOrThrow()
        assertEquals(RgbColor(99, 102, 241), rgb)
        assertEquals("#6366F1", TextAndDevEngine.rgbToHex(rgb))
        val csv = TextAndDevEngine.parseCsv("a,b\n1,\"2,3\"")
        assertEquals(2, csv.size)
        assertEquals("2,3", csv[1][1])
    }
}
