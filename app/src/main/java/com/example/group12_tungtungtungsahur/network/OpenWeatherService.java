package com.example.group12_tungtungtungsahur.network;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;
import java.util.List;

public interface OpenWeatherService {
    @GET("geo/1.0/direct")
    Call<List<GeoItem>> geocode(@Query("q") String city, @Query("limit") int limit, @Query("appid") String key);

    @GET("data/2.5/weather")
    Call<WeatherResponse> weather(@Query("lat") double lat, @Query("lon") double lon, @Query("appid") String key, @Query("units") String units);

    @GET("data/2.5/air_pollution")
    Call<AirResponse> air(@Query("lat") double lat, @Query("lon") double lon, @Query("appid") String key);

    class GeoItem { public double lat; public double lon; public String name; public String country; }

    class WeatherResponse {
        public Main main; public Wind wind; public java.util.List<Weather> weather;
        public static class Main { public double temp; }
        public static class Wind { public double speed; }
        public static class Weather { public String main; public String description; }
    }

    class AirResponse {
        public java.util.List<Item> list;
        public static class Item { public Main main; }
        public static class Main { public int aqi; } // 1..5
    }
}
