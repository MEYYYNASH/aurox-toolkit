package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class ToolCategory(val id: String, val title: String) {
    IMAGE("IMAGE", "Image"),
    PDF("PDF", "PDF"),
    QR("QR", "QR"),
    TEXT("TEXT", "Text"),
    DEVELOPER("DEVELOPER", "Dev"),
    FILES("FILES", "Files"),
    MORE("MORE", "More")
}

data class AuroxTool(
    val id: String,
    val title: String,
    val shortTitle: String,
    val shortPhrase: String,
    val description: String,
    val glyph: String,
    val category: ToolCategory,
    val route: String,
    val icon: ImageVector,
    val accentColor: Color,
    val secondaryColor: Color,
    val keywords: List<String> = emptyList(),
    val isQuickAction: Boolean = false
) {
    val gradientEndColor: Color get() = secondaryColor
}

object ToolRoutes {
    const val HOME = "home"
    const val TOOLS = "tools"
    const val FILES = "files"
    const val FAVORITES = "favorites"
    const val SETTINGS = "settings"
    const val SEARCH = "search"
    const val UPDATES = "updates"

    // Dedicated Tool Workspaces
    const val TOOL_IMAGE = "tool_image"
    const val TOOL_PDF = "tool_pdf"
    const val TOOL_QR = "tool_qr"
    const val TOOL_TEXT = "tool_text"
    const val TOOL_JSON = "tool_json"
    const val TOOL_DEV = "tool_dev"
    const val TOOL_ARCHIVE = "tool_archive"
    const val TOOL_COLOR = "tool_color"
    const val TOOL_CALCULATOR = "tool_calculator"
    const val TOOL_SECURITY = "tool_security"
}

/**
 * 9 Tools with their exact two-colour gradients and short glyphs:
 * Im, PDF, QR, Tt, {}, </>, Zip, Co, Σ.
 * Tool tint colours: #3ef0c8, #ff8a8a, #8b7cff, #4fd1ff, #ffc857, #b69cff, #5ee08a, #ff7ad9, #9be15d.
 */
