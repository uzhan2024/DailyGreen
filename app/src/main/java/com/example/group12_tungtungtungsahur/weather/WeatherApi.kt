package com.example.group12_tungtungtungsahur.weather

import retrofit2.http.GET
import retrofit2.http.Query

// Minimal response models
data class WeatherResponse(
    val main: Main?,
    val weather: List<Cond>?
) {
    data class Main(val temp: Double?)
    data class Cond(val description: String?)
}

data class AirResponse(val list: List<Item>?) {
    data class Item(val main: Aqi?)
    data class Aqi(val aqi: Int?)
}

interface WeatherApi {
    // Current weather
    @GET("data/2.5/weather")
    suspend fun getCurrent(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("appid") appId: String,
        @Query("units") units: String = "metric" // get °C
    ): WeatherResponse

    // Air quality index
    @GET("data/2.5/air_pollution")
    suspend fun getAir(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("appid") appId: String
    ): AirResponse
}
