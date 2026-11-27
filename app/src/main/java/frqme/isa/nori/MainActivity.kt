package frqme.isa.nori

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.fillMaxSize
import frqme.isa.nori.ui.NoriLauncherRoot
import frqme.isa.nori.ui.theme.NoriTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NoriTheme {
                NoriLauncherRoot(modifier = Modifier.fillMaxSize())
            }
        }
    }
}
