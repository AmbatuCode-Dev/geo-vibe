package io.github.ambatucodedev.betah

import android.app.Application

class BetahApplication : Application() {
    val container: AppContainer by lazy { AppContainer() }
}