object ToolRegistry {
    val allTools: List<AuroxTool> = listOf(
        AuroxTool(
            id = "image_toolkit",
            title = "Image Studio",
            shortTitle = "Image Studio",
            shortPhrase = "Convert, compress, resize",
            description = "Convert, compress and resize PNG, JPG and WebP files locally.",
            glyph = "Im",
            category = ToolCategory.IMAGE,
            route = ToolRoutes.TOOL_IMAGE,
            icon = Icons.Rounded.Image,
            accentColor = Color(0xFF3EF0C8),
            secondaryColor = Color(0xFF4FD1FF),
            keywords = listOf("png", "jpg", "jpeg", "webp", "compress", "resize", "batch", "photo", "convert", "image"),
            isQuickAction = true
        ),
        AuroxTool(
            id = "pdf_toolkit",
            title = "PDF Studio",
            shortTitle = "PDF Studio",
            shortPhrase = "Merge, split, reorder",
            description = "Merge, split, reorder, rotate and inspect PDF documents offline.",
            glyph = "PDF",
            category = ToolCategory.PDF,
            route = ToolRoutes.TOOL_PDF,
            icon = Icons.Rounded.PictureAsPdf,
            accentColor = Color(0xFFFF8A8A),
            secondaryColor = Color(0xFFFFC857),
            keywords = listOf("pdf", "merge", "split", "rotate", "extract", "reorder", "images to pdf", "compress"),
            isQuickAction = true
        ),
        AuroxTool(
            id = "qr_generator",
            title = "QR Generator",
            shortTitle = "QR Generator",
            shortPhrase = "PNG and SVG, Wi-Fi, vCard",
            description = "Create styled PNG and SVG QR codes for URLs, Wi-Fi and vCard.",
            glyph = "QR",
            category = ToolCategory.QR,
            route = ToolRoutes.TOOL_QR,
            icon = Icons.Rounded.QrCode2,
            accentColor = Color(0xFF8B7CFF),
            secondaryColor = Color(0xFF4FD1FF),
            keywords = listOf("qr", "barcode", "wifi", "url", "vcard", "svg", "png", "batch"),
            isQuickAction = true
        ),
        AuroxTool(
            id = "text_toolkit",
            title = "Text Suite",
            shortTitle = "Text Suite",
            shortPhrase = "20 utilities",
            description = "20 utilities for case, line sorting, deduplication, diff and encoding.",
            glyph = "Tt",
            category = ToolCategory.TEXT,
            route = ToolRoutes.TOOL_TEXT,
            icon = Icons.Rounded.TextFields,
            accentColor = Color(0xFF4FD1FF),
            secondaryColor = Color(0xFF3EF0C8),
            keywords = listOf("text", "uppercase", "lowercase", "word count", "diff", "compare", "sort", "base64"),
            isQuickAction = true
        ),
        AuroxTool(
            id = "json_tools",
            title = "JSON Studio",
            shortTitle = "JSON Studio",
            shortPhrase = "Format, validate, tree",
            description = "Format, minify, validate syntax and explore collapsible JSON trees.",
            glyph = "{}",
            category = ToolCategory.DEVELOPER,
            route = ToolRoutes.TOOL_JSON,
            icon = Icons.Rounded.DataObject,
            accentColor = Color(0xFFFFC857),
            secondaryColor = Color(0xFFFF8A8A),
            keywords = listOf("json", "format", "minify", "validate", "tree", "beautify", "api"),
            isQuickAction = true
        ),
        AuroxTool(
            id = "dev_utilities",
            title = "Dev Utilities",
            shortTitle = "Dev Utilities",
            shortPhrase = "Hash, UUID, Base64, CSV",
            description = "SHA-256 hashes, UUIDs, Base64, Hex, timestamps, CSV and code formatters.",
            glyph = "</>",
            category = ToolCategory.DEVELOPER,
            route = ToolRoutes.TOOL_DEV,
            icon = Icons.Rounded.Code,
            accentColor = Color(0xFFB69CFF),
            secondaryColor = Color(0xFF8B7CFF),
            keywords = listOf("html", "css", "js", "uuid", "hex", "timestamp", "csv", "hash", "base64", "dev"),
            isQuickAction = true
        ),
        AuroxTool(
            id = "archive_tools",
            title = "ZIP Studio",
            shortTitle = "ZIP Studio",
            shortPhrase = "Create and extract",
            description = "Bundle files into real ZIP archives or inspect and extract entries.",
            glyph = "Zip",
            category = ToolCategory.FILES,
            route = ToolRoutes.TOOL_ARCHIVE,
            icon = Icons.Rounded.FolderZip,
            accentColor = Color(0xFF5EE08A),
            secondaryColor = Color(0xFF3EF0C8),
            keywords = listOf("zip", "archive", "extract", "compress", "unzip", "bundle", "files")
        ),
        AuroxTool(
            id = "color_tools",
            title = "Colour Lab",
            shortTitle = "Colour Lab",
            shortPhrase = "HEX, RGB, HSL palettes",
            description = "Convert between HEX, RGB and HSL and build harmonious colour palettes.",
            glyph = "Co",
            category = ToolCategory.MORE,
            route = ToolRoutes.TOOL_COLOR,
            icon = Icons.Rounded.Palette,
            accentColor = Color(0xFFFF7AD9),
            secondaryColor = Color(0xFF8B7CFF),
            keywords = listOf("color", "colour", "hex", "rgb", "hsl", "palette", "swatch", "design")
        ),
        AuroxTool(
            id = "calculator_suite",
            title = "Calculator",
            shortTitle = "Calculator",
            shortPhrase = "Scientific and units",
            description = "Scientific expressions, trigonometry, percentages and unit conversions.",
            glyph = "Σ",
            category = ToolCategory.MORE,
            route = ToolRoutes.TOOL_CALCULATOR,
            icon = Icons.Rounded.Calculate,
            accentColor = Color(0xFF9BE15D),
            secondaryColor = Color(0xFF5EE08A),
            keywords = listOf("calculator", "scientific", "percentage", "unit", "converter", "math", "sigma")
        )
    )

    fun byId(id: String): AuroxTool? {
        val canonical = when (id) {
            "json_studio" -> "json_tools"
            "zip_studio" -> "archive_tools"
            "color_converter" -> "color_tools"
            "unit_calculator" -> "calculator_suite"
            else -> id
        }
        return allTools.firstOrNull { it.id == canonical || it.id == id }
    }
    fun byRoute(route: String): AuroxTool? = allTools.firstOrNull { it.route == route }

    fun search(query: String): List<AuroxTool> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allTools
        return allTools.filter { tool ->
            tool.title.lowercase().contains(q) ||
                tool.shortPhrase.lowercase().contains(q) ||
                tool.description.lowercase().contains(q) ||
                tool.glyph.lowercase().contains(q) ||
                tool.category.title.lowercase().contains(q) ||
                tool.keywords.any { it.contains(q) }
        }
    }
}
