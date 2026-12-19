package cz.zavodyaut.app.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.zavodyaut.app.data.AppModel
import cz.zavodyaut.app.data.Fetched
import cz.zavodyaut.app.data.Handoff
import cz.zavodyaut.app.model.EventDetail
import cz.zavodyaut.app.model.EventLink
import cz.zavodyaut.app.model.Fmt
import cz.zavodyaut.app.model.OrganizerFlag
import cz.zavodyaut.app.model.RaceEvent
import cz.zavodyaut.app.model.StageInfo
import cz.zavodyaut.app.model.StagesInfo
import cz.zavodyaut.app.model.color
import cz.zavodyaut.app.model.icon
import cz.zavodyaut.app.model.label
import kotlinx.coroutines.delay

/**
 * Race detail: everything the calendar knows, where to go, closed roads and stages,
 * documents for spectators and the sources. Swiping left/right goes to the next/previous
 * race of the list (ios/…/UI/EventDetailView.swift).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailScreen(model: AppModel, id: String, onBack: () -> Unit) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    // Pages: the races of the list in order; a race not in the list (an old link) stands alone.
    val ids = remember(model.events, id) {
        model.events.map { it.id }.takeIf { id in it } ?: listOf(id)
    }
    val pager = rememberPagerState(initialPage = ids.indexOf(id).coerceAtLeast(0)) { ids.size }
    val currentId = ids.getOrElse(pager.currentPage) { id }
    val current = model.event(currentId)
    var lastPage by remember { mutableIntStateOf(pager.currentPage) }
    LaunchedEffect(pager.currentPage) {
        if (pager.currentPage != lastPage) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        lastPage = pager.currentPage
    }

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(current?.name ?: "Závod", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Zpět") } },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            actions = {
                current?.let { e ->
                    IconButton(onClick = { Handoff.share(context, e) }) { Icon(Icons.Filled.Share, "Sdílet") }
                    FavoriteButton(model.isFavorite(e.id), { model.toggleFavorite(e) })
                }
            },
        )
        HorizontalPager(state = pager, beyondViewportPageCount = 0, key = { ids[it] }, modifier = Modifier.fillMaxSize()) { page ->
            val pageId = ids[page]
            DetailPage(
                model, pageId,
                prev = ids.getOrNull(page - 1)?.let(model::event),
                next = ids.getOrNull(page + 1)?.let(model::event),
                onCalendarMissing = { Toast.makeText(context, "Není nainstalovaný žádný kalendář.", Toast.LENGTH_SHORT).show() },
            )
        }
    }
}

@Composable
private fun DetailPage(model: AppModel, id: String, prev: RaceEvent?, next: RaceEvent?, onCalendarMissing: () -> Unit) {
    var fetched by remember(id) { mutableStateOf<Fetched<EventDetail>?>(null) }
    var error by remember(id) { mutableStateOf<String?>(null) }
    var attempt by remember(id) { mutableIntStateOf(0) }
    LaunchedEffect(id, attempt) {
        error = null
        try {
            fetched = model.api.get("/api/events/$id", EventDetail.serializer())
        } catch (e: Exception) {
            if (fetched == null) error = e.message ?: "Bez připojení k internetu."
        }
    }
    var appeared by remember(id) { mutableStateOf(false) }
    LaunchedEffect(id) { delay(30); appeared = true }

    val detail = fetched?.value
    val summary = detail?.summary ?: model.event(id)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.widthIn(max = 760.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
        ) {
            if (prev != null || next != null) SwipeHint(prev, next)
            summary?.let { Reveal(appeared, 0) { DetailHero(it) } }
            fetched?.savedAt?.let { OfflineBadge(it) }
            when {
                detail != null -> Content(model, detail, appeared, onCalendarMissing)
                error != null -> Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(top = 24.dp),
                ) {
                    Icon(Icons.Filled.WifiOff, null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("Závod se nepodařilo načíst", fontWeight = FontWeight.Bold)
                    Text(error ?: "", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = { attempt++ }) { Text("Zkusit znovu") }
                }
                else -> Box(Modifier.fillMaxWidth().padding(top = 40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Brand.accent)
                }
            }
        }
    }
}

/** Enter animation: rises and fades in, one after another by `index`. */
@Composable
private fun Reveal(visible: Boolean, index: Int, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(androidx.compose.animation.core.tween(350, delayMillis = index.coerceAtMost(10) * 50)) +
            slideInVertically(spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessLow)) { it / 6 },
    ) { content() }
}

