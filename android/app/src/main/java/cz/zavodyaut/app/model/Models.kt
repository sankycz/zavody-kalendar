package cz.zavodyaut.app.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNamingStrategy

// Shape of the read-only API (src/shared/types.ts), the same as the iOS app (ios/ZavodyAut/Model/Models.swift).
// An unknown enum value must not break the whole list, so every enum has a fallback value.
// The API may only add fields (released app versions), unknown keys are ignored.

@OptIn(ExperimentalSerializationApi::class)
val ApiJson = Json {
    namingStrategy = JsonNamingStrategy.SnakeCase
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

/** Outside services (Open-Meteo, RainViewer) and our own files keep their key names. */
val PlainJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

/** An enum read from a string, with a fallback for values this version doesn't know. */
abstract class FallbackEnumSerializer<E : Enum<E>>(
    name: String,
    private val parse: (String) -> E,
    private val raw: (E) -> String,
) : KSerializer<E> {
    override val descriptor = PrimitiveSerialDescriptor("cz.zavodyaut.$name", PrimitiveKind.STRING)
    override fun deserialize(decoder: Decoder): E = parse(decoder.decodeString())
    override fun serialize(encoder: Encoder, value: E) = encoder.encodeString(raw(value))
}

@Serializable(with = DisciplineSerializer::class)
enum class Discipline(val raw: String) {
    Rally("rally"), Rallysprint("rallysprint"), Vrch("vrch"), Autocross("autocross"), Slalom("slalom"),
    Okruh("okruh"), Drift("drift"), Regularity("regularity"), Historic("historic"), Jiny("jiny");

    companion object {
        fun of(raw: String): Discipline = entries.firstOrNull { it.raw == raw } ?: Jiny
    }
}

object DisciplineSerializer : FallbackEnumSerializer<Discipline>("Discipline", { Discipline.of(it) }, { it.raw })

@Serializable(with = LevelSerializer::class)
enum class Level(val raw: String) {
    Mcr("mcr"), Pohar("pohar"), Regionalni("regionalni"), Volny("volny");

    companion object {
        fun of(raw: String): Level = entries.firstOrNull { it.raw == raw } ?: Volny
    }
}

object LevelSerializer : FallbackEnumSerializer<Level>("Level", { Level.of(it) }, { it.raw })

@Serializable(with = StatusSerializer::class)
enum class Status(val raw: String) {
    Planned("planned"), Cancelled("cancelled"), Finished("finished");

    companion object {
        fun of(raw: String): Status = entries.firstOrNull { it.raw == raw } ?: Planned
    }
}

object StatusSerializer : FallbackEnumSerializer<Status>("Status", { Status.of(it) }, { it.raw })

@Serializable(with = LinkKindSerializer::class)
enum class LinkKind(val raw: String) {
    Harmonogram("harmonogram"), Mapa("mapa"), Divaci("divaci"), Propozice("propozice"),
    Plakat("plakat"), Video("video"), Jine("jine");

    companion object {
        fun of(raw: String): LinkKind = entries.firstOrNull { it.raw == raw } ?: Jine
    }
}

object LinkKindSerializer : FallbackEnumSerializer<LinkKind>("LinkKind", { LinkKind.of(it) }, { it.raw })

/** What the organizer's own website reports, when it differs from the calendar. */
enum class OrganizerFlag(val raw: String) {
    Cancelled("cancelled"), Postponed("postponed"), DateChanged("date_changed");

    companion object {
        fun of(raw: String?): OrganizerFlag? = entries.firstOrNull { it.raw == raw }
    }
}

/** One race in the list (EventListItem). */
@Serializable
data class RaceEvent(
    val id: String,
    val name: String,
    val dateFrom: String,
    val dateTo: String? = null,
    val discipline: Discipline = Discipline.Jiny,
    val series: String? = null,
    val level: Level = Level.Volny,
    val locationName: String? = null,
    val region: String? = null,
    val country: String = "CZ",
    val status: Status = Status.Planned,
    val lat: Double? = null,
    val lng: Double? = null,
    /** Track the race is on; null when lat/lng is only the town centre. */
    val venue: String? = null,
    val sourceCount: Int = 1,
    val organizerFlag: String? = null,
) {
    val flag: OrganizerFlag? get() = OrganizerFlag.of(organizerFlag)
    val lastDay: String get() = dateTo ?: dateFrom
    val isCancelled: Boolean get() = status == Status.Cancelled || flag == OrganizerFlag.Cancelled
    val hasPoint: Boolean get() = lat != null && lng != null

    /** "Autodrom Most · Most" or "Kopná · Zlínský kraj". */
    val placeLine: String?
        get() {
            val parts = mutableListOf<String>()
            for (s in listOfNotNull(venue, locationName, region)) if (s !in parts) parts += s
            return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
        }

    /** Upcoming race on closed roads: warn that navigation doesn't know. */
    val warnsClosedRoads: Boolean
        get() = status == Status.Planned && flag != OrganizerFlag.Cancelled && flag != OrganizerFlag.Postponed &&
            discipline.closesRoads
}

@Serializable
data class EventsResponse(
    val events: List<RaceEvent> = emptyList(),
    val lastIngestAt: String? = null,
    val seasons: List<Int>? = null,
)

@Serializable
data class RegionsResponse(val regions: List<String> = emptyList())

@Serializable
data class EventSourceLink(val name: String, val url: String, val lastSeenAt: String = "")

/** A document for spectators (schedule, map, regulations…). */
@Serializable
data class EventLink(val label: String, val url: String, val kind: LinkKind = LinkKind.Jine)

@Serializable
data class OrganizerCheckInfo(
    val url: String = "",
    val checkedAt: String = "",
    val outcome: String = "",
    val status: String? = null,
    val dateFrom: String? = null,
    val dateTo: String? = null,
    val notice: String? = null,
    val error: String? = null,
    val changedAt: String? = null,
)

/** One run of a stage (RZ). Times HH:MM local; closure only when the document states it. */
@Serializable
data class StageInfo(
    val name: String,
    val date: String? = null,
    val firstCar: String? = null,
    val closedFrom: String? = null,
    val closedTo: String? = null,
    val lengthKm: Double? = null,
)

@Serializable
data class StagesInfo(val docUrl: String, val checkedAt: String = "", val items: List<StageInfo> = emptyList())

/** A link for following a race live. We only point there, results stay on that site. */
@Serializable
data class LiveLink(val label: String, val url: String, val from: String = "")

@Serializable
data class LiveLinks(val results: List<LiveLink> = emptyList(), val streams: List<LiveLink> = emptyList())

/** GET /api/events/<id> */
@Serializable
data class EventDetail(
    val id: String,
    val name: String,
    val dateFrom: String,
    val dateTo: String? = null,
    val discipline: Discipline = Discipline.Jiny,
    val series: String? = null,
    val level: Level = Level.Volny,
    val locationName: String? = null,
    val region: String? = null,
    val country: String = "CZ",
    val status: Status = Status.Planned,
    val lat: Double? = null,
    val lng: Double? = null,
    val venue: String? = null,
    val sourceCount: Int = 1,
    val organizerFlag: String? = null,
    val organizer: String? = null,
    val websiteUrl: String? = null,
    val description: String? = null,
    val updatedAt: String = "",
    val sources: List<EventSourceLink> = emptyList(),
    val links: List<EventLink>? = null,
    val organizerCheck: OrganizerCheckInfo? = null,
    val live: LiveLinks? = null,
    val stages: StagesInfo? = null,
) {
    /** The same race as a list item (header, map, favorites). */
    val summary: RaceEvent
        get() = RaceEvent(
            id = id, name = name, dateFrom = dateFrom, dateTo = dateTo, discipline = discipline,
            series = series, level = level, locationName = locationName, region = region,
            country = country, status = status, lat = lat, lng = lng, venue = venue,
            sourceCount = sourceCount, organizerFlag = organizerFlag,
        )

    /** The organizer's document most likely to show the closed roads and times. */
    val closureDoc: EventLink?
        get() {
            for (kind in listOf(LinkKind.Divaci, LinkKind.Mapa, LinkKind.Harmonogram, LinkKind.Propozice)) {
                links?.firstOrNull { it.kind == kind }?.let { return it }
            }
            return null
        }
}
