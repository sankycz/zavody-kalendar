package cz.zavodyaut.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.SportsScore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import cz.zavodyaut.app.data.AppModel
import cz.zavodyaut.app.data.rememberOnline
import cz.zavodyaut.app.model.EventRoute
import cz.zavodyaut.app.model.ListMode

private enum class Tab(val route: String, val title: String, val icon: ImageVector) {
    Races("races", "Závody", Icons.Filled.SportsScore),
    Map("map", "Mapa", Icons.Filled.Map),
    Favorites("favorites", "Oblíbené", Icons.Filled.Star),
}

/** Tabs at the bottom on phones; on tablets and wide screens a rail on the side. */
@Composable
fun AppRoot(model: AppModel, link: EventRoute?, onLinkHandled: () -> Unit) {
    val nav = rememberNavController()
    val wide = LocalConfiguration.current.screenWidthDp >= 720
    val online = rememberOnline()

    // Back from the background or signal back: fresh data (statuses change on race day).
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { model.refresh() }
    LaunchedEffect(online) { if (online) model.refresh() }

    // A race link from the web (App Link) or the widget: its detail on top of the races tab.
    LaunchedEffect(link) {
        val route = link ?: return@LaunchedEffect
        nav.navigate("event/${route.id}") { popUpTo(Tab.Races.route) }
        onLinkHandled()
    }

    Box(Modifier.fillMaxSize()) {
        RacingBackground()
        if (wide) {
            Row(Modifier.fillMaxSize().safeDrawingPadding()) {
                NavigationRail(containerColor = Color.Transparent) {
                    TabItems(nav, model) { tab, selected, onClick, icon ->
                        NavigationRailItem(selected, onClick, icon, label = { Text(tab.title) })
                    }
                }
                Content(nav, model, Modifier.weight(1f))
            }
        } else {
            Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)) {
                        TabItems(nav, model) { tab, selected, onClick, icon ->
                            NavigationBarItem(selected, onClick, icon, label = { Text(tab.title) })
                        }
                    }
                },
            ) { padding ->
                Content(nav, model, Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding()).statusBarsPadding())
            }
        }
    }
}

@Composable
private fun TabItems(
    nav: NavHostController,
    model: AppModel,
    item: @Composable (Tab, Boolean, () -> Unit, @Composable () -> Unit) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val entry by nav.currentBackStackEntryAsState()
    val current = entry?.destination?.route
    for (tab in Tab.entries) {
        val selected = current == tab.route || (tab == Tab.Races && current?.startsWith("event/") == true)
        item(
            tab, selected,
            {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                nav.navigate(tab.route) {
                    popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            },
            {
                val count = model.favorites.size
                if (tab == Tab.Favorites && count > 0) {
                    BadgedBox(badge = { Badge(containerColor = Brand.accent) { Text("$count") } }) { Icon(tab.icon, null) }
                } else {
                    Icon(tab.icon, null)
                }
            },
        )
    }
}

/** The screens, with the "Je nová verze" notice above them when there is one. */
@Composable
private fun Content(nav: NavHostController, model: AppModel, modifier: Modifier) {
    Column(modifier) {
        model.update?.let { UpdateBanner(it, onDismiss = model::dismissUpdate) }
        Graph(nav, model, Modifier.weight(1f))
    }
}

@Composable
private fun Graph(nav: NavHostController, model: AppModel, modifier: Modifier) {
    val open = { id: String -> nav.navigate("event/$id") }
    NavHost(nav, startDestination = Tab.Races.route, modifier = modifier) {
        composable(Tab.Races.route) { EventListScreen(model, ListMode.All, open) }
        composable(Tab.Map.route) { MapScreen(model, open) }
        composable(Tab.Favorites.route) { EventListScreen(model, ListMode.Favorites, open) }
        composable("event/{id}") { entry ->
            val id = entry.arguments?.getString("id") ?: return@composable
            EventDetailScreen(model, id) { nav.popBackStack() }
        }
    }
}
