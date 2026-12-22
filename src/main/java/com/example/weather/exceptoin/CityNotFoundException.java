// CityNotFoundException.java
package com.example.weather.exception;

public class CityNotFoundException extends WeatherAppException {
    public CityNotFoundException(String message) { super(message); }
}