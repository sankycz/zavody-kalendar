package cz.zavodyaut.app.ui

import android.Manifest
import android.location.Location
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.zavodyaut.app.data.AppModel
import cz.zavodyaut.app.data.Handoff
import cz.zavodyaut.app.data.Locator
import cz.zavodyaut.app.model.Fmt
import cz.zavodyaut.app.model.ListMode
import cz.zavodyaut.app.model.RaceEvent
import cz.zavodyaut.app.model.byDistance
import cz.zavodyaut.app.model.byMonth
import cz.zavodyaut.app.model.label
import kotlinx.coroutines.launch

/** Upcoming races grouped by month. One column on phones, a grid on tablets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventListScreen(model: AppModel, mode: ListMode, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val focus = LocalFocusManager.current
    var search by rememberSaveable { mutableStateOf("") }
    var nearby by rememberSaveable { mutableStateOf(false) }
    var showFilters by remember { mutableStateOf(false) }
    var here by remember { mutableStateOf<Location?>(null) }
    var locating by remember { mutableStateOf(false) }
    var denied by remember { mutableStateOf(false) }

    fun locate() {
        locating = true
        Locator.current(context) { loc ->
            here = loc
            locating = false
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        denied = !granted
        if (granted) locate() else nearby = false
    }
    fun toggleNearby() {
        nearby = !nearby
        if (!nearby) return
        if (Locator.hasPermission(context)) locate() else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
    }

    val events = model.visible(mode, search)
    val hero = if (mode == ListMode.All && !nearby && search.isEmpty() && model.filters.activeCount == 0 && !model.filters.myRegionOnly) model.nextRace else null

    Column(Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(if (mode == ListMode.All) "Závody aut" else "Oblíbené", fontWeight = FontWeight.Black) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            actions = {
                IconButton(onClick = ::toggleNearby) {
                    Icon(
                        if (nearby) Icons.Filled.MyLocation else Icons.Outlined.LocationOn,
                        contentDescription = if (nearby) "Řadit podle data" else "Nejblíž mně",
                        tint = if (nearby) Brand.accent else MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (mode == ListMode.All) {
                    IconButton(onClick = { showFilters = true }) {
                        val count = model.filters.activeCount
                        BadgedBox(badge = { if (count > 0) Badge(containerColor = Brand.accent) { Text("$count") } }) {
                            Icon(Icons.Filled.FilterList, contentDescription = if (count > 0) "Filtry, aktivní $count" else "Filtry")
                        }
                    }
                }
            },
        )
        PullToRefreshBox(
            isRefreshing = model.loading && model.events.isNotEmpty(),
            onRefresh = { scope.launch { model.load() } },
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(340.dp),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxSize(),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }, key = "search") {
                    SearchField(search, { search = it }, onDone = { focus.clearFocus() })
                }
                model.offlineSince?.let { since -> item(span = { GridItemSpan(maxLineSpan) }, key = "offline") { Row { OfflineBadge(since) } } }
                if (nearby) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "nearby") {
                        IconLine(
                            if (denied) Icons.Filled.LocationOff else Icons.Filled.MyLocation,
                            when {
                                denied -> "Poloha není povolená. Povolíte ji v Nastavení → Aplikace → Závody aut."
                                locating || here == null -> "Zjišťuji polohu…"
                                else -> "Nejblíž vám, vzdušnou čarou. Poloha zůstává jen v zařízení."
                            },
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (mode == ListMode.All && (model.homeRegion != null || model.filters.activeCount > 0)) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "chips") { QuickChips(model) }
                }
                hero?.let { h ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "hero") {
                        NextRaceCard(h, model.isFavorite(h.id), Modifier.clip(RoundedCornerShape(26.dp)).clickable { onOpen(h.id) })
                    }
                }
                val loc = here
                if (events.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = "empty") { EmptyState(model, mode, search) }
                } else if (nearby && loc != null) {
                    items(byDistance(events, loc.latitude, loc.longitude), key = { it.first.id }) { (e, km) ->
                        Card(model, e, onOpen, Modifier.animateItem(), km)
                    }
                } else {
                    for ((month, list) in byMonth(events)) {
                        item(span = { GridItemSpan(maxLineSpan) }, key = "m-$month") { MonthHeader(Fmt.monthHeading("$month-01"), list.size) }
                        items(list, key = { it.id }) { e -> Card(model, e, onOpen, Modifier.animateItem()) }
                    }
                }
                model.lastIngestAt?.takeIf { model.events.isNotEmpty() }?.let { last ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "footer") {
                        Text(
                            "Data ze zdrojů aktualizována ${Fmt.formatTimestamp(last)}",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        )
                    }
                }
            }
            if (model.events.isEmpty() && model.loading) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.align(Alignment.Center).glassCard().padding(24.dp),
                ) {
                    CircularProgressIndicator(color = Brand.accent)
                    Spacer(Modifier.size(12.dp))
                    Text("Načítám závody…")
                }
            }
        }
    }
    if (showFilters) FilterSheet(model) { showFilters = false }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Card(model: AppModel, e: RaceEvent, onOpen: (String) -> Unit, modifier: Modifier, km: Double? = null) {
    val context = LocalContext.current
    var menu by remember { mutableStateOf(false) }
    Box(modifier) {
        EventCard(
            e, model.isFavorite(e.id), { model.toggleFavorite(e) },
            Modifier.clip(RoundedCornerShape(22.dp)).combinedClickable(onClick = { onOpen(e.id) }, onLongClick = { menu = true }),
            km,
        )
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(
                text = { Text(if (model.isFavorite(e.id)) "Odebrat z oblíbených" else "Do oblíbených") },
                leadingIcon = { Icon(Icons.Filled.Star, null) },
                onClick = { model.toggleFavorite(e); menu = false },
            )
            DropdownMenuItem(text = { Text("Sdílet") }, onClick = { Handoff.share(context, e); menu = false })
        }
    }
}

@Composable
private fun SearchField(value: String, onChange: (String) -> Unit, onDone: () -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text("Závod, obec, trať, seriál") },
        leadingIcon = { Icon(Icons.Filled.Search, null) },
        trailingIcon = {
            if (value.isNotEmpty()) IconButton(onClick = { onChange("") }) { Icon(Icons.Filled.Clear, "Smazat hledání") }
        },
        singleLine = true,
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { onDone() }),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
        shape = RoundedCornerShape(16.dp),
        colors = OutlinedTextFieldDefaults.colors(
            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
            focusedContainerColor = MaterialTheme.colorScheme.surface,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun MonthHeader(title: String, count: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 6.dp, start = 4.dp),
    ) {
        Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            "$count", fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.clip(RoundedCornerShape(50)).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.15f))
                .padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

/** "Můj kraj" and the active filters under the title, each one tap away. */
@Composable
private fun QuickChips(model: AppModel) {
    val f = model.filters
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
        model.homeRegion?.let { home ->
            Chip(if (f.myRegionOnly) "Můj kraj: $home" else "Můj kraj", Icons.Filled.Home, f.myRegionOnly) {
                model.updateFilters(f.copy(myRegionOnly = !f.myRegionOnly))
            }
        }
        for (d in f.disciplines.sortedBy { it.ordinal }) Chip(d.label, Icons.Filled.Close, true) { model.updateFilters(f.copy(disciplines = f.disciplines - d)) }
        for (l in f.levels.sortedBy { it.ordinal }) Chip(l.label, Icons.Filled.Close, true) { model.updateFilters(f.copy(levels = f.levels - l)) }
        val region = f.region
        if (region != null && !f.myRegionOnly) Chip(region, Icons.Filled.Close, true) { model.updateFilters(f.copy(region = null)) }
    }
}

