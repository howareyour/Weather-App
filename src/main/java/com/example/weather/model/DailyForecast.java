// DailyForecast.java
package com.example.weather.model;

import java.time.LocalDate;

public record DailyForecast(
        LocalDate date, String status, double avgTemp,
        double minTemp, double maxTemp, String iconCode
) {}