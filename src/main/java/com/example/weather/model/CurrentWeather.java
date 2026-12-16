// CurrentWeather.java
package com.example.weather.model;

public record CurrentWeather(
        String cityName, double temp, double feelsLike,
        double tempMin, double tempMax, int humidity,
        int pressure, double windSpeed, String windDirection,
        int cloudiness, double precipitation,
        String description, String iconCode
) {}