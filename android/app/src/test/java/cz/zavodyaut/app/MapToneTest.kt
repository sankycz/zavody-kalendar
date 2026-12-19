package cz.zavodyaut.app

import cz.zavodyaut.app.model.MapTone
import org.junit.Assert.assertEquals
import org.junit.Test

class MapToneTest {
    @Test
    fun brightnessAppliesOnlyInDarkMode() {
        val base = "https://tiles.openfreemap.org/styles"
        for (tone in MapTone.entries) assertEquals("$base/liberty", MapTone.styleUrl(dark = false, tone))
        assertEquals("$base/dark", MapTone.styleUrl(dark = true, MapTone.Dark))
        assertEquals("$base/fiord", MapTone.styleUrl(dark = true, MapTone.Medium))
        assertEquals("$base/liberty", MapTone.styleUrl(dark = true, MapTone.Light))
    }
}
