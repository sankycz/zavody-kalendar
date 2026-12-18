package cz.zavodyaut.app

import cz.zavodyaut.app.model.ApiJson
import cz.zavodyaut.app.model.Discipline
import cz.zavodyaut.app.model.EventDetail
import cz.zavodyaut.app.model.EventRoute
import cz.zavodyaut.app.model.EventsResponse
import cz.zavodyaut.app.model.Filters
import cz.zavodyaut.app.model.Fmt
import cz.zavodyaut.app.model.Level
import cz.zavodyaut.app.model.LinkKind
import cz.zavodyaut.app.model.ListMode
import cz.zavodyaut.app.model.OrganizerFlag
import cz.zavodyaut.app.model.RaceEvent
import cz.zavodyaut.app.model.byMonth
import cz.zavodyaut.app.model.distanceKm
import cz.zavodyaut.app.model.searchWords
import cz.zavodyaut.app.model.visibleEvents
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class ModelTest {
    private val listJson = """
        {"events":[
          {"id":"a","name":"Rallye Český Krumlov","date_from":"2026-05-15","date_to":"2026-05-16","discipline":"rally",
           "series":"MČR","level":"mcr","location_name":"Český Krumlov","region":"Jihočeský kraj","country":"CZ",
           "status":"planned","lat":48.8,"lng":14.3,"venue":null,"source_count":2,"organizer_flag":null,"new_field":1},
          {"id":"b","name":"Ecce Homo","date_from":"2026-06-06","date_to":null,"discipline":"hovercraft",
           "series":null,"level":"neco","location_name":"Šternberk","region":"Olomoucký kraj","country":"CZ",
           "status":"weird","lat":null,"lng":null,"source_count":1,"organizer_flag":"date_changed"}
        ],"last_ingest_at":"2026-12-18T04:00:12.345Z","seasons":[2026,2027]}
    """.trimIndent()

    @Test fun decodesListAndFallsBackOnUnknownValues() {
        val r = ApiJson.decodeFromString(EventsResponse.serializer(), listJson)
        assertEquals(2, r.events.size)
        val a = r.events[0]
        assertEquals("2026-05-16", a.dateTo)
        assertEquals(Discipline.Rally, a.discipline)
        assertEquals(Level.Mcr, a.level)
        assertEquals("Český Krumlov · Jihočeský kraj", a.placeLine)
        val b = r.events[1]
        assertEquals(Discipline.Jiny, b.discipline)
        assertEquals(Level.Volny, b.level)
        assertEquals(OrganizerFlag.DateChanged, b.flag)
        assertEquals(listOf(2026, 2027), r.seasons)
    }

    @Test fun decodesDetail() {
        val json = """{"id":"a","name":"X","date_from":"2026-05-15","discipline":"vrch","level":"pohar","country":"CZ",
            "status":"cancelled","source_count":1,"organizer":"AMK","website_url":"https://x.cz","updated_at":"2026-01-01T00:00:00Z",
            "sources":[{"name":"S","url":"https://s.cz","last_seen_at":"2026-01-01"}],
            "links":[{"label":"Mapa","url":"https://m.cz","kind":"mapa"},{"label":"?","url":"https://q.cz","kind":"novy"}],
            "organizer_check":null,"stages":{"doc_url":"https://d.cz","checked_at":"2026-01-01T00:00:00Z",
            "items":[{"name":"RZ1","date":"2026-05-15","first_car":"08:04","closed_from":"07:30","closed_to":null,"length_km":12.5}]}}"""
        val d = ApiJson.decodeFromString(EventDetail.serializer(), json)
        assertTrue(d.summary.isCancelled)
        assertEquals(LinkKind.Jine, d.links!![1].kind)
        assertEquals("Mapa", d.closureDoc?.label)
        assertEquals("08:04", d.stages!!.items[0].firstCar)
        assertEquals(12.5, d.stages!!.items[0].lengthKm!!, 0.0)
    }

    @Test fun formatsCzechDates() {
        assertEquals("Květen 2026", Fmt.monthHeading("2026-05-01"))
        assertEquals("kvě", Fmt.monthShort("2026-05-16"))
        assertEquals("pá–so", Fmt.weekdays("2026-05-15", "2026-05-16"))
        assertEquals("15. 5. – 16. 5.", Fmt.dateRange("2026-05-15", "2026-05-16"))
        assertEquals("sobota 16. května 2026", Fmt.longDateRange("2026-05-16", null))
        assertEquals("8:04", Fmt.shortTime("08:04"))
        assertEquals("800 m", Fmt.distance(0.79))
        assertEquals("12 km", Fmt.distance(12.4))
        assertEquals("18. 12. 2026 5:00", Fmt.formatTimestamp("2026-12-18T04:00:12.345Z"))
    }

    @Test fun relativeDays() {
        val now = Instant.parse("2026-05-13T10:00:00Z")
        assertEquals("dnes", Fmt.relativeDay("2026-05-13", null, now))
        assertEquals("zítra", Fmt.relativeDay("2026-05-14", null, now))
        assertEquals("za 2 dny", Fmt.relativeDay("2026-05-15", null, now))
        assertEquals("za 9 dní", Fmt.relativeDay("2026-05-22", null, now))
        assertEquals("právě probíhá", Fmt.relativeDay("2026-05-12", "2026-05-13", now))
        assertNull(Fmt.relativeDay("2026-07-01", null, now))
    }

    @Test fun searchIgnoresDiacriticsAndCase() {
        assertEquals(listOf("zelezne", "hory"), searchWords("  Železné-HORY "))
        val r = ApiJson.decodeFromString(EventsResponse.serializer(), listJson).events
        val none = Filters()
        assertEquals(listOf("a"), visibleEvents(r, ListMode.All, "cesky rally", none, null, emptyMap()).map { it.id })
        assertEquals(listOf("b"), visibleEvents(r, ListMode.All, "sternberk", none, null, emptyMap()).map { it.id })
    }

    @Test fun filtersAndFavorites() {
        val r = ApiJson.decodeFromString(EventsResponse.serializer(), listJson).events
        assertEquals(listOf("a"), visibleEvents(r, ListMode.All, "", Filters(disciplines = setOf(Discipline.Rally)), null, emptyMap()).map { it.id })
        assertEquals(listOf("b"), visibleEvents(r, ListMode.All, "", Filters(region = "Olomoucký kraj"), null, emptyMap()).map { it.id })
        // "Můj kraj" wins over the region filter.
        assertEquals(listOf("a"), visibleEvents(r, ListMode.All, "", Filters(region = "Olomoucký kraj", myRegionOnly = true), "Jihočeský kraj", emptyMap()).map { it.id })
        // Favorites ignore filters.
        assertEquals(listOf("b"), visibleEvents(r, ListMode.Favorites, "", Filters(disciplines = setOf(Discipline.Rally)), null, mapOf("b" to "2026-06-06")).map { it.id })
        assertEquals(listOf("2026-05", "2026-06"), byMonth(r).map { it.first })
    }

    @Test fun parsesRaceLinks() {
        val id = "0123456789abcdef0123456789ABCDEF"
        assertEquals(EventRoute(id.lowercase()), EventRoute.from("https://www.zavody-aut.cz/zavod/$id"))
        assertEquals(EventRoute(id.lowercase(), live = true), EventRoute.from("https://zavody-aut.cz/zavod/$id/zive"))
        assertEquals(EventRoute(id.lowercase()), EventRoute.from("zavodyaut://zavod/$id"))
        assertNull(EventRoute.from("https://www.zavody-aut.cz/zavod/123"))
        assertNull(EventRoute.from("https://example.com/zavod/$id"))
        assertNull(EventRoute.from("https://www.zavody-aut.cz/android"))
    }

    @Test fun distance() {
        // Praha – Brno, about 185 km as the crow flies.
        val km = distanceKm(50.0755, 14.4378, 49.1951, 16.6068)
        assertTrue(km in 180.0..190.0)
    }

    @Test fun closedRoadsWarning() {
        val e = RaceEvent(id = "x", name = "x", dateFrom = "2026-05-15", discipline = Discipline.Vrch)
        assertTrue(e.warnsClosedRoads)
        assertTrue(!e.copy(discipline = Discipline.Okruh).warnsClosedRoads)
        assertTrue(!e.copy(organizerFlag = "postponed").warnsClosedRoads)
    }
}
