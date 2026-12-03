package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.GlassStyle
import com.example.ui.theme.LocalAuroxColors
import com.example.ui.theme.SphereAmber
import com.example.ui.theme.SphereBlue
import com.example.ui.theme.SphereCoral
import com.example.ui.theme.SphereLime
import kotlin.random.Random

/**
 * Living Background behind everything:
 * - Faint aurora gradient (Accent A and B) drifting over 14s
 * - Four soft 3D-looking spheres (coral #ff7a6b, blue #5aa9ff, amber #ffc24d, lime #8ee36b),
 *   110 to 190dp, partly off-screen at the edges, 60% opacity, radial gradient with white specular
 *   highlight at 32%/28% and darker rim, drifting slowly (11s ease-in-out, alternate, ~25dp X, ~35dp Y).
 */
@Composable
fun LivingGlassBackground(
    modifier: Modifier = Modifier
) {
    val colors = LocalAuroxColors.current
    val animEnabled = colors.animationsEnabled
    val infinite = rememberInfiniteTransition(label = "living_bg")

    val sphereDrift1 by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (animEnabled) 1f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 11000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sphere_drift_1"
    )
    val sphereDrift2 by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (animEnabled) 0f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sphere_drift_2"
    )
    val auroraShift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (animEnabled) 1f else 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_shift"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawRect(color = colors.bgPrimary)

        val w = size.width
        val h = size.height
        val dx = 25.dp.toPx()
        val dy = 35.dp.toPx()

        // 1. Faint drifting Aurora gradient (Accent A and B)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.accentPrimary.copy(alpha = if (colors.isDark) 0.16f else 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * (0.25f + 0.35f * auroraShift), h * (0.18f + 0.2f * auroraShift)),
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = Offset(w * (0.25f + 0.35f * auroraShift), h * (0.18f + 0.2f * auroraShift))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    colors.accentSecondary.copy(alpha = if (colors.isDark) 0.17f else 0.14f),
                    Color.Transparent
                ),
                center = Offset(w * (0.78f - 0.3f * auroraShift), h * (0.68f - 0.22f * auroraShift)),
                radius = w * 0.9f
            ),
            radius = w * 0.9f,
            center = Offset(w * (0.78f - 0.3f * auroraShift), h * (0.68f - 0.22f * auroraShift))
        )

        // 2. Four soft 3D-looking spheres (coral, blue, amber, lime) partly off-screen at edges
        // Sphere 1: Coral (top-right edge, 180dp)
        draw3DSphere(
            baseColor = SphereCoral,
            center = Offset(
                x = w - 18.dp.toPx() + (sphereDrift1 - 0.5f) * dx,
                y = 115.dp.toPx() + (sphereDrift1 - 0.5f) * dy
            ),
            diameter = 180.dp.toPx(),
            alpha = 0.60f
        )

        // Sphere 2: Blue (upper-left edge, 165dp)
        draw3DSphere(
            baseColor = SphereBlue,
            center = Offset(
                x = 16.dp.toPx() + (sphereDrift2 - 0.5f) * dx,
                y = h * 0.34f + (sphereDrift1 - 0.5f) * dy
            ),
            diameter = 165.dp.toPx(),
            alpha = 0.60f
        )

        // Sphere 3: Amber (lower-right edge, 190dp)
        draw3DSphere(
            baseColor = SphereAmber,
            center = Offset(
                x = w - 24.dp.toPx() - (sphereDrift1 - 0.5f) * dx,
                y = h * 0.63f + (sphereDrift2 - 0.5f) * dy
            ),
            diameter = 190.dp.toPx(),
            alpha = 0.60f
        )

        // Sphere 4: Lime (bottom-left edge, 125dp)
        draw3DSphere(
            baseColor = SphereLime,
            center = Offset(
                x = 34.dp.toPx() + (sphereDrift1 - 0.5f) * dx,
                y = h - 108.dp.toPx() - (sphereDrift2 - 0.5f) * dy
            ),
            diameter = 125.dp.toPx(),
            alpha = 0.60f
        )
    }
}

