package cz.zavodyaut.app.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.zavodyaut.app.model.Discipline
import cz.zavodyaut.app.model.Fmt
import cz.zavodyaut.app.model.Level
import cz.zavodyaut.app.model.color
import cz.zavodyaut.app.model.icon
import cz.zavodyaut.app.model.label
import java.time.Instant
import kotlin.math.cos
import kotlin.math.sin

/** Brand colours, the same as the web and the iOS app (ios/…/UI/Theme.swift). */
object Brand {
    val accent = Color(0xFFE11D2E)
    val accent2 = Color(0xFFFF7A18)
    val ink = Color(0xFF0B0D14)
    val gold = Color(0xFFFFC53D)
    val orange = Color(0xFFF97316)
    val green = Color(0xFF16A34A)
    val blue = Color(0xFF2563EB)
    val teal = Color(0xFF0D9488)
    val racing = Brush.linearGradient(listOf(accent, accent2))
}

private val Light = lightColorScheme(
    primary = Brand.accent,
    onPrimary = Color.White,
    secondary = Brand.accent2,
    background = Color(0xFFEEF0F5),
    surface = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF6F7FA),
    onSurface = Color(0xFF111318),
    onSurfaceVariant = Color(0xFF5A5F6B),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFFF4757),
    onPrimary = Color.White,
    secondary = Brand.accent2,
    background = Color(0xFF06070B),
    surface = Color(0xFF12141B),
    surfaceContainer = Color(0xFF181B24),
    onSurface = Color(0xFFEEF0F5),
    onSurfaceVariant = Color(0xFF9AA0AD),
)

@Composable
fun ZavodyTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light) {
        // The screens sit on a transparent Scaffold, which has no matching text colour of its own:
        // without this default, text stays black in dark mode too.
        CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface, content = content)
    }
}

/** Frosted card: translucent surface, a light rim and a soft tinted shadow. */
@Composable
fun Modifier.glassCard(radius: Int = 22, tint: Color? = null): Modifier {
    val dark = isSystemInDarkTheme()
    val shape = RoundedCornerShape(radius.dp)
    return this
        .shadow(elevation = 10.dp, shape = shape, ambientColor = tint ?: Color.Black, spotColor = (tint ?: Color.Black).copy(alpha = 0.35f))
        .clip(shape)
        .background(MaterialTheme.colorScheme.surface.copy(alpha = if (dark) 0.82f else 0.9f))
        .border(1.dp, Color.White.copy(alpha = if (dark) 0.12f else 0.7f), shape)
}

/** Moving colour behind the cards (the web's drifting orbs). */
@Composable
fun RacingBackground(modifier: Modifier = Modifier) {
    val dark = isSystemInDarkTheme()
    val base = if (dark) Color(0xFF06070B) else Color(0xFFEEF0F5)
    val o = if (dark) 0.38f else 0.26f
    val t by rememberInfiniteTransition(label = "bg").animateFloat(
        initialValue = 0f, targetValue = (2 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(60_000, easing = LinearEasing), RepeatMode.Restart), label = "t",
    )
    Canvas(modifier.fillMaxSize().background(base)) {
        val orbs = listOf(
            Triple(Color(0xFFFF2D55), Offset(0.1f + 0.08f * sin(t), 0.08f + 0.05f * cos(t)), 0.75f),
            Triple(Color(0xFF3B82F6), Offset(0.95f + 0.06f * cos(t * 2), 0.15f + 0.08f * sin(t)), 0.65f),
            Triple(Color(0xFF8B5CF6), Offset(0.9f + 0.05f * sin(t * 3), 0.6f + 0.08f * cos(t * 2)), 0.55f),
            Triple(Color(0xFFFF8A00), Offset(0.05f + 0.06f * cos(t), 0.95f + 0.04f * sin(t * 2)), 0.7f),
        )
        for ((c, p, r) in orbs) {
            val center = Offset(p.x * size.width, p.y * size.height)
            drawCircle(Brush.radialGradient(listOf(c.copy(alpha = o), Color.Transparent), center, r * size.width), r * size.width, center)
        }
    }
}

/** Tinted capsule: discipline or level. */
@Composable
fun Pill(text: String, color: Color, icon: ImageVector? = null, onColor: Boolean = false) {
    val shape = RoundedCornerShape(50)
    val fg = if (onColor) Color.White else color
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(shape)
            .background(if (onColor) Color.White.copy(alpha = 0.2f) else color.copy(alpha = 0.14f))
            .border(1.dp, if (onColor) Color.White.copy(alpha = 0.25f) else color.copy(alpha = 0.3f), shape)
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        if (icon != null) Icon(icon, null, tint = fg, modifier = Modifier.size(14.dp))
        Text(text, color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun DisciplinePill(d: Discipline, onColor: Boolean = false) = Pill(d.label, d.color, d.icon, onColor)

@Composable
fun LevelPill(l: Level, onColor: Boolean = false) = Pill(l.label, l.color, null, onColor)

/** "Bez signálu · uložená data z …" */
@Composable
fun OfflineBadge(since: Instant) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(Brand.orange.copy(alpha = 0.18f))
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Icon(Icons.Filled.WifiOff, null, tint = Brand.orange, modifier = Modifier.size(16.dp))
        Text(
            "Bez signálu · uložená data z ${Fmt.formatTimestamp(since)}",
            color = Brand.orange, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        )
    }
}

/** Finish-flag checkers for backgrounds. */
@Composable
fun Checkered(modifier: Modifier = Modifier, square: Float = 36f, alpha: Float = 0.09f) {
    Canvas(modifier) {
        val cols = (size.width / square).toInt() + 1
        val rows = (size.height / square).toInt() + 1
        for (r in 0 until rows) for (c in 0 until cols) if ((r + c) % 2 == 0) {
            drawRect(Color.White.copy(alpha = alpha), Offset(c * square, r * square), androidx.compose.ui.geometry.Size(square, square))
        }
    }
}

/** A box with a shape and a background brush, used for hero cards. */
@Composable
fun GradientBox(brush: Brush, shape: Shape, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(modifier.clip(shape).background(brush)) { content() }
}
