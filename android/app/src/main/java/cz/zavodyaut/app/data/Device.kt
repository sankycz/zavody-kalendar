package cz.zavodyaut.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Looper
import android.provider.CalendarContract
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import cz.zavodyaut.app.model.EventDetail
import cz.zavodyaut.app.model.Fmt
import cz.zavodyaut.app.model.RaceEvent
import java.time.ZoneOffset

/** Whether the phone has a working internet connection, updated live. */
@Composable
fun rememberOnline(): Boolean {
    val context = LocalContext.current
    val cm = remember { context.getSystemService(ConnectivityManager::class.java) }
    var online by remember { mutableStateOf(cm.isOnline()) }
    DisposableEffect(cm) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { online = true }
            override fun onLost(network: Network) { online = cm.isOnline() }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) { online = cm.isOnline() }
        }
        cm.registerDefaultNetworkCallback(callback)
        onDispose { cm.unregisterNetworkCallback(callback) }
    }
    return online
}

private fun ConnectivityManager.isOnline(): Boolean =
    getNetworkCapabilities(activeNetwork)?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true

/** Approximate location ("Nejblíž mně"): asked for on tap, used on the device only. */
object Locator {
    fun hasPermission(context: Context) =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun current(context: Context, onResult: (Location?) -> Unit) {
        if (!hasPermission(context)) return onResult(null)
        val lm = context.getSystemService(LocationManager::class.java)
        val provider = when {
            lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            else -> return onResult(null)
        }
        // A recent fix is good enough for "about a kilometre"; else ask for a fresh one.
        val last = runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
        if (last != null && System.currentTimeMillis() - last.time < 10 * 60_000) return onResult(last)
        val main = ContextCompat.getMainExecutor(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            lm.getCurrentLocation(provider, null, main) { loc -> onResult(loc ?: last) }
        } else {
            @Suppress("DEPRECATION")
            lm.requestSingleUpdate(provider, { loc -> onResult(loc) }, Looper.getMainLooper())
        }
    }
}

/** Handing over to other apps: browser, maps, calendar, share sheet. */
object Handoff {
    /** A web page in a Custom Tab (the user's browser, inside the app). */
    fun open(context: Context, url: String) {
        val uri = Uri.parse(url)
        try {
            CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, uri)
        } catch (_: ActivityNotFoundException) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        }
    }

    /** Directions to the track (or the town centre) in the user's maps app. */
    fun navigate(context: Context, lat: Double, lng: Double) {
        val nav = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=$lat,$lng&mode=d"))
        val geo = Intent(Intent.ACTION_VIEW, Uri.parse("geo:$lat,$lng?q=$lat,$lng"))
        for (intent in listOf(nav, geo)) {
            try {
                context.startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
            }
        }
        open(context, "https://www.google.com/maps/dir/?api=1&destination=$lat,$lng&travelmode=driving")
    }

    /**
     * A prefilled all-day event in the calendar app. The user confirms it there,
     * so the app needs no calendar permission and never sees the calendar.
     */
    fun addToCalendar(context: Context, e: EventDetail): Boolean {
        val start = Fmt.date(e.dateFrom) ?: return false
        val end = (e.dateTo?.let(Fmt::date) ?: start).plusDays(1)
        val notes = listOfNotNull(e.series, e.organizer?.let { "Pořadatel: $it" }, e.websiteUrl, Api.pageUrl(e.id))
        val intent = Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, e.name)
            .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
            // All-day events are stored at UTC midnight.
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, start.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, end.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli())
            .putExtra(CalendarContract.Events.EVENT_LOCATION, listOfNotNull(e.venue, e.locationName).firstOrNull())
            .putExtra(CalendarContract.Events.DESCRIPTION, notes.joinToString("\n"))
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    fun share(context: Context, e: RaceEvent) {
        val text = listOfNotNull(e.name, Fmt.dateRange(e.dateFrom, e.dateTo), e.locationName).joinToString(" · ") +
            "\n" + Api.pageUrl(e.id)
        val send = Intent(Intent.ACTION_SEND).setType("text/plain")
            .putExtra(Intent.EXTRA_SUBJECT, e.name)
            .putExtra(Intent.EXTRA_TEXT, text)
        context.startActivity(Intent.createChooser(send, null))
    }
}
