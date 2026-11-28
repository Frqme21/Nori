package frqme.isa.nori

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import frqme.isa.nori.ui.NoriLauncherRoot
import frqme.isa.nori.ui.theme.NoriTheme
import frqme.isa.nori.workshop.WorkshopAuthStore

class MainActivity : ComponentActivity() {
    private var homeIntentTick by mutableIntStateOf(0)
    private var authTick by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WorkshopAuthStore.load(this)
        if (isHomeIntent(intent)) homeIntentTick++
        handleAuthIntent(intent)
        setContent {
            NoriTheme {
                NoriLauncherRoot(
                    modifier = Modifier.fillMaxSize(),
                    homeIntentTick = homeIntentTick,
                    authTick = authTick,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (isHomeIntent(intent)) homeIntentTick++
        handleAuthIntent(intent)
    }

    private fun handleAuthIntent(intent: Intent?) {
        val auth = WorkshopAuthStore.consume(intent) ?: return
        WorkshopAuthStore.save(this, auth.token, auth.username, auth.avatarUrl)
        authTick++
    }

    private fun isHomeIntent(intent: Intent?): Boolean =
        intent?.action == Intent.ACTION_MAIN &&
            intent.categories?.contains(Intent.CATEGORY_HOME) == true
}
