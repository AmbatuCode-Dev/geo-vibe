package io.github.ambatucodedev.betah.ui.component

import androidx.annotation.DrawableRes
import io.github.ambatucodedev.betah.R
import io.github.ambatucodedev.betah.core.model.RequestedAspect

/** The fixed icon for each aspect a user can ask for (design direction, "Ikon dan bukti aspek"). */
@DrawableRes
fun RequestedAspect.iconRes(): Int = when (this) {
    RequestedAspect.POWER_OUTLET -> R.drawable.ic_power
    RequestedAspect.WIFI -> R.drawable.ic_wifi
    RequestedAspect.PRICE -> R.drawable.ic_payments
    RequestedAspect.QUIET -> R.drawable.ic_volume_off
    RequestedAspect.LIVELY -> R.drawable.ic_groups
    RequestedAspect.PARKING -> R.drawable.ic_local_parking
}
