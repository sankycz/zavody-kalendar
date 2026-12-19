package cz.zavodyaut.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import cz.zavodyaut.app.data.AppModel
import cz.zavodyaut.app.model.ListMode
import cz.zavodyaut.app.model.MapTone
import kotlinx.coroutines.launch

/**
 * All races of the list (same filters) on the map with a strip of cards at the bottom
 * (ios/…/Map/MapScreen.swift): swiping the strip flies the map to its race, tapping a dot
 * moves the strip there.
 */
@Composable
fun MapScreen(model: AppModel, onOpen: (String) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val located = model.visible(ListMode.All, "").filter { it.lat != null && it.lng != null }
    val ids = located.map { it.id }
    val pager = rememberPagerState { located.size }
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var seq by remember { mutableIntStateOf(0) }
    var overview by remember { mutableIntStateOf(0) }
    var showFilters by remember { mutableStateOf(false) }

    // The strip keeps its race when the list changes, otherwise starts at the first one (the next race).
    LaunchedEffect(ids) {
        if (ids.isEmpty()) return@LaunchedEffect
        if (selected !in ids) selected = ids.first()
        pager.scrollToPage(ids.indexOf(selected))
        snapshotFlow { pager.settledPage }.collect { page -> ids.getOrNull(page)?.let { selected = it } }
    }

    Box(Modifier.fillMaxSize()) {
        RaceMap(
            located, Modifier.fillMaxSize(), tone = model.mapTone,
            focus = selected?.let { MapFocus(it, seq) }, overview = overview,
            bottomInset = with(LocalDensity.current) { 150.dp.roundToPx() },
            onSelect = { id ->
                val page = ids.indexOf(id)
                if (id != null && page >= 0) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    selected = id
                    seq++
                    scope.launch { pager.animateScrollToPage(page) }
                }
            },
        )
        MapButton({ overview++ }, Modifier.align(Alignment.TopStart).statusBarsPadding().padding(12.dp)) {
            Icon(Icons.Filled.ZoomOutMap, "Celá ČR")
        }
        Column(Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp)) {
            MapButton({ showFilters = true }) {
                val count = model.filters.activeCount
                BadgedBox(badge = { if (count > 0) Badge(containerColor = Brand.accent) { Text("$count") } }) {
                    Icon(Icons.Filled.FilterList, "Filtry")
                }
            }
            // The light mode has only the light map.
            if (isSystemInDarkTheme()) ToneButton(model.mapTone, model::updateMapTone)
        }
        HorizontalPager(
            state = pager,
            contentPadding = PaddingValues(horizontal = 28.dp),
            pageSpacing = 10.dp,
            verticalAlignment = Alignment.Bottom,
            key = { ids.getOrNull(it) ?: it },
            modifier = Modifier.align(Alignment.BottomCenter).padding(vertical = 12.dp).widthIn(max = 560.dp).fillMaxWidth(),
        ) { page ->
            located.getOrNull(page)?.let { e ->
                // No Surface here: without this the card's texts would be black in dark mode.
                CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onSurface) {
                    EventCard(
                        e, model.isFavorite(e.id), { model.toggleFavorite(e) },
                        Modifier.clip(RoundedCornerShape(22.dp)).clickable { onOpen(e.id) },
                    )
                }
            }
        }
    }
    if (showFilters) FilterSheet(model) { showFilters = false }
}

/** Brightness of the map in dark mode. */
@Composable
private fun ToneButton(tone: MapTone, onPick: (MapTone) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        MapButton({ open = true }) { Icon(Icons.Filled.Contrast, "Jas mapy") }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (t in MapTone.entries) {
                DropdownMenuItem(
                    text = { Text("${t.label} mapa") },
                    trailingIcon = { if (t == tone) Icon(Icons.Filled.Check, "vybráno") },
                    onClick = { onPick(t); open = false },
                )
            }
        }
    }
}

@Composable
private fun MapButton(onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    SmallFloatingActionButton(
        onClick = onClick, modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.primary,
        content = content,
    )
}