private fun DrawScope.draw3DSphere(
    baseColor: Color,
    center: Offset,
    diameter: Float,
    alpha: Float
) {
    val radius = diameter / 2f
    val topLeftX = center.x - radius
    val topLeftY = center.y - radius
    // Specular highlight at 32% / 28% of the sphere's bounding box
    val specCenter = Offset(
        x = topLeftX + diameter * 0.32f,
        y = topLeftY + diameter * 0.28f
    )
    val darkRim = Color(
        red = (baseColor.red * 0.28f).coerceIn(0f, 1f),
        green = (baseColor.green * 0.28f).coerceIn(0f, 1f),
        blue = (baseColor.blue * 0.35f).coerceIn(0f, 1f),
        alpha = alpha
    )
    // Soft outer glow halo to simulate backdrop refraction through glass cards
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(baseColor.copy(alpha = alpha * 0.42f), Color.Transparent),
            center = center,
            radius = radius * 1.45f
        ),
        radius = radius * 1.45f,
        center = center
    )
    // Main 3D sphere body with white specular highlight and darker rim
    drawCircle(
        brush = Brush.radialGradient(
            colorStops = arrayOf(
                0.0f to Color.White.copy(alpha = alpha * 0.95f),
                0.22f to baseColor.copy(alpha = alpha),
                0.76f to baseColor.copy(alpha = alpha * 0.92f),
                1.0f to darkRim
            ),
            center = specCenter,
            radius = radius * 1.18f
        ),
        radius = radius,
        center = center
    )
}

// Precomputed noise grain points in normalized [0..1] coordinates for Frosted glass style
private val FrostedNoisePoints: List<Triple<Float, Float, Float>> by lazy {
    val rng = Random(42)
    List(180) {
        Triple(rng.nextFloat(), rng.nextFloat(), if (it % 2 == 0) 0.045f else -0.04f)
    }
}

