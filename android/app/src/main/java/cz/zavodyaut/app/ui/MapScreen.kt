package cz.zavodyaut.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import cz.zavodyaut.app.data.AppModel
import cz.zavodyaut.app.model.ListMode

/** All races of the list (same filters) on the map; a tapped dot slides its card up. */
@Composable
fun MapScreen(model: AppModel, onOpen: (String) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val events = model.visible(ListMode.All, "")
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    var showFilters by remember { mutableStateOf(false) }
    val card = selected?.let(model::event)

    Box(Modifier.fillMaxSize()) {
        RaceMap(events, Modifier.fillMaxSize(), selected = selected, onSelect = { id ->
            if (id != null) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            selected = id
        })
        SmallFloatingActionButton(
            onClick = { showFilters = true },
            modifier = Modifier.align(Alignment.TopEnd).statusBarsPadding().padding(12.dp),
        ) {
            val count = model.filters.activeCount
            BadgedBox(badge = { if (count > 0) Badge(containerColor = Brand.accent) { Text("$count") } }) {
                Icon(Icons.Filled.FilterList, "Filtry")
            }
        }
        AnimatedVisibility(
            visible = card != null,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(12.dp).widthIn(max = 560.dp).fillMaxWidth(),
        ) {
            card?.let { e ->
                EventCard(
                    e, model.isFavorite(e.id), { model.toggleFavorite(e) },
                    Modifier.clip(RoundedCornerShape(22.dp)).clickable { onOpen(e.id) },
                )
            }
        }
    }
    if (showFilters) FilterSheet(model) { showFilters = false }
}
