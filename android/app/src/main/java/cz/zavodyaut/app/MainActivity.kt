package cz.zavodyaut.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import cz.zavodyaut.app.data.AppModel
import cz.zavodyaut.app.model.EventRoute
import cz.zavodyaut.app.ui.AppRoot
import cz.zavodyaut.app.ui.ZavodyTheme

class MainActivity : ComponentActivity() {
    private val model: AppModel by viewModels()

    /** A race link waiting to be opened (App Link from the web or the widget). */
    private var link by mutableStateOf<EventRoute?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // Splash until the saved list (or the network) answers, at most a moment.
        val started = System.currentTimeMillis()
        splash.setKeepOnScreenCondition { model.events.isEmpty() && model.loading && System.currentTimeMillis() - started < 1500 }
        enableEdgeToEdge()
        if (savedInstanceState == null) link = routeOf(intent)
        setContent {
            ZavodyTheme {
                AppRoot(model, link) { link = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        routeOf(intent)?.let { link = it }
    }

    private fun routeOf(intent: Intent?): EventRoute? =
        intent?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString?.let(EventRoute::from)
}
