package com.example.group12_tungtungtungsahur.suggest;

import android.util.Log;
import com.example.group12_tungtungtungsahur.network.OpenWeatherService;
import com.example.group12_tungtungtungsahur.network.RetrofitClient;
import java.io.IOException;
import java.util.List;
import retrofit2.Response;

public class WeatherRepository {
    private final OpenWeatherService api = RetrofitClient.get().create(OpenWeatherService.class);
    private final String apiKey;
    public WeatherRepository(String key) { this.apiKey = key; }

    public Result fetchCitySummary(String city) {
        try {
            Response<List<OpenWeatherService.GeoItem>> geo = api.geocode(city, 1, apiKey).execute();
            if (!geo.isSuccessful() || geo.body() == null || geo.body().isEmpty()) return Result.error("City not found");

            double lat = geo.body().get(0).lat, lon = geo.body().get(0).lon;

            Response<OpenWeatherService.WeatherResponse> w = api.weather(lat, lon, apiKey, "metric").execute();
            Response<OpenWeatherService.AirResponse> a = api.air(lat, lon, apiKey).execute();

            if (!w.isSuccessful() || !a.isSuccessful() || w.body() == null || a.body() == null) {
                return Result.error("API error");
            }

            double temp = w.body().main != null ? w.body().main.temp : Double.NaN;
            double wind = w.body().wind != null ? w.body().wind.speed : Double.NaN;
            int aqi = (a.body().list != null && !a.body().list.isEmpty()) ? a.body().list.get(0).main.aqi : 3;

            String suggestion = SuggestionEngine.cyclingAdvice(aqi, wind, temp);
            return Result.ok(temp, wind, aqi, suggestion);
        } catch (IOException e) {
            Log.e("WeatherRepo", "fetchCitySummary", e);
            return Result.error("Network error");
        }
    }

    public static class Result {
        public boolean ok; public String error;
        public double temp; public double wind; public int aqi;
        public String suggestion;

        public static Result ok(double t, double w, int aqi, String s) {
            Result r = new Result(); r.ok = true; r.temp = t; r.wind = w; r.aqi = aqi; r.suggestion = s; return r;
        }
        public static Result error(String e) {
            Result r = new Result(); r.ok = false; r.error = e; return r;
        }
    }
}