/**
 * Shared & Switchable Glass Surface Modifier implementing the three styles:
 * - Frosted (default): blur 24 feel, tint 10% to 3%, rim highlight 0.22, fine noise grain overlay.
 * - Clear: blur 5 feel, tint 5% to 1%, strong bright rim 0.75 on top and left edges, faint dark rim on bottom, no grain.
 * - Blur: blur 42 feel, tint 15% to 8%, soft rim 0.10, no grain. Warm and smooth.
 * Plus optional radial tool colour tint (26%) from the top-left corner.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 26.dp,
    onClick: (() -> Unit)? = null,
    pressScale: Float = 0.97f,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    accentBorder: Color? = null,
    toolTint: Color? = null,
    styleOverride: GlassStyle? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = LocalAuroxColors.current
    val glassStyle = styleOverride ?: colors.glassStyle
    val shape = RoundedCornerShape(cornerRadius)

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) pressScale else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "glass_press_scale"
    )

    val textCol = colors.textPrimary
    val bgBase = colors.cardSurface

    val (tintStartAlpha, tintEndAlpha, rimAlpha) = when (glassStyle) {
        GlassStyle.FROSTED -> Triple(0.10f, 0.03f, 0.22f)
        GlassStyle.CLEAR -> Triple(0.05f, 0.01f, 0.75f)
        GlassStyle.BLUR -> Triple(0.15f, 0.08f, 0.10f)
    }
    val baseFillAlpha = when (glassStyle) {
        GlassStyle.FROSTED -> if (colors.isDark) 0.62f else 0.76f
        GlassStyle.CLEAR -> if (colors.isDark) 0.30f else 0.45f
        GlassStyle.BLUR -> if (colors.isDark) 0.78f else 0.88f
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (colors.isDark) 16.dp else 8.dp,
                shape = shape,
                ambientColor = Color.Black.copy(alpha = 0.65f),
                spotColor = Color.Black.copy(alpha = 0.65f)
            )
            .clip(shape)
            .drawWithCache {
                val safeW = size.width.coerceAtLeast(10f)
                val safeH = size.height.coerceAtLeast(10f)
                val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
                val diagFill = Brush.linearGradient(
                    colors = listOf(
                        textCol.copy(alpha = tintStartAlpha),
                        textCol.copy(alpha = tintEndAlpha)
                    ),
                    start = Offset.Zero,
                    end = Offset(safeW, safeH)
                )
                val radialToolBrush = toolTint?.let { tc ->
                    Brush.radialGradient(
                        colors = listOf(tc.copy(alpha = 0.26f), Color.Transparent),
                        center = Offset(0f, 0f),
                        radius = (maxOf(safeW, safeH) * 0.88f).coerceAtLeast(10f)
                    )
                }
                val borderBrush = when {
                    accentBorder != null -> Brush.linearGradient(
                        colors = listOf(
                            accentBorder.copy(alpha = 0.60f),
                            textCol.copy(alpha = 0.13f)
                        ),
                        start = Offset.Zero,
                        end = Offset(safeW, safeH)
                    )
                    glassStyle == GlassStyle.CLEAR -> Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to textCol.copy(alpha = 0.75f),
                            0.42f to textCol.copy(alpha = 0.32f),
                            0.75f to textCol.copy(alpha = 0.13f),
                            1.0f to Color.Black.copy(alpha = 0.42f)
                        ),
                        start = Offset.Zero,
                        end = Offset(safeW, safeH)
                    )
                    else -> Brush.linearGradient(
                        colorStops = arrayOf(
                            0.0f to textCol.copy(alpha = rimAlpha.coerceAtLeast(0.13f)),
                            0.4f to textCol.copy(alpha = 0.13f),
                            1.0f to textCol.copy(alpha = 0.10f)
                        ),
                        start = Offset.Zero,
                        end = Offset(safeW, safeH)
                    )
                }

                onDrawBehind {
                    if (size.width <= 2f || size.height <= 2f) return@onDrawBehind
                    // 1. Subsurface backdrop tint
                    drawRoundRect(
                        color = bgBase.copy(alpha = baseFillAlpha),
                        cornerRadius = cr
                    )
                    // 2. Translucent diagonal gradient of text colour over transparent
                    drawRoundRect(
                        brush = diagFill,
                        cornerRadius = cr
                    )
                    // 3. Optional tool radial tint (26%) from top-left corner
                    if (radialToolBrush != null) {
                        drawRoundRect(
                            brush = radialToolBrush,
                            cornerRadius = cr
                        )
                    }
                    // 4. Fine noise grain overlay for Frosted style (~30% perceptual grain)
                    if (glassStyle == GlassStyle.FROSTED) {
                        val dotRadius = 1.15.dp.toPx()
                        FrostedNoisePoints.forEach { (nx, ny, delta) ->
                            val c = if (delta > 0f) Color.White.copy(alpha = 0.032f)
                            else Color.Black.copy(alpha = 0.032f)
                            drawCircle(
                                color = c,
                                radius = dotRadius,
                                center = Offset(nx * size.width, ny * size.height)
                            )
                        }
                    }
                    // 5. Top inner specular highlight line
                    val topHighlightPad = cornerRadius.toPx() * 0.55f
                    if (size.width > topHighlightPad * 2 + 4f) {
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    textCol.copy(alpha = rimAlpha),
                                    Color.Transparent
                                ),
                                startX = topHighlightPad,
                                endX = size.width - topHighlightPad
                            ),
                            start = Offset(topHighlightPad, 1.2.dp.toPx()),
                            end = Offset(size.width - topHighlightPad, 1.2.dp.toPx()),
                            strokeWidth = if (glassStyle == GlassStyle.CLEAR) 1.6.dp.toPx() else 1.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    // 6. 1dp rim border
                    drawRoundRect(
                        brush = borderBrush,
                        cornerRadius = cr,
                        style = Stroke(width = if (glassStyle == GlassStyle.CLEAR) 1.35.dp.toPx() else 1.dp.toPx())
                    )
                }
            }
            .let {
                if (onClick != null) {
                    it.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else it
            }
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * 46dp gradient logo tile (Accent A to B) with a bold "A" glyph.
 */
