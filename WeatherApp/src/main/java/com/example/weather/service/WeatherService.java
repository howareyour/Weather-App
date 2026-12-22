package com.example.weather.service;

import com.example.weather.config.AppConfig;
import com.example.weather.exception.CityNotFoundException;
import com.example.weather.exception.WeatherApiException;
import com.example.weather.model.CitySuggestion;
import com.example.weather.model.CurrentWeather;
import com.example.weather.model.DailyForecast;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;

public class WeatherService {
    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper mapper = new ObjectMapper();
    private final String apiKey = AppConfig.get("owm.api.key");

    public List<CitySuggestion> searchCities(String query) throws WeatherApiException {
        try {
            String encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
            String url = String.format("http://api.openweathermap.org/geo/1.0/direct?q=%s&limit=5&appid=%s&lang=ru", encoded, apiKey);
            JsonNode root = sendGet(url);
            List<CitySuggestion> result = new ArrayList<>();
            for (JsonNode node : root) {
                String name = node.has("local_names") && node.get("local_names").has("ru")
                        ? node.get("local_names").get("ru").asText()
                        : node.get("name").asText();
                result.add(new CitySuggestion(
                        name, node.path("country").asText(""), node.path("state").asText(""),
                        node.get("lat").asDouble(), node.get("lon").asDouble()
                ));
            }
            return result;
        } catch (Exception e) {
            log.error("Ошибка геокодера для запроса: {}", query, e);
            throw new WeatherApiException("Ошибка поиска городов", e);
        }
    }

    public CurrentWeather getCurrentWeather(CitySuggestion city) throws WeatherApiException, CityNotFoundException {
        try {
            String url = String.format(Locale.US,
                    "https://api.openweathermap.org/data/2.5/weather?lat=%.4f&lon=%.4f&units=metric&lang=ru&appid=%s",
                    city.lat(), city.lon(), apiKey);
            JsonNode root = sendGet(url);
            if (root.has("cod") && root.get("cod").asInt() == 404) {
                throw new CityNotFoundException("Город не найден: " + city.name());
            }

            JsonNode main = root.get("main");
            JsonNode wind = root.get("wind");
            JsonNode weather = root.get("weather").get(0);

            double precip = 0.0;
            if (root.has("rain")) precip += root.get("rain").path("1h").asDouble(0.0);
            if (root.has("snow")) precip += root.get("snow").path("1h").asDouble(0.0);

            return new CurrentWeather(
                    city.name(),
                    main.get("temp").asDouble(), main.get("feels_like").asDouble(),
                    main.get("temp_min").asDouble(), main.get("temp_max").asDouble(),
                    main.get("humidity").asInt(), main.get("pressure").asInt(),
                    wind.get("speed").asDouble(), degToCompass(wind.path("deg").asInt(0)),
                    root.get("clouds").get("all").asInt(), precip,
                    weather.get("description").asText(), weather.get("icon").asText()
            );
        } catch (CityNotFoundException e) {
            log.error("Город не найден", e);
            throw e;
        } catch (Exception e) {
            log.error("Ошибка текущей погоды для {}", city.name(), e);
            throw new WeatherApiException("Ошибка получения текущей погоды", e);
        }
    }

    public List<DailyForecast> getFourDayForecast(CitySuggestion city) throws WeatherApiException {
        try {
            String url = String.format(Locale.US,
                    "https://api.openweathermap.org/data/2.5/forecast?lat=%.4f&lon=%.4f&units=metric&lang=ru&appid=%s",
                    city.lat(), city.lon(), apiKey);
            JsonNode list = sendGet(url).get("list");

            LocalDate today = LocalDate.now();
            Map<LocalDate, List<JsonNode>> byDate = new TreeMap<>();

            for (JsonNode item : list) {
                LocalDate date = Instant.ofEpochSecond(item.get("dt").asLong())
                        .atZone(ZoneId.systemDefault()).toLocalDate();
                if (date.isAfter(today)) {
                    byDate.computeIfAbsent(date, k -> new ArrayList<>()).add(item);
                }
            }

            return byDate.entrySet().stream().limit(4).map(entry -> {
                List<JsonNode> items = entry.getValue();
                double avg = items.stream().mapToDouble(n -> n.get("main").get("temp").asDouble()).average().orElse(0);
                double min = items.stream().mapToDouble(n -> n.get("main").get("temp_min").asDouble()).min().orElse(0);
                double max = items.stream().mapToDouble(n -> n.get("main").get("temp_max").asDouble()).max().orElse(0);
                JsonNode mid = items.get(items.size() / 2);
                return new DailyForecast(
                        entry.getKey(),
                        mid.get("weather").get(0).get("description").asText(),
                        avg, min, max,
                        mid.get("weather").get(0).get("icon").asText()
                );
            }).collect(Collectors.toList());
        } catch (Exception e) {
            log.error("Ошибка прогноза на 4 дня для {}", city.name(), e);
            throw new WeatherApiException("Ошибка получения прогноза на 4 дня", e);
        }
    }

    private JsonNode sendGet(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder().uri(URI.create(url)).GET().build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        return mapper.readTree(response.body());
    }

    private String degToCompass(int deg) {
        String[] dirs = {"Северный", "Северо-восточный", "Восточный", "Юго-восточный",
                         "Южный", "Юго-западный", "Западный", "Северо-западный"};
        return dirs[(int) Math.round(((deg % 360) / 45.0)) % 8];
    }
}
