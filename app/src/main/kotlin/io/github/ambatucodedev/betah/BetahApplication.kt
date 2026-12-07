package io.github.ambatucodedev.betah

import android.app.Application
import android.content.pm.ApplicationInfo
import io.github.ambatucodedev.betah.core.data.bundle.AssetBundleReader

class BetahApplication : Application() {
    val container: AppContainer by lazy {
        val isDebuggable = (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
        AppContainer(AssetBundleReader(assets), allowStandInClassifier = isDebuggable)
    }
}
