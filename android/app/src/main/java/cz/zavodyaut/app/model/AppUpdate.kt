package cz.zavodyaut.app.model

import kotlinx.serialization.Serializable

/** The APK on our website (GET /api/app/android): its version and download page. */
@Serializable
data class AndroidRelease(
    val version: String,
    val versionCode: Int,
    val page: String,
)

/**
 * The release to offer in the "Je nová verze" notice, or null: only a newer build than the
 * installed one, not one the user closed the notice for, and never in an app from Google Play
 * (Play updates it itself).
 */
fun updateNotice(release: AndroidRelease?, installed: Int, dismissed: Int, fromPlay: Boolean): AndroidRelease? =
    release?.takeIf { !fromPlay && it.versionCode > installed && it.versionCode > dismissed }