@Composable
fun AuroxLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 46.dp
) {
    val colors = LocalAuroxColors.current
    val radius = size * 0.32f
    Box(
        modifier = modifier
            .size(size)
            .shadow(10.dp, RoundedCornerShape(radius), spotColor = colors.accentPrimary.copy(alpha = 0.45f))
            .clip(RoundedCornerShape(radius))
            .background(
                Brush.linearGradient(
                    colors = listOf(colors.accentPrimary, colors.accentSecondary),
                    start = Offset.Zero,
                    end = Offset(120f, 120f)
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.35f),
                shape = RoundedCornerShape(radius)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "A",
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.48f).sp
            ),
            color = Color(0xFF070A12)
        )
    }
}

/**
 * 46dp two-colour gradient icon tile with the tool's short glyph (Im, PDF, QR, Tt, {}, </>, Zip, Co, Σ).
 */
@Composable
fun AuroxToolGlyphTile(
    glyph: String,
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    fontSize: TextUnit = 16.sp
) {
    val radius = size * 0.34f
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.28f),
                        secondaryColor.copy(alpha = 0.14f)
                    ),
                    start = Offset.Zero,
                    end = Offset(110f, 110f)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.65f),
                        secondaryColor.copy(alpha = 0.25f)
                    )
                ),
                shape = RoundedCornerShape(radius)
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = glyph,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontSize = fontSize
            ),
            color = primaryColor,
            maxLines = 1
        )
    }
}

@Composable
fun AuroxIconBadge(
    icon: ImageVector,
    accentColor: Color,
    contentDescription: String?,
    size: Dp = 46.dp
) {
    val radius = size * 0.34f
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(radius))
            .background(
                Brush.linearGradient(
                    listOf(
                        accentColor.copy(alpha = 0.26f),
                        accentColor.copy(alpha = 0.10f)
                    )
                )
            )
            .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(radius)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = accentColor,
            modifier = Modifier.size(size * 0.50f)
        )
    }
}

/**
 * Animated Star Toggle: turns amber (#ffc857), scales 1.25 and rotates 72° with a springy overshoot.
 */
@Composable
fun AuroxStarButton(
    isFavorite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuroxColors.current
    var triggerCount by remember { mutableFloatStateOf(0f) }

    val scale by animateFloatAsState(
        targetValue = if (isFavorite) 1.25f else 1f,
        animationSpec = spring(
            dampingRatio = 0.42f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "star_scale"
    )
    val rotation by animateFloatAsState(
        targetValue = if (isFavorite) 72f + triggerCount * 72f else 0f,
        animationSpec = spring(
            dampingRatio = 0.48f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "star_rotation"
    )

    GlassCard(
        cornerRadius = 50.dp,
        contentPadding = PaddingValues(10.dp),
        onClick = {
            if (!isFavorite) triggerCount += 1f
            onToggle()
        },
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag("tool_favorite_button")
    ) {
        Icon(
            imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
            contentDescription = if (isFavorite) "Remove from favorites" else "Pin to favorites",
            tint = if (isFavorite) Color(0xFFFFC857) else colors.textSecondary,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    rotationZ = rotation
                }
        )
    }
}

/**
 * Full-width or inline inverted pill button (text colour background, bg colour text).
 */
@Composable
fun AuroxPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    testTagName: String = "primary_action_button"
) {
    val colors = LocalAuroxColors.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (enabled && isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "btn_scale"
    )

    val containerBg = if (enabled) colors.textPrimary else colors.textPrimary.copy(alpha = 0.28f)
    val contentFg = if (enabled) colors.bgPrimary else colors.bgPrimary.copy(alpha = 0.55f)

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .height(48.dp)
            .clip(CircleShape)
            .background(containerBg)
            .let {
                if (enabled) {
                    it.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else it
            }
            .padding(horizontal = 20.dp)
            .testTag(testTagName),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = contentFg, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = contentFg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Glass pill button for secondary actions.
 */
@Composable
fun AuroxGlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tintColor: Color? = null,
    enabled: Boolean = true,
    testTagName: String? = null
) {
    val colors = LocalAuroxColors.current
    val fg = tintColor ?: colors.textPrimary
    GlassCard(
        cornerRadius = 50.dp,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        onClick = if (enabled) onClick else null,
        accentBorder = tintColor,
        modifier = modifier.let { if (testTagName != null) it.testTag(testTagName) else it }
    ) {
        Row(
            modifier = Modifier.align(Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) fg else fg.copy(alpha = 0.45f),
                maxLines = 1
            )
        }
    }
}

