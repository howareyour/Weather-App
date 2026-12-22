// CitySuggestion.java
package com.example.weather.model;

public record CitySuggestion(String name, String country, String state, double lat, double lon) {
    @Override
    public String toString() {
        return (state != null && !state.isBlank())
                ? String.format("%s, %s (%s)", name, state, country)
                : String.format("%s (%s)", name, country);
    }
}