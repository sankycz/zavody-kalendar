package cz.zavodyaut.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cz.zavodyaut.app.data.Api
import cz.zavodyaut.app.model.AndroidRelease

/** "Je nová verze" at the top: a newer APK is on the website (app installed from the web). */
@Composable
fun UpdateBanner(release: AndroidRelease, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val uri = LocalUriHandler.current
    Surface(
        modifier = modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp,
        shadowElevation = 2.dp,
    ) {
        Row(Modifier.padding(start = 14.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Je nová verze ${release.version}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("Stáhni ji z našeho webu.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Button(
                onClick = { uri.openUri(Api.BASE + release.page) },
                colors = ButtonDefaults.buttonColors(containerColor = Brand.accent, contentColor = Color.White),
            ) { Text("Stáhnout") }
            IconButton(onClick = onDismiss) { Icon(Icons.Filled.Close, contentDescription = "Zavřít") }
        }
    }
}