/**
 * Filter / Category Chip:
 * Active chip is an inverted pill (text colour background, bg colour text).
 * Inactive chip is a translucent glass pill.
 */
@Composable
fun AuroxFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuroxColors.current
    if (selected) {
        Box(
            modifier = modifier
                .height(38.dp)
                .clip(CircleShape)
                .background(colors.textPrimary)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = colors.bgPrimary
            )
        }
    } else {
        GlassCard(
            cornerRadius = 50.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 9.dp),
            onClick = onClick,
            modifier = modifier.height(38.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = colors.textSecondary
            )
        }
    }
}

/**
 * Glass Segmented Control with a sliding accent/glass pill (400ms spring).
 */
@Composable
fun <T> AuroxSegmentedControl(
    options: List<T>,
    selectedOption: T,
    labelSelector: (T) -> String,
    onOptionSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    useAccentIndicator: Boolean = false
) {
    val colors = LocalAuroxColors.current
    val selectedIndex = options.indexOf(selectedOption).coerceAtLeast(0)
    val count = options.size.coerceAtLeast(1)

    GlassCard(
        modifier = modifier.fillMaxWidth().height(46.dp),
        cornerRadius = 50.dp,
        contentPadding = PaddingValues(4.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val segmentWidth = maxWidth / count
            val indicatorOffset by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.72f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "seg_offset"
            )

            // Sliding indicator pill
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(
                        if (useAccentIndicator) {
                            Brush.horizontalGradient(
                                listOf(
                                    colors.accentPrimary.copy(alpha = 0.28f),
                                    colors.accentSecondary.copy(alpha = 0.24f)
                                )
                            )
                        } else {
                            Brush.horizontalGradient(
                                listOf(
                                    colors.textPrimary.copy(alpha = 0.18f),
                                    colors.textPrimary.copy(alpha = 0.12f)
                                )
                            )
                        }
                    )
                    .border(
                        1.dp,
                        if (useAccentIndicator) colors.accentPrimary.copy(alpha = 0.55f)
                        else colors.textPrimary.copy(alpha = 0.24f),
                        CircleShape
                    )
            )

            Row(modifier = Modifier.fillMaxSize()) {
                options.forEach { opt ->
                    val isSelected = opt == selectedOption
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .clickable { onOptionSelected(opt) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = labelSelector(opt),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                            ),
                            color = if (isSelected) colors.textPrimary else colors.textSecondary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/**
 * Springy Toggle: 50x30dp track, 24dp thumb with spring overshoot.
 */
@Composable
fun AuroxSpringSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuroxColors.current
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 3.dp,
        animationSpec = spring(
            dampingRatio = 0.52f,
            stiffness = Spring.StiffnessMedium
        ),
        label = "switch_thumb"
    )
    val thumbScale by animateFloatAsState(
        targetValue = if (checked) 1.05f else 0.95f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "switch_scale"
    )

    Box(
        modifier = modifier
            .size(width = 50.dp, height = 30.dp)
            .clip(CircleShape)
            .background(
                if (checked) {
                    Brush.horizontalGradient(listOf(colors.accentPrimary, colors.accentSecondary))
                } else {
                    Brush.horizontalGradient(
                        listOf(
                            colors.textPrimary.copy(alpha = 0.12f),
                            colors.textPrimary.copy(alpha = 0.08f)
                        )
                    )
                }
            )
            .border(
                width = 1.dp,
                color = if (checked) colors.accentPrimary.copy(alpha = 0.65f) else colors.textPrimary.copy(alpha = 0.16f),
                shape = CircleShape
            )
            .clickable { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = thumbOffset)
                .size(24.dp)
                .graphicsLayer {
                    scaleX = thumbScale
                    scaleY = thumbScale
                }
                .shadow(4.dp, CircleShape)
                .clip(CircleShape)
                .background(if (checked) Color(0xFF070A12) else colors.textPrimary)
        )
    }
}