@Composable
private fun Chip(text: String, icon: ImageVector, on: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier
            .clip(shape)
            .then(if (on) Modifier.background(Brand.racing) else Modifier.background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        val fg = if (on) Color.White else MaterialTheme.colorScheme.onSurface
        Icon(icon, null, tint = fg, modifier = Modifier.size(16.dp))
        Text(text, color = fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}

@Composable
private fun EmptyState(model: AppModel, mode: ListMode, search: String) {
    val error = model.loadError
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 40.dp).widthIn(max = 420.dp),
    ) {
        when {
            error != null -> {
                Icon(Icons.Filled.WifiOff, null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Závody se nepodařilo načíst", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(error, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                Button(onClick = { model.refresh() }) { Text("Zkusit znovu") }
            }
            model.events.isEmpty() -> {}
            mode == ListMode.Favorites && search.isEmpty() -> {
                Icon(Icons.Filled.Star, null, modifier = Modifier.size(44.dp), tint = Brand.gold)
                Text("Zatím žádné oblíbené", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    "Hvězdičkou u závodu si ho uložíte sem. Oblíbené zůstávají jen v tomhle zařízení.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
            else -> {
                Icon(Icons.Filled.Search, null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(if (search.isEmpty()) "Žádný závod neodpovídá filtrům" else "Nic pro „$search“", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("Zkuste jiné slovo nebo zrušte filtry.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
