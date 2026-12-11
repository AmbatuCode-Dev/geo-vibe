package io.github.ambatucodedev.betah.core.data

import android.content.Context
import io.github.ambatucodedev.betah.core.data.local.BetahDatabase
import io.github.ambatucodedev.betah.core.data.reviews.RoomUserReviews
import io.github.ambatucodedev.betah.core.data.weather.OpenMeteoWeatherSource
import io.github.ambatucodedev.betah.core.model.AspectClassifier
import io.github.ambatucodedev.betah.core.model.UserReviews
import io.github.ambatucodedev.betah.core.model.WeatherSource

/**
 * What the app keeps on the device: the weather cache and the user's reviews, both in one Room
 * database. Room stays inside core:data; the app only sees the contracts. Create one per process.
 */
class DeviceData(context: Context) {
    private val database = BetahDatabase.build(context.applicationContext)

    val weatherSource: WeatherSource = OpenMeteoWeatherSource.create(database.weatherCacheDao())

    fun userReviews(classifier: AspectClassifier): UserReviews =
        RoomUserReviews(database.userReviewDao(), classifier)
}
