package io.github.ambatucodedev.betah.core.data.weather

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Query

/** The Open-Meteo forecast endpoint, current conditions only. No API key is needed. */
internal interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun current(
        @Query("latitude") latitude: String,
        @Query("longitude") longitude: String,
        @Query("current") variables: String = "precipitation,temperature_2m"
    ): OpenMeteoResponse
}

@Serializable
internal data class OpenMeteoResponse(val current: Current) {
    /**
     * [precipitation] is the sum over the preceding [intervalSeconds], in millimetres. Open-Meteo
     * uses 15-minute intervals for current conditions.
     */
    @Serializable
    data class Current(
        @SerialName("interval") val intervalSeconds: Int = 3600,
        val precipitation: Double,
        @SerialName("temperature_2m") val temperatureC: Double
    ) {
        val rainMmPerHour: Double
            get() = (precipitation * 3600.0 / intervalSeconds.coerceAtLeast(1)).coerceAtLeast(0.0)
    }
}
