package io.github.ambatucodedev.betah.ui.about

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

/**
 * The installed `versionName`, read at runtime so the build needs no `BuildConfig`. `null` when
 * the package can't be read.
 */
fun appVersionName(context: Context): String? = try {
    val pm = context.packageManager
    val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(context.packageName, 0)
    }
    info.versionName
} catch (_: PackageManager.NameNotFoundException) {
    null
}