@Composable
fun AuroxToolTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    isFavorite: Boolean? = null,
    onToggleFavorite: (() -> Unit)? = null,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val colors = LocalAuroxColors.current
    val tool = com.example.model.ToolRegistry.allTools.firstOrNull {
        it.title.equals(title, ignoreCase = true) || title.contains(it.shortTitle, ignoreCase = true)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Back pill
            GlassCard(
                cornerRadius = 50.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("tool_back_button")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Back",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.textPrimary
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isFavorite != null && onToggleFavorite != null) {
                    AuroxStarButton(isFavorite = isFavorite, onToggle = onToggleFavorite)
                }
                if (trailingAction != null) trailingAction()
            }
        }

        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (tool != null) {
                AuroxToolGlyphTile(
                    glyph = tool.glyph,
                    primaryColor = tool.accentColor,
                    secondaryColor = tool.secondaryColor,
                    size = 48.dp
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "$subtitle · Runs on your device. Nothing is uploaded.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun AuroxSectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuroxColors.current
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = colors.textPrimary
        )
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelLarge,
                color = colors.accentPrimary,
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
fun AuroxStatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    pulsing: Boolean = false
) {
    val colors = LocalAuroxColors.current
    val infinite = rememberInfiniteTransition(label = "status_pulse")
    val pulseAlpha by infinite.animateFloat(
        initialValue = 1f,
        targetValue = if (pulsing && colors.animationsEnabled) 0.25f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot_pulse"
    )

    GlassCard(
        modifier = modifier,
        cornerRadius = 50.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        accentBorder = color.copy(alpha = 0.45f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = pulseAlpha))
            )
            Spacer(Modifier.width(7.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.textPrimary
            )
        }
    }
}

/**
 * Dashed drop zone ("Choose files to start") for Tool Sheets.
 */
