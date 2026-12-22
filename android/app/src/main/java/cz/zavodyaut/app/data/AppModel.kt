package cz.zavodyaut.app.data

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import cz.zavodyaut.app.BuildConfig
import cz.zavodyaut.app.model.AndroidRelease
import cz.zavodyaut.app.model.EventsResponse
import cz.zavodyaut.app.model.Filters
import cz.zavodyaut.app.model.ListMode
import cz.zavodyaut.app.model.MapTone
import cz.zavodyaut.app.model.PlainJson
import cz.zavodyaut.app.model.RaceEvent
import cz.zavodyaut.app.model.RegionsResponse
import cz.zavodyaut.app.model.ReviewPrompt
import cz.zavodyaut.app.model.ReviewState
import cz.zavodyaut.app.model.nextRace
import cz.zavodyaut.app.model.prunedFavorites
import cz.zavodyaut.app.model.updateNotice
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
    val mapTone: MapTone = MapTone.Medium,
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
    /** Brightness of the map in dark mode. */
    var mapTone by mutableStateOf(MapTone.Medium)
        private set
    /** A newer APK on our website (notice at the top), null = nothing to offer. */
    var update by mutableStateOf<AndroidRelease?>(null)
        private set
    /** Set when Google Play's rating dialog should show (MainActivity shows it, then calls reviewShown). */
    var askForReview by mutableStateOf(false)
        private set

    init {
        val prefs = store.getString(PREFS_KEY, null)
            ?.let { runCatching { PlainJson.decodeFromString(Prefs.serializer(), it) }.getOrNull() } ?: Prefs()
        filters = prefs.filters
        homeRegion = prefs.homeRegion
        favorites = prunedFavorites(prefs.favorites)
        mapTone = prefs.mapTone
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
            checkUpdate()
        } finally {
            loading = false
        }
    }

    private fun apply(fetched: Fetched<EventsResponse>) {
        events = fetched.value.events
        lastIngestAt = fetched.value.lastIngestAt
        offlineSince = fetched.savedAt
    }

    // New version on the website

    private suspend fun checkUpdate() {
        val release = runCatching { api.get("/api/app/android", AndroidRelease.serializer()).value }.getOrNull()
        update = updateNotice(release, BuildConfig.VERSION_CODE, store.getInt(DISMISSED_UPDATE_KEY, 0), installedFromPlay())
    }

    /** Hides the notice until an even newer version comes out. */
    fun dismissUpdate() {
        update?.let { store.edit().putInt(DISMISSED_UPDATE_KEY, it.versionCode).apply() }
        update = null
    }

    private fun installedFromPlay(): Boolean {
        val app = getApplication<Application>()
        val installer = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                app.packageManager.getInstallSourceInfo(app.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                app.packageManager.getInstallerPackageName(app.packageName)
            }
        }.getOrNull()
        return installer == "com.android.vending"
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

    fun updateMapTone(tone: MapTone) {
        mapTone = tone
        save()
    }

    // Favorites

    fun isFavorite(id: String) = favorites.containsKey(id)

    fun toggleFavorite(e: RaceEvent) {
        val adding = !isFavorite(e.id)
        favorites = if (adding) favorites + (e.id to e.lastDay) else favorites - e.id
        save()
        if (adding) countFavoriteForReview()
    }

    fun reviewShown() {
        askForReview = false
    }

    private fun countFavoriteForReview() {
        val state = ReviewState(store.getInt(REVIEW_ADDED_KEY, 0), store.getInt(REVIEW_ASKED_KEY, 0), store.getLong(REVIEW_LAST_KEY, 0))
        val (next, ask) = ReviewPrompt.onFavoriteAdded(state, System.currentTimeMillis())
        store.edit()
            .putInt(REVIEW_ADDED_KEY, next.added)
            .putInt(REVIEW_ASKED_KEY, next.asked)
            .putLong(REVIEW_LAST_KEY, next.lastAskedAt)
            .apply()
        if (ask) askForReview = true
    }

    private fun save() {
        val prefs = Prefs(filters, homeRegion, favorites, mapTone)
        store.edit().putString(PREFS_KEY, PlainJson.encodeToString(Prefs.serializer(), prefs)).apply()
    }

    private companion object {
        const val PREFS_KEY = "prefs-v1"
        const val DISMISSED_UPDATE_KEY = "dismissed-update"
        const val REVIEW_ADDED_KEY = "review-favorites-added"
        const val REVIEW_ASKED_KEY = "review-asked"
        const val REVIEW_LAST_KEY = "review-last-asked-at"
    }
}
