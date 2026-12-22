package cz.zavodyaut.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.android.play.core.review.ReviewManagerFactory
import cz.zavodyaut.app.data.AppModel
import cz.zavodyaut.app.model.EventRoute
import cz.zavodyaut.app.ui.AppRoot
import cz.zavodyaut.app.ui.ZavodyTheme
import kotlinx.coroutines.delay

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
            LaunchedEffect(model.askForReview) {
                if (!model.askForReview) return@LaunchedEffect
                delay(1500) // let the star on the favorite settle first
                requestReview()
                model.reviewShown()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        routeOf(intent)?.let { link = it }
    }

    /** Google Play's rating dialog. Outside Google Play (APK from the web) nothing shows. */
    private fun requestReview() {
        val manager = ReviewManagerFactory.create(this)
        manager.requestReviewFlow().addOnCompleteListener { task ->
            if (task.isSuccessful) manager.launchReviewFlow(this, task.result)
        }
    }

    private fun routeOf(intent: Intent?): EventRoute? =
        intent?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString?.let(EventRoute::from)
}
