package cz.zavodyaut.app.data

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cz.zavodyaut.app.model.EventsResponse
import cz.zavodyaut.app.model.Filters
import cz.zavodyaut.app.model.ListMode
import cz.zavodyaut.app.model.PlainJson
import cz.zavodyaut.app.model.RaceEvent
import cz.zavodyaut.app.model.RegionsResponse
import cz.zavodyaut.app.model.nextRace
import cz.zavodyaut.app.model.prunedFavorites
import cz.zavodyaut.app.model.visibleEvents
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.time.Instant

/** Settings that stay only in this phone (no accounts, nothing goes to a server). */
@Serializable
private data class Prefs(
    val filters: Filters = Filters(),
    val homeRegion: String? = null,
    /** Favorite race id → its last day ('YYYY-MM-DD'); forgotten 60 days after the race. */
    val favorites: Map<String, String> = emptyMap(),
)

/** The list, filters and favorites shared by every screen (ios/…/Data/AppModel.swift). */
class AppModel(app: Application) : AndroidViewModel(app) {
    val api = Api(app)
    private val store = app.getSharedPreferences("prefs", Context.MODE_PRIVATE)

    var events by mutableStateOf<List<RaceEvent>>(emptyList())
        private set
    var regions by mutableStateOf<List<String>>(emptyList())
        private set
    var lastIngestAt by mutableStateOf<String?>(null)
        private set
    /** Set when the list shown is the saved copy (no signal). */
    var offlineSince by mutableStateOf<Instant?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set

    var filters by mutableStateOf(Filters())
        private set
    var homeRegion by mutableStateOf<String?>(null)
        private set
    var favorites by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    init {
        val prefs = store.getString(PREFS_KEY, null)
            ?.let { runCatching { PlainJson.decodeFromString(Prefs.serializer(), it) }.getOrNull() } ?: Prefs()
        filters = prefs.filters
        homeRegion = prefs.homeRegion
        favorites = prunedFavorites(prefs.favorites)
        refresh()
    }

    fun refresh() {
        viewModelScope.launch { load() }
    }

    suspend fun load() {
        if (loading) return
        loading = true
        try {
            if (events.isEmpty()) api.cached("/api/events", EventsResponse.serializer())?.let(::apply)
            try {
                apply(api.get("/api/events", EventsResponse.serializer()))
                loadError = null
            } catch (e: Exception) {
                if (events.isEmpty()) loadError = e.message ?: "Bez připojení k internetu."
            }
            runCatching { api.get("/api/regions", RegionsResponse.serializer()) }.getOrNull()?.let { regions = it.value.regions }
        } finally {
            loading = false
        }
    }

    private fun apply(fetched: Fetched<EventsResponse>) {
        events = fetched.value.events
        lastIngestAt = fetched.value.lastIngestAt
        offlineSince = fetched.savedAt
    }

    // Queries

    fun event(id: String): RaceEvent? = events.firstOrNull { it.id == id }

    fun visible(mode: ListMode, search: String): List<RaceEvent> =
        visibleEvents(events, mode, search, filters, homeRegion, favorites)

    val nextRace: RaceEvent? get() = nextRace(events, favorites)

    // Filters

    fun updateFilters(f: Filters) {
        filters = f
        save()
    }

    fun updateHomeRegion(region: String?) {
        homeRegion = region
        if (region == null) filters = filters.copy(myRegionOnly = false)
        save()
    }

    // Favorites

    fun isFavorite(id: String) = favorites.containsKey(id)

    fun toggleFavorite(e: RaceEvent) {
        favorites = if (isFavorite(e.id)) favorites - e.id else favorites + (e.id to e.lastDay)
        save()
    }

    private fun save() {
        val prefs = Prefs(filters, homeRegion, favorites)
        store.edit().putString(PREFS_KEY, PlainJson.encodeToString(Prefs.serializer(), prefs)).apply()
    }

    private companion object {
        const val PREFS_KEY = "prefs-v1"
    }
}
