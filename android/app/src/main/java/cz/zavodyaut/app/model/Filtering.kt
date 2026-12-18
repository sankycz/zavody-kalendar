package cz.zavodyaut.app.model

import kotlinx.serialization.Serializable
import java.net.URI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** Filters of the list and the map, remembered between launches (like prefs-v1 on the web). */
@Serializable
data class Filters(
    val disciplines: Set<Discipline> = emptySet(),
    val levels: Set<Level> = emptySet(),
    val region: String? = null,
    /** Only the home region (needs a home region). */
    val myRegionOnly: Boolean = false,
) {
    val activeCount: Int get() = disciplines.size + levels.size + (if (region == null) 0 else 1)
}

enum class ListMode { All, Favorites }

/** Search words: lowercased, without diacritics, split on anything but letters and digits. */
fun searchWords(search: String): List<String> =
    Fmt.fold(search).split(Regex("[^\\p{L}\\p{N}]+")).filter { it.isNotEmpty() }

/** Every word must occur in the name, place, track, region, series or discipline. */
fun RaceEvent.matches(words: List<String>): Boolean {
    if (words.isEmpty()) return true
    val text = Fmt.fold(listOfNotNull(name, locationName, venue, region, series, discipline.searchWords).joinToString(" "))
    return words.all { it in text }
}

/** The races of the list or the favorites tab, filtered and searched (AppModel.visible on iOS). */
fun visibleEvents(
    events: List<RaceEvent>,
    mode: ListMode,
    search: String,
    filters: Filters,
    homeRegion: String?,
    favorites: Map<String, String>,
): List<RaceEvent> {
    val words = searchWords(search)
    return events.filter { e ->
        when (mode) {
            ListMode.Favorites -> if (!favorites.containsKey(e.id)) return@filter false
            ListMode.All -> {
                if (filters.disciplines.isNotEmpty() && e.discipline !in filters.disciplines) return@filter false
                if (filters.levels.isNotEmpty() && e.level !in filters.levels) return@filter false
                if (filters.myRegionOnly && homeRegion != null) {
                    if (e.region != homeRegion) return@filter false
                } else if (filters.region != null && e.region != filters.region) {
                    return@filter false
                }
            }
        }
        e.matches(words)
    }
}

/** Races grouped by month ('YYYY-MM'), in the list's order. */
fun byMonth(events: List<RaceEvent>): List<Pair<String, List<RaceEvent>>> {
    val out = mutableListOf<Pair<String, MutableList<RaceEvent>>>()
    for (e in events) {
        val key = e.dateFrom.take(7)
        if (out.lastOrNull()?.first == key) out.last().second += e else out += key to mutableListOf(e)
    }
    return out
}

/** The next race worth a big card: the nearest favorite, else the nearest race. */
fun nextRace(events: List<RaceEvent>, favorites: Map<String, String>): RaceEvent? {
    val upcoming = events.filter { !it.isCancelled && Fmt.daysUntil(it.lastDay) >= 0 }
    return upcoming.firstOrNull { favorites.containsKey(it.id) } ?: upcoming.firstOrNull()
}

/** Favorites are forgotten 60 days after the race. */
fun prunedFavorites(favorites: Map<String, String>, keepDays: Int = 60): Map<String, String> =
    favorites.filterValues { Fmt.daysUntil(it) >= -keepDays }

/** Great-circle distance in km. */
fun distanceKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLng / 2).pow(2)
    return 2 * r * asin(sqrt(a))
}

/** Races with a point, nearest first. */
fun byDistance(events: List<RaceEvent>, lat: Double, lng: Double): List<Pair<RaceEvent, Double>> =
    events.mapNotNull { e -> if (e.lat != null && e.lng != null) e to distanceKm(lat, lng, e.lat, e.lng) else null }
        .sortedBy { it.second }

/** A link to a race: https://www.zavody-aut.cz/zavod/<id>[/zive] (App Link) or zavodyaut://zavod/<id> (widget). */
data class EventRoute(val id: String, val live: Boolean = false) {
    companion object {
        private val ID = Regex("^[0-9a-fA-F]{32}$")

        fun from(url: String): EventRoute? {
            val uri = runCatching { URI(url) }.getOrNull() ?: return null
            val parts = (uri.path ?: "").split('/').filter { it.isNotEmpty() }.toMutableList()
            when (uri.scheme) {
                "zavodyaut" -> uri.host?.let { parts.add(0, it) }
                "https", "http" -> if (uri.host?.removePrefix("www.") != "zavody-aut.cz") return null
                else -> return null
            }
            if (parts.size < 2 || parts[0] != "zavod" || !ID.matches(parts[1])) return null
            return EventRoute(parts[1].lowercase(), live = parts.size > 2 && parts[2] == "zive")
        }
    }
}
