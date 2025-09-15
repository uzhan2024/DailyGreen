package com.example.group12_tungtungtungsahur.weather

class WeatherRepository(
    private val api: WeatherApi,
    private val apiKey: String
) {
    data class Snapshot(
        val tempC: Double?,
        val condition: String?,
        val aqiIndex: Int?
    )

    suspend fun load(lat: Double, lon: Double): Snapshot {
        // Try both endpoints; never throw up to UI
        val weather = runCatching { api.getCurrent(lat, lon, apiKey) }.getOrNull()
        val air = runCatching { api.getAir(lat, lon, apiKey) }.getOrNull()

        val temp = weather?.main?.temp
        val cond = weather?.weather?.firstOrNull()?.description
        val aqi = air?.list?.firstOrNull()?.main?.aqi

        return Snapshot(
            tempC = temp,
            condition = cond,
            aqiIndex = aqi
        )
    }
}
