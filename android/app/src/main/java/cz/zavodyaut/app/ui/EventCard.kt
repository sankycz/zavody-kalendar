package cz.zavodyaut.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.zavodyaut.app.model.Fmt
import cz.zavodyaut.app.model.OrganizerFlag
import cz.zavodyaut.app.model.RaceEvent
import cz.zavodyaut.app.model.color
import cz.zavodyaut.app.model.label
import kotlinx.coroutines.delay

/** The star: gold and with a little bounce when on. */
@Composable
fun FavoriteButton(on: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    var bounce by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        if (bounce) 1.35f else 1f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium), label = "star",
        finishedListener = { bounce = false },
    )
    IconButton(
        onClick = {
            haptics.performHapticFeedback(if (on) HapticFeedbackType.TextHandleMove else HapticFeedbackType.LongPress)
            bounce = !on
            onToggle()
        },
        modifier = modifier,
    ) {
        AnimatedContent(on, transitionSpec = { scaleIn() togetherWith scaleOut() }, label = "star") { isOn ->
            Icon(
                if (isOn) Icons.Filled.Star else Icons.Filled.StarBorder,
                contentDescription = if (isOn) "Odebrat z oblíbených" else "Přidat do oblíbených",
                tint = if (isOn) Brand.gold else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.graphicsLayer { scaleX = scale; scaleY = scale },
            )
        }
    }
}

/** Day, month and weekday in the discipline's colour. */
@Composable
fun DateBlock(from: String, to: String?, color: Color) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(60.dp)
            .clip(shape)
            .background(color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = 0.25f), shape)
            .padding(vertical = 8.dp),
    ) {
        Text(Fmt.monthShort(from).uppercase(), color = color, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp)
        Text(Fmt.dayNumber(from), fontSize = 28.sp, fontWeight = FontWeight.Black, lineHeight = 30.sp)
        Text(Fmt.weekdays(from, to), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun EventCard(
    event: RaceEvent,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    modifier: Modifier = Modifier,
    distanceKm: Double? = null,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .glassCard(tint = event.discipline.color)
            .alpha(if (event.isCancelled) 0.72f else 1f)
            .padding(14.dp),
    ) {
        DateBlock(event.dateFrom, event.dateTo, event.discipline.color)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.Top) {
                Text(
                    event.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (event.isCancelled) TextDecoration.LineThrough else null,
                    maxLines = 3, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(top = 2.dp),
                )
                FavoriteButton(isFavorite, onToggleFavorite, Modifier.offset(x = 10.dp, y = (-10).dp).size(44.dp))
            }
            if (distanceKm != null) {
                IconLine(Icons.Filled.MyLocation, "${Fmt.distance(distanceKm)} · ${event.locationName ?: event.region ?: ""}", Brand.accent, bold = true)
            } else {
                event.placeLine?.let { IconLine(Icons.Filled.Place, it, MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DisciplinePill(event.discipline)
                LevelPill(event.level)
            }
            StatusLine(event)
        }
    }
}

@Composable
fun IconLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Color, bold: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
        Text(
            text, color = color, style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.SemiBold else null, maxLines = 1, overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun StatusLine(event: RaceEvent) {
    val flag = event.flag
    when {
        event.isCancelled -> IconLine(
            Icons.Filled.Cancel, if (flag == OrganizerFlag.Cancelled) flag.label else "Zrušeno", Color(0xFFDC2626), bold = true,
        )
        flag != null -> IconLine(Icons.Filled.Warning, flag.label, Brand.orange, bold = true)
        else -> Fmt.relativeDay(event.dateFrom, event.dateTo)?.let { rel ->
            Text(
                rel.uppercase(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 0.6.sp,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(Brand.racing).padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

/** Big card on top of the list: the nearest favorite (else the nearest race) with a countdown. */
@Composable
fun NextRaceCard(event: RaceEvent, isFavorite: Boolean, modifier: Modifier = Modifier) {
    val days = Fmt.daysUntil(event.dateFrom)
    // Light sweeping across the card once it appears.
    var shine by remember { mutableStateOf(false) }
    val sweep by animateFloatAsState(if (shine) 1.4f else -0.4f, androidx.compose.animation.core.tween(1400, 500), label = "shine")
    LaunchedEffect(Unit) { delay(50); shine = true }
    val shape = RoundedCornerShape(26.dp)
    Box(
        modifier
            .fillMaxWidth()
            .glassCard(26, Brand.accent)
            .clip(shape)
            .background(Brush.linearGradient(listOf(event.discipline.color, Brand.accent, Brand.accent2))),
    ) {
        Checkered(Modifier.matchParentSize())
        Box(
            Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Transparent, (sweep - 0.15f).coerceIn(0f, 1f) to Color.Transparent,
                        sweep.coerceIn(0f, 1f) to Color.White.copy(alpha = 0.28f),
                        (sweep + 0.15f).coerceIn(0f, 1f) to Color.Transparent, 1f to Color.Transparent,
                    ),
                ),
        )
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(18.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                Text(
                    if (isFavorite) "TVŮJ DALŠÍ ZÁVOD" else "NEJBLIŽŠÍ ZÁVOD",
                    color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.2.sp,
                )
                Text(event.name, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, lineHeight = 26.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                IconLine(
                    Icons.Filled.CalendarMonth,
                    "${Fmt.dateRange(event.dateFrom, event.dateTo)} · ${event.locationName ?: event.region ?: ""}",
                    Color.White.copy(alpha = 0.9f),
                )
                DisciplinePill(event.discipline, onColor = true)
            }
            Spacer(Modifier.width(12.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = 70.dp)) {
                Text(if (days > 0) "$days" else "🏁", color = Color.White, fontSize = 44.sp, fontWeight = FontWeight.Black)
                Text(
                    if (days > 0) Fmt.daysWord(days) else if (days == 0) "dnes" else "jede se",
                    color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}
