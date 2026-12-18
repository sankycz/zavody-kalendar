package cz.zavodyaut.app.data

import android.content.Context
import cz.zavodyaut.app.BuildConfig
import cz.zavodyaut.app.model.ApiJson
import cz.zavodyaut.app.model.PlainJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.time.Instant
import java.util.concurrent.TimeUnit

/** A response and, when it came from the copy saved in the phone, when that copy was saved. */
data class Fetched<T>(
    val value: T,
    /** null = fresh from the network; an instant = no signal, the saved copy from then. */
    val savedAt: Instant?,
)

class NotFoundException : IOException("Závod nenalezen.")
class HttpException(val code: Int) : IOException("Server odpověděl chybou $code.")

/**
 * Read-only API of www.zavody-aut.cz. Every successful response is kept in the app's files,
 * so what the app showed once also works without signal at the track
 * (network first with a short timeout: weak signal is worse than none). Same as ios/…/Data/API.swift.
 */
class Api(context: Context) {
    companion object {
        const val BASE = "https://www.zavody-aut.cz"

        /** Public web page of a race (sharing, calendar entry). */
        fun pageUrl(id: String) = "$BASE/zavod/$id"
    }

    private val dir = File(context.filesDir, "api").apply { mkdirs() }

    private val client = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            chain.proceed(
                chain.request().newBuilder()
                    .header("Accept", "application/json")
                    .header("User-Agent", "ZavodyAut-Android/${BuildConfig.VERSION_NAME}")
                    .build(),
            )
        }
        .build()

    /** Network first; without signal (or on a server error) the saved copy. */
    suspend fun <T> get(path: String, strategy: DeserializationStrategy<T>): Fetched<T> =
        fetch(BASE + path, path, strategy, ApiJson)

    /** An outside service (weather, radar) with the same network-first, saved-copy behaviour. */
    suspend fun <T> external(url: String, key: String, strategy: DeserializationStrategy<T>): Fetched<T> =
        fetch(url, key, strategy, PlainJson)

    private suspend fun <T> fetch(url: String, key: String, strategy: DeserializationStrategy<T>, json: Json): Fetched<T> =
        withContext(Dispatchers.IO) {
            val file = cacheFile(key)
            try {
                client.newCall(Request.Builder().url(url).build()).execute().use { res ->
                    if (res.code == 404) throw NotFoundException()
                    if (!res.isSuccessful) throw HttpException(res.code)
                    val body = res.body.string()
                    val value = json.decodeFromString(strategy, body)
                    val tmp = File(dir, file.name + ".tmp")
                    tmp.writeText(body)
                    tmp.renameTo(file)
                    Fetched(value, null)
                }
            } catch (e: NotFoundException) {
                throw e
            } catch (e: Exception) {
                cachedSync(key, strategy, json) ?: throw e
            }
        }

    /** The saved copy only (instant start before the network answers). */
    suspend fun <T> cached(path: String, strategy: DeserializationStrategy<T>): Fetched<T>? =
        withContext(Dispatchers.IO) { cachedSync(path, strategy, ApiJson) }

    private fun <T> cachedSync(key: String, strategy: DeserializationStrategy<T>, json: Json): Fetched<T>? {
        val file = cacheFile(key)
        if (!file.exists()) return null
        return runCatching { Fetched(json.decodeFromString(strategy, file.readText()), Instant.ofEpochMilli(file.lastModified())) }
            .getOrNull()
    }

    private fun cacheFile(key: String): File =
        File(dir, key.map { if (it.isLetterOrDigit()) it else '_' }.joinToString("") + ".json")
}