@Composable
fun AuroxDashedDropZone(
    title: String = "Choose files to start",
    subtitle: String = "Tap to select local files · Processed 100% on-device",
    accentColor: Color = LocalAuroxColors.current.accentPrimary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuroxColors.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(colors.textPrimary.copy(alpha = 0.04f))
            .drawBehind {
                val stroke = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(
                        floatArrayOf(10.dp.toPx(), 8.dp.toPx()), 0f
                    )
                )
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.55f),
                    cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                    style = stroke
                )
            }
            .clickable(onClick = onClick)
            .padding(vertical = 22.dp, horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textPrimary
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Rotating 4-point gem in an accent gradient (6s slow continuous rotation) for Favorites empty state.
 */
@Composable
fun AuroxRotatingGemEmptyState(
    title: String = "Nothing pinned yet",
    subtitle: String = "Tap ★ on any tool to pin it here.",
    actionLabel: String? = "Browse tools",
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val colors = LocalAuroxColors.current
    val infinite = rememberInfiniteTransition(label = "gem_rot")
    val angle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = if (colors.animationsEnabled) 360f else 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = CubicBezierEasing(0.4f, 0.0f, 0.6f, 1.0f)),
            repeatMode = RepeatMode.Restart
        ),
        label = "gem_angle"
    )

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(
                modifier = Modifier
                    .size(72.dp)
                    .graphicsLayer { rotationZ = angle }
            ) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val outer = size.minDimension * 0.46f
                val inner = outer * 0.34f
                val path = Path().apply {
                    moveTo(cx, cy - outer)
                    lineTo(cx + inner, cy - inner)
                    lineTo(cx + outer, cy)
                    lineTo(cx + inner, cy + inner)
                    lineTo(cx, cy + outer)
                    lineTo(cx - inner, cy + inner)
                    lineTo(cx - outer, cy)
                    lineTo(cx - inner, cy - inner)
                    close()
                }
                drawPath(
                    path = path,
                    brush = Brush.linearGradient(
                        colors = listOf(colors.accentPrimary, colors.accentSecondary)
                    )
                )
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.45f),
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(18.dp))
                AuroxPrimaryButton(
                    text = actionLabel,
                    onClick = onAction
                )
            }
        }
    }
}

@Composable
fun AuroxEmptyState(
    title: String,
    message: String,
    @DrawableRes illustrationRes: Int = R.drawable.img_empty_spark_1796211630314,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    AuroxRotatingGemEmptyState(
        title = title,
        subtitle = message,
        actionLabel = actionLabel,
        onAction = onAction,
        modifier = modifier
    )
}

@Composable
fun AuroxConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    destructive: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalAuroxColors.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.cardElevated,
        titleContentColor = colors.textPrimary,
        textContentColor = colors.textSecondary,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (destructive) colors.error else colors.textPrimary,
                    contentColor = colors.bgPrimary
                )
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.textSecondary)
            }
        }
    )
}

@Composable
fun LivingGlassBackground(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.fillMaxSize()) {
        LivingGlassBackground(modifier = Modifier.fillMaxSize())
        content()
    }
}

@Composable
fun AuroxToolGlyphTile(
    glyph: String,
    colorA: Color,
    colorB: Color,
    size: Dp = 46.dp,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 16.sp
) {
    AuroxToolGlyphTile(
        glyph = glyph,
        primaryColor = colorA,
        secondaryColor = colorB,
        modifier = modifier,
        size = size,
        fontSize = fontSize
    )
}

@Composable
fun AuroxGlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    isDestructive: Boolean = false
) {
    val colors = LocalAuroxColors.current
    val tint = when {
        isDestructive -> Color(0xFFFF7A7A)
        isPrimary -> colors.accentPrimary
        else -> null
    }
    AuroxGlassPillButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        tintColor = tint
    )
}

@Composable
fun AuroxSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    useAccentIndicator: Boolean = false
) {
    val safeIdx = selectedIndex.coerceIn(0, (options.size - 1).coerceAtLeast(0))
    val selectedOption = options.getOrElse(safeIdx) { "" }
    AuroxSegmentedControl(
        options = options,
        selectedOption = selectedOption,
        labelSelector = { it },
        onOptionSelected = { chosen ->
            val idx = options.indexOf(chosen)
            if (idx >= 0) onSelect(idx)
        },
        modifier = modifier,
        useAccentIndicator = useAccentIndicator
    )
}

@Composable
fun AuroxStatusPill(
    text: String,
    color: Color,
    pulsing: Boolean,
    modifier: Modifier = Modifier
) {
    AuroxStatusPill(
        label = text,
        color = color,
        modifier = modifier,
        pulsing = pulsing
    )
}

