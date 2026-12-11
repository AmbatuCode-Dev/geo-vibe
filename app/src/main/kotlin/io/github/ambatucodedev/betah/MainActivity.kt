package io.github.ambatucodedev.betah

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import io.github.ambatucodedev.betah.ui.navigation.BetahNavHost
import io.github.ambatucodedev.betah.ui.theme.BetahTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BetahTheme {
                BetahNavHost(Modifier.fillMaxSize())
            }
        }
    }
}
