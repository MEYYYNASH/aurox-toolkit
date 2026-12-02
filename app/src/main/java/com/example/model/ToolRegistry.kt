package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class ToolCategory(val id: String, val title: String) {
    IMAGE("IMAGE", "Image Toolkit"),
    PDF("PDF", "PDF Toolkit"),
    QR("QR", "QR Studio"),
    TEXT("TEXT", "Text Toolkit"),
    DEVELOPER("DEVELOPER", "Developer Toolkit"),
    MORE("MORE", "More Tools")
}

data class AuroxTool(
    val id: String,
    val title: String,
    val shortTitle: String,
    val description: String,
    val category: ToolCategory,
    val route: String,
    val icon: ImageVector,
    val accentColor: Color,
    val keywords: List<String> = emptyList(),
    val isQuickAction: Boolean = false
)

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
    const val TOOL_COLOR = "tool_color"
    const val TOOL_CALCULATOR = "tool_calculator"
    const val TOOL_SECURITY = "tool_security"
    const val TOOL_ARCHIVE = "tool_archive"
}

object ToolRegistry {
    val allTools: List<AuroxTool> = listOf(
        AuroxTool(
            id = "image_toolkit",
            title = "Image Converter & Studio",
            shortTitle = "Image Tools",
            description = "Convert PNG/JPG/WebP, compress, resize, batch export to ZIP & compare.",
            category = ToolCategory.IMAGE,
            route = ToolRoutes.TOOL_IMAGE,
            icon = Icons.Rounded.Image,
            accentColor = Color(0xFF06B6D4),
            keywords = listOf("png", "jpg", "jpeg", "webp", "compress", "resize", "batch", "photo", "convert"),
            isQuickAction = true
        ),
        AuroxTool(
            id = "pdf_toolkit",
            title = "PDF Manager & Studio",
            shortTitle = "PDF Tools",
            description = "Merge, split, extract, rotate, delete, reorder, number, compress & inspect PDFs.",
            category = ToolCategory.PDF,
            route = ToolRoutes.TOOL_PDF,
            icon = Icons.Rounded.PictureAsPdf,
            accentColor = Color(0xFFEF4444),
            keywords = listOf("pdf", "merge", "split", "rotate", "extract", "images to pdf", "page numbers", "compress"),
            isQuickAction = true
        ),
        AuroxTool(
            id = "qr_generator",
            title = "QR Code Generator",
            shortTitle = "QR Studio",
            description = "Generate styled PNG & SVG QR codes for URL, Wi-Fi, vCard, SMS, Geo & Calendar.",
            category = ToolCategory.QR,
            route = ToolRoutes.TOOL_QR,
            icon = Icons.Rounded.QrCode2,
            accentColor = Color(0xFF6366F1),
            keywords = listOf("qr", "barcode", "wifi", "url", "vcard", "svg", "png", "batch"),
            isQuickAction = true
        ),
        AuroxTool(
            id = "text_toolkit",
            title = "Text Processing Suite",
            shortTitle = "Text Tools",
            description = "20 text tools: case, diff compare, sort, dedupe, find/replace, Base64, URL & clean.",
            category = ToolCategory.TEXT,
            route = ToolRoutes.TOOL_TEXT,
            icon = Icons.Rounded.TextFields,
            accentColor = Color(0xFF38BDF8),
            keywords = listOf("text", "uppercase", "lowercase", "word count", "diff", "compare", "sort", "base64", "lorem"),
            isQuickAction = true
        ),
        AuroxTool(
            id = "json_tools",
            title = "JSON Formatter & Tree",
            shortTitle = "JSON Studio",
            description = "Beautify, minify, validate syntax errors & explore collapsible JSON trees.",
            category = ToolCategory.DEVELOPER,
            route = ToolRoutes.TOOL_JSON,
            icon = Icons.Rounded.DataObject,
            accentColor = Color(0xFFF59E0B),
            keywords = listOf("json", "format", "minify", "validate", "tree", "beautify", "api"),
            isQuickAction = true
        ),
        AuroxTool(
            id = "dev_utilities",
            title = "Developer Utilities",
            shortTitle = "Dev Suite",
            description = "HTML/CSS/JS formatter, Hex/Base64/URL, UUID, Timestamps, Hashes & CSV viewer.",
            category = ToolCategory.DEVELOPER,
            route = ToolRoutes.TOOL_DEV,
            icon = Icons.Rounded.Code,
            accentColor = Color(0xFF8B5CF6),
            keywords = listOf("html", "css", "js", "javascript", "uuid", "hex", "timestamp", "csv", "hash", "url")
        ),
        AuroxTool(
            id = "archive_tools",
            title = "ZIP Archive Studio",
            shortTitle = "ZIP Tools",
            description = "Create ZIP archives from multiple files, inspect contents & safely extract.",
            category = ToolCategory.MORE,
            route = ToolRoutes.TOOL_ARCHIVE,
            icon = Icons.Rounded.FolderZip,
            accentColor = Color(0xFF14B8A6),
            keywords = listOf("zip", "archive", "extract", "compress", "unzip", "bundle")
        ),
        AuroxTool(
            id = "color_tools",
            title = "Color & Palette Lab",
            shortTitle = "Color Lab",
            description = "Convert HEX, RGB & HSL accurately and build harmonious color palettes.",
            category = ToolCategory.MORE,
            route = ToolRoutes.TOOL_COLOR,
            icon = Icons.Rounded.Palette,
            accentColor = Color(0xFFEC4899),
            keywords = listOf("color", "hex", "rgb", "hsl", "palette", "swatch", "design")
        ),
        AuroxTool(
            id = "calculator_suite",
            title = "Scientific & Unit Calc",
            shortTitle = "Calculator",
            description = "Standard, scientific trig/log math, percentage calculator & multi-unit converter.",
            category = ToolCategory.MORE,
            route = ToolRoutes.TOOL_CALCULATOR,
            icon = Icons.Rounded.Calculate,
            accentColor = Color(0xFF22C55E),
            keywords = listOf("calculator", "scientific", "percentage", "unit", "converter", "math", "temperature")
        ),
        AuroxTool(
            id = "security_tools",
            title = "Security & Hash Lab",
            shortTitle = "Security Lab",
            description = "Cryptographic passwords, random tokens, SHA-256 digests & text encoding.",
            category = ToolCategory.MORE,
            route = ToolRoutes.TOOL_SECURITY,
            icon = Icons.Rounded.Security,
            accentColor = Color(0xFF0EA5E9),
            keywords = listOf("password", "token", "sha256", "hash", "security", "encode", "decode")
        )
    )

    fun byId(id: String): AuroxTool? = allTools.firstOrNull { it.id == id }

    fun search(query: String): List<AuroxTool> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return allTools
        return allTools.filter { tool ->
            tool.title.lowercase().contains(q) ||
                tool.shortTitle.lowercase().contains(q) ||
                tool.description.lowercase().contains(q) ||
                tool.category.title.lowercase().contains(q) ||
                tool.keywords.any { it.contains(q) }
        }
    }
}
