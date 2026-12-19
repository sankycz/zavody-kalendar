package cz.zavodyaut.app.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** How bright the map is while the phone is in dark mode (the light mode always has the light map). */
@Serializable
enum class MapTone(val label: String, private val style: String) {
    @SerialName("dark") Dark("Tmavá", "dark"),
    @SerialName("medium") Medium("Střední", "fiord"),
    @SerialName("light") Light("Světlá", "liberty");

    companion object {
        fun styleUrl(dark: Boolean, tone: MapTone) =
            "https://tiles.openfreemap.org/styles/${(if (dark) tone else Light).style}"
    }
}