/** "‹ previous · next ›" above the header: a hint that the detail can be swiped. */
@Composable
private fun SwipeHint(prev: RaceEvent?, next: RaceEvent?) {
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            if (prev != null) {
                Icon(Icons.Filled.ChevronLeft, null, tint = muted, modifier = Modifier.size(16.dp))
                Text(prev.name, color = muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End, modifier = Modifier.weight(1f)) {
            if (next != null) {
                Text(next.name, color = muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Icon(Icons.Filled.ChevronRight, null, tint = muted, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun Content(model: AppModel, e: EventDetail, appeared: Boolean, onCalendarMissing: () -> Unit) {
    val context = LocalContext.current
    val s = e.summary
    Warnings(e)
    Reveal(appeared, 2) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (s.lat != null && s.lng != null) {
                ActionTile("Navigovat", Icons.Filled.DirectionsCar, Brand.accent, Modifier.weight(1f)) {
                    Handoff.navigate(context, s.lat, s.lng)
                }
            }
            if (!s.isCancelled) {
                ActionTile("Do kalendáře", Icons.Filled.CalendarMonth, Brand.blue, Modifier.weight(1f)) {
                    if (!Handoff.addToCalendar(context, e)) onCalendarMissing()
                }
            }
            e.websiteUrl?.let { web ->
                ActionTile("Web", Icons.Filled.Language, Brand.teal, Modifier.weight(1f)) { Handoff.open(context, web) }
            }
        }
    }
    if (s.hasPoint) {
        Reveal(appeared, 3) {
            Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(22.dp))) {
                RaceMap(listOf(s), Modifier.fillMaxSize(), tone = model.mapTone, interactive = false)
                if (s.venue == null) {
                    Text(
                        "Poloha je střed obce, trať může být jinde.",
                        fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                            .clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.surface.copy(alpha = 0.9f))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }
        }
    }
    Reveal(appeared, 4) {
        Card("Přehled") {
            InfoRow(Icons.Filled.CalendarMonth, "Termín", Fmt.longDateRange(e.dateFrom, e.dateTo))
            e.venue?.let { InfoRow(Icons.Filled.SportsScore, "Trať", it) }
            e.locationName?.let { InfoRow(Icons.Filled.Place, "Obec", it) }
            e.region?.let { InfoRow(Icons.Filled.Map, "Kraj", it) }
            e.series?.let { InfoRow(Icons.Filled.EmojiEvents, "Seriál", it) }
            e.organizer?.let { InfoRow(Icons.Filled.Groups, "Pořadatel", it) }
        }
    }
    if (s.warnsClosedRoads) Reveal(appeared, 5) { Closures(e) }
    val links = e.links.orEmpty()
    if (links.isNotEmpty()) Reveal(appeared, 6) { SpectatorLinks(links) }
    e.description?.takeIf { it.isNotBlank() }?.let { text ->
        Reveal(appeared, 7) { Card("O závodě") { SelectionContainer { Text(text) } } }
    }
    Reveal(appeared, 8) {
        Card("Zdroje") {
            for (src in e.sources) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().clickable { Handoff.open(context, src.url) }.padding(vertical = 4.dp),
                ) {
                    Icon(Icons.Filled.Link, null, tint = Brand.accent, modifier = Modifier.size(18.dp))
                    Text(src.name, color = Brand.accent, style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (e.updatedAt.isNotEmpty()) {
                Text("Aktualizováno ${Fmt.formatTimestamp(e.updatedAt)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    Text(
        "Údaje pocházejí z veřejných kalendářů a webů pořadatelů. Aktuální stav vždy ověřte u pořadatele.",
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
    )
}

@Composable
private fun Warnings(e: EventDetail) {
    val s = e.summary
    val flag = s.flag
    val check = e.organizerCheck
    when {
        s.isCancelled -> Banner(
            Icons.Filled.Cancel, Color(0xFFDC2626),
            if (flag == OrganizerFlag.Cancelled) flag.label else "Závod je zrušený", check?.notice,
        )
        flag != null && check != null -> Banner(
            Icons.Filled.Warning, Brand.orange, flag.label,
            listOfNotNull(check.dateFrom?.let { "Pořadatel uvádí ${Fmt.dateRange(it, check.dateTo)}." }, check.notice).joinToString(" "),
        )
        !check?.notice.isNullOrBlank() -> Banner(Icons.Filled.Info, Brand.blue, "Od pořadatele", check?.notice)
    }
}

@Composable
private fun Banner(icon: ImageVector, color: Color, title: String, text: String?) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().clip(shape).background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.35f), shape).padding(16.dp),
    ) {
        Icon(icon, null, tint = color)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, fontWeight = FontWeight.Bold)
            if (!text.isNullOrBlank()) Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun DetailHero(event: RaceEvent) {
    val shape = RoundedCornerShape(28.dp)
    val white = Color.White.copy(alpha = 0.92f)
    Box(
        Modifier.fillMaxWidth().glassCard(28, event.discipline.color).clip(shape)
            .background(Brush.linearGradient(listOf(event.discipline.color, Brand.accent.copy(alpha = 0.9f), Brand.ink))),
    ) {
        Checkered(Modifier.matchParentSize(), square = 30f, alpha = 0.06f)
        Icon(
            event.discipline.icon, null, tint = Color.White.copy(alpha = 0.1f),
            modifier = Modifier.align(Alignment.TopEnd).size(130.dp).offset(x = 18.dp, y = 30.dp).rotate(-12f),
        )
        Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(20.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                DisciplinePill(event.discipline, onColor = true)
                LevelPill(event.level, onColor = true)
            }
            Text(
                event.name, color = Color.White, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Black,
                textDecoration = if (event.isCancelled) TextDecoration.LineThrough else null,
            )
            IconLine(Icons.Filled.CalendarMonth, Fmt.longDateRange(event.dateFrom, event.dateTo), white)
            event.placeLine?.let { IconLine(Icons.Filled.Place, it, white) }
            if (!event.isCancelled) Fmt.relativeDay(event.dateFrom, event.dateTo)?.let { rel ->
                Text(
                    rel.uppercase(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 0.8.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.22f)).padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun Card(title: String, content: @Composable () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().glassCard().padding(16.dp),
    ) {
        Text(title.uppercase(), fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        content()
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = Brand.accent, modifier = Modifier.size(22.dp).padding(top = 2.dp))
        Column {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            SelectionContainer { Text(value) }
        }
    }
}

@Composable
private fun ActionTile(title: String, icon: ImageVector, color: Color, modifier: Modifier, onClick: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier.glassCard(18, color).clip(RoundedCornerShape(18.dp))
            .clickable { haptics.performHapticFeedback(HapticFeedbackType.LongPress); onClick() }
            .padding(vertical = 14.dp),
    ) {
        Icon(icon, null, tint = color)
        Text(title, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
private fun Closures(e: EventDetail) {
    val context = LocalContext.current
    Card("Uzavřené silnice") {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(Icons.Filled.Warning, null, tint = Brand.orange)
            Text(
                "Trať je uzavřená hodiny předem a i mezi průjezdy. Navigace o tom neví, na místo vyrazte s rezervou.",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        e.stages?.takeIf { it.items.isNotEmpty() }?.let { StagesList(it) }
        val doc = e.stages?.docUrl ?: e.closureDoc?.url ?: e.websiteUrl
        if (doc != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.clickable { Handoff.open(context, doc) }.padding(vertical = 4.dp),
            ) {
                Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = Brand.accent, modifier = Modifier.size(18.dp))
                Text("Dokument pořadatele", color = Brand.accent, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** Stages (RZ) by day: first car, road closed from–to, length. */
@Composable
private fun StagesList(stages: StagesInfo) {
    val days = remember(stages) {
        val out = mutableListOf<Pair<String?, MutableList<StageInfo>>>()
        for (s in stages.items) if (out.isNotEmpty() && out.last().first == s.date) out.last().second += s else out += s.date to mutableListOf(s)
        out
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for ((date, items) in days) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                date?.let { Text(Fmt.longDateRange(it, null), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium) }
                for (s in items) {
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Brand.orange.copy(alpha = 0.08f)).padding(10.dp),
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(s.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                            closedText(s)?.let { Text(it, color = Brand.orange, style = MaterialTheme.typography.bodySmall) }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            s.firstCar?.let { Text("1. vůz ${Fmt.shortTime(it)}", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodySmall) }
                            s.lengthKm?.let {
                                Text(String.format(java.util.Locale.forLanguageTag("cs"), "%.2f km", it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
        if (stages.checkedAt.isNotEmpty()) {
            Text(
                "Podle dokumentu pořadatele, ověřeno ${Fmt.formatTimestamp(stages.checkedAt)}.",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** "Uzavřeno 7:30–12:15" */
private fun closedText(s: StageInfo): String? {
    val from = s.closedFrom ?: return null
    val to = s.closedTo ?: return "Uzavřeno od ${Fmt.shortTime(from)}"
    return "Uzavřeno ${Fmt.shortTime(from)}–${Fmt.shortTime(to)}"
}

@Composable
private fun SpectatorLinks(links: List<EventLink>) {
    val context = LocalContext.current
    Card("Pro diváky") {
        Column {
            links.forEachIndexed { i, l ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().clickable { Handoff.open(context, l.url) }.padding(vertical = 9.dp),
                ) {
                    Icon(
                        l.kind.icon, null, tint = Brand.accent,
                        modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(Brand.accent.copy(alpha = 0.12f)).padding(5.dp),
                    )
                    Text(l.label, modifier = Modifier.weight(1f))
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                }
                if (i < links.size - 1) HorizontalDivider()
            }
        }
    }
}
