package com.example.group12_tungtungtungsahur.suggest;

public class SuggestionEngine {
    // Simple heuristics
    public static String cyclingAdvice(int aqi, double wind, double tempC) {
        if (aqi >= 4) {
            return "Air quality is poor (AQI " + aqi + "). Skip cycling; try indoor eco activities 🌱.";
        }
        if (wind > 9.0) {
            return "Windy (" + String.format("%.1f", wind) + " m/s). Consider a short ride or postpone 🚴‍♂️💨.";
        }
        if (tempC < 18) {
            return "Cool at " + String.format("%.0f", tempC) + "°C — bring a light layer for cycling.";
        }
        if (tempC > 34) {
            return "Hot at " + String.format("%.0f", tempC) + "°C — hydrate and ride early/late.";
        }
        return "Great day for cycling! AQI " + aqi + ", " + String.format("%.0f", tempC) + "°C — go for it 🚴‍♀️";
    }
}
