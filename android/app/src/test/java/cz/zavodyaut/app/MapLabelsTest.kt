package cz.zavodyaut.app

import cz.zavodyaut.app.model.showsPlaceName
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapLabelsTest {
    @Test
    fun placeLabelsOfTheBasemapAreSwitchedToCzech() {
        // OpenFreeMap Liberty / Dark: English first ("Prague", "Czechia").
        assertTrue(showsPlaceName("""["case",["has","name:nonlatin"],["concat",["get","name:latin"],"\n",["get","name:nonlatin"]],["coalesce",["get","name_en"],["get","name"]]]"""))
        assertTrue(showsPlaceName("""["get","name"]"""))
        // Road numbers and house numbers stay.
        assertFalse(showsPlaceName("""["to-string",["get","ref"]]"""))
        assertFalse(showsPlaceName("""["get","housenumber"]"""))
        assertFalse(showsPlaceName(null))
    }
}
