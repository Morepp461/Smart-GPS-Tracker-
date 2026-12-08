package com.example.mountain

enum class TemperatureSource {
    PHONE_AMBIENT_SENSOR,
    WEARABLE_AMBIENT_SENSOR,
    WEATHER_OBSERVATION,
    WEATHER_FORECAST
}

data class TemperatureReading(
    val celsius: Double,
    val source: TemperatureSource,
    val measuredAtMs: Long,
    val receivedAtMs: Long,
    val providerOrDevice: String? = null
) {
    init {
        require(celsius.isFinite() && celsius in -90.0..70.0) { "Temperature value is outside the supported range." }
        require(measuredAtMs > 0L && receivedAtMs > 0L)
    }

    fun isStale(nowMs: Long, maxAgeMs: Long = 30 * 60 * 1000L): Boolean =
        nowMs - measuredAtMs > maxAgeMs || measuredAtMs > nowMs + 5 * 60 * 1000L
}

/** Explicitly excludes battery/device thermal readings: they are not ambient temperature. */
object TemperatureResolver {
    fun latest(readings: List<TemperatureReading>, nowMs: Long): TemperatureReading? =
        readings.filter { !it.isStale(nowMs) }.maxByOrNull { it.measuredAtMs }
}
