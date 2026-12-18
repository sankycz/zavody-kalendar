package cz.zavodyaut.app

import android.app.Application
import org.maplibre.android.MapLibre

class ZavodyAutApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // MapLibre with OpenFreeMap needs no access token.
        MapLibre.getInstance(this)
    }
}
