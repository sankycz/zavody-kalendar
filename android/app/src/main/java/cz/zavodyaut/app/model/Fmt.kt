package cz.zavodyaut.app.model

import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToInt

/** Czech dates as on the web (web/src/format.ts). Race dates are 'YYYY-MM-DD' in Czech time. */
object Fmt {
    val prague: ZoneId = ZoneId.of("Europe/Prague")
    private val cs: Locale = Locale.forLanguageTag("cs-CZ")

    private fun f(pattern: String) = DateTimeFormatter.ofPattern(pattern, cs)
    private val monthYearF = f("LLLL yyyy")
    private val monthShortF = f("LLL")
    private val weekdayF = f("EEE")
    private val dayMonthF = f("d. M.")
    private val shortDateF = f("d. M. yyyy")
    private val longDateF = f("EEEE d. MMMM yyyy")
    private val timestampF = f("d. M. yyyy H:mm")

    /** 'YYYY-MM-DD' (or a longer ISO string) → the date. */
    fun date(iso: String): LocalDate? = runCatching { LocalDate.parse(iso.take(10)) }.getOrNull()

    fun today(now: Instant = Instant.now()): LocalDate = now.atZone(prague).toLocalDate()

    /** Today in Prague as 'YYYY-MM-DD'. */
    fun todayIso(now: Instant = Instant.now()): String = today(now).toString()

    /** ISO timestamp from the API ("2026-12-01T05:00:12.345Z", or SQLite's "2026-12-01 05:00:12"). */
    fun timestamp(iso: String): Instant? =
        runCatching { Instant.parse(iso) }.getOrNull()
            ?: runCatching { LocalDateTime.parse(iso.replace(' ', 'T')).atZone(ZoneId.of("UTC")).toInstant() }.getOrNull()

    private fun capitalized(s: String) = s.replaceFirstChar { it.titlecase(cs) }

    /** "Květen 2026" */
    fun monthHeading(iso: String): String = date(iso)?.let { capitalized(monthYearF.format(it)) } ?: iso

    /** "kvě" */
    fun monthShort(iso: String): String = date(iso)?.let { monthShortF.format(it).replace(".", "") } ?: ""

    fun dayNumber(iso: String): String = date(iso)?.dayOfMonth?.toString() ?: ""

    /** "so" or "so–ne" */
    fun weekdays(from: String, to: String?): String {
        val a = date(from) ?: return ""
        val first = weekdayF.format(a)
        val b = to?.takeIf { it != from }?.let(::date) ?: return first
        return "$first–${weekdayF.format(b)}"
    }

    /** "22. 5." or "22. 5. – 23. 5." */
    fun dateRange(from: String, to: String?): String {
        val a = date(from) ?: return from
        val b = to?.takeIf { it != from }?.let(::date) ?: return dayMonthF.format(a)
        return "${dayMonthF.format(a)} – ${dayMonthF.format(b)}"
    }

    /** "sobota 16. května 2026" or "pá 22. 5. – so 23. 5. 2026" */
    fun longDateRange(from: String, to: String?): String {
        val a = date(from) ?: return from
        val b = to?.takeIf { it != from }?.let(::date) ?: return longDateF.format(a)
        return "${weekdayF.format(a)} ${dayMonthF.format(a)} – ${weekdayF.format(b)} ${shortDateF.format(b)}"
    }

    fun shortDate(iso: String): String = date(iso)?.let { shortDateF.format(it) } ?: iso

    fun formatTimestamp(iso: String): String = timestamp(iso)?.let(::formatTimestamp) ?: iso

    fun formatTimestamp(instant: Instant): String = timestampF.format(instant.atZone(prague))

    /** Days from today to the start; negative when it already started. */
    fun daysUntil(iso: String, now: Instant = Instant.now()): Int {
        val d = date(iso) ?: return 0
        return ChronoUnit.DAYS.between(today(now), d).toInt()
    }

    /** "dnes", "zítra", "právě probíhá", "za 3 dny", "za 9 dní" or null. */
    fun relativeDay(from: String, to: String?, now: Instant = Instant.now()): String? {
        val d = daysUntil(from, now)
        return when {
            d == 0 -> "dnes"
            d == 1 -> "zítra"
            d < 0 && to != null && daysUntil(to, now) >= 0 -> "právě probíhá"
            d in 2..4 -> "za $d dny"
            d in 5..14 -> "za $d dní"
            else -> null
        }
    }

    /** "den", "dny", "dní" after a number of days. */
    fun daysWord(n: Int): String = when {
        n == 1 -> "den"
        n in 2..4 -> "dny"
        else -> "dní"
    }

    /** "08:04" → "8:04" */
    fun shortTime(t: String): String = if (t.length == 5 && t.startsWith("0")) t.drop(1) else t

    /** Lowercased, without diacritics: 'Železné hory' → 'zelezne hory'. */
    fun fold(s: String): String =
        Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "").lowercase(cs)

    /** "800 m", "12 km", "124 km" */
    fun distance(km: Double): String =
        if (km < 1) "${(km * 1000 / 100).roundToInt() * 100} m" else "${km.roundToInt()} km"
}
