package io.github.ambatucodedev.betah

import android.app.Application
import io.github.ambatucodedev.betah.core.data.bundle.AssetBundleReader

class BetahApplication : Application() {
    val container: AppContainer by lazy { AppContainer(AssetBundleReader(assets)) }
}
