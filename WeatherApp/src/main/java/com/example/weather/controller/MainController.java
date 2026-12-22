package com.example.weather.controller;

import com.example.weather.exception.CityNotFoundException;
import com.example.weather.model.CitySuggestion;
import com.example.weather.model.CurrentWeather;
import com.example.weather.model.DailyForecast;
import com.example.weather.repository.CityRepository;
import com.example.weather.service.WeatherService;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.util.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import


        java.time.format.DateTimeFormatter;
import java.util.List;

public class MainController {
    private static final Logger log = LoggerFactory.getLogger(MainController.class);

    @FXML private TextField searchField;
    @FXML private ListView<CitySuggestion> suggestionsList;
    @FXML private ImageView currentIcon;
    @FXML private Label cityLabel, tempLabel, feelsLikeLabel, minMaxLabel, humidityLabel, pressureLabel, windLabel, cloudsLabel, precipLabel;
    @FXML private HBox forecastContainer;

    private final WeatherService weatherService = new WeatherService();
    private final CityRepository cityRepository = new CityRepository();
    private final PauseTransition debounce = new PauseTransition(Duration.millis(350));
    private boolean ignoreSearchChange = false;

    @FXML
    public void initialize() {
        log.info("Приложение запущено. Проверяем сохраненный город в БД...");
        cityRepository.getLastCity().ifPresent(city -> {
            log.info("Загружаем погоду для сохраненного города: {}", city.name());
            loadWeatherForCity(city);
        });

        searchField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (ignoreSearchChange) return;
            debounce.setOnFinished(e -> fetchSuggestions(newVal));
            debounce.playFromStart();
        });

        suggestionsList.setOnMouseClicked(e -> {
            CitySuggestion selected = suggestionsList.getSelectionModel().getSelectedItem();
            if (selected != null) {
                log.info("Пользователь выбрал город из подсказок: {}", selected);
                hideSuggestions();
                ignoreSearchChange = true;
                searchField.setText(selected.name());
                ignoreSearchChange = false;
                cityRepository.saveLastCity(selected);
                loadWeatherForCity(selected);
            }
        });
    }

    private void fetchSuggestions(String query) {
        if (query == null || query.trim().length() < 2) {
            hideSuggestions();
            return;
        }
        log.info("Пользователь вводит текст поиска: '{}'", query);
        Task<List<CitySuggestion>> task = new Task<>() {
            @id86240433 (@Override)
            protected List<CitySuggestion> call() throws Exception {
                return weatherService.searchCities(query);
            }
        };
        task.setOnSucceeded(e -> {
            List<CitySuggestion> list = task.getValue();
            if (list.isEmpty()) hideSuggestions();
            else {
                suggestionsList.getItems().setAll(list);
                suggestionsList.setVisible(true);
                suggestionsList.setManaged(true);
            }
        });
        new Thread(task).start();
    }

    @FXML
    private void onSearchButtonClick() {
        String query = searchField.getText();
        log.info("Пользователь нажал кнопку 'Найти' для запроса: '{}'", query);
        Task<List<CitySuggestion>> task = new Task<>() {
            @id86240433 (@Override)
            protected List<CitySuggestion> call() throws Exception {
                return weatherService.searchCities(query);
            }
        };
        task.setOnSucceeded(e -> {
            List<CitySuggestion> list = task.getValue();
            if (list.isEmpty()) {
                log.error("Город '{}' не найден", query);
                showAlert("Город не найден", "По вашему запросу ничего не найдено.");
            } else {
                hideSuggestions();
                CitySuggestion first = list.get(0);
                cityRepository.saveLastCity(first);
                loadWeatherForCity(first);
            }
        });
        new Thread(task).start();
    }

    private void loadWeatherForCity(CitySuggestion city) {
        Task<Void> task = new Task<>() {
            @id86240433 (@Override)
            protected Void call() throws Exception {
                CurrentWeather current = weatherService.getCurrentWeather(city);
                List<DailyForecast> forecast = weatherService.getFourDayForecast(city);
                Platform.runLater(() -> {
                    selected.name
                    selected.name


                    updateCurrentUI(current);
                    updateForecastUI(forecast);
                });
                return null;
            }
        };
        task.setOnFailed(e -> {
            Throwable ex = task.getException();
            if (ex instanceof CityNotFoundException) showAlert("Ошибка", ex.getMessage());
            else showAlert("Ошибка сети", "Не удалось загрузить погоду. Подробности в логе.");
        });
        new Thread(task).start();
    }

    private void updateCurrentUI(CurrentWeather w) {
        cityLabel.setText(w.cityName() + " (" + w.description() + ")");
        tempLabel.setText(String.format("%.1f°C", w.temp()));
        feelsLikeLabel.setText(String.format("Ощущается как: %.1f°C", w.feelsLike()));
        minMaxLabel.setText(String.format("Мин/Макс: %.1f° / %.1f°", w.tempMin(), w.tempMax()));
        humidityLabel.setText("Влажность: " + w.humidity() + "%");
        pressureLabel.setText("Давление: " + w.pressure() + " гПа");
        windLabel.setText(String.format("Ветер: %.1f м/с (%s)", w.windSpeed(), w.windDirection()));
        cloudsLabel.setText("Облачность: " + w.cloudiness() + "%");
        precipLabel.setText(String.format("Осадки: %.1f мм", w.precipitation()));
        currentIcon.setImage(new Image("https://openweathermap.org/img/wn/" + w.iconCode() + "@2x.png", true));
    }

    private void updateForecastUI(List<DailyForecast> days) {
        forecastContainer.getChildren().clear();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd.MM");
        for (DailyForecast day : days) {
            VBox card = new VBox(6);
            card.getStyleClass().add("card");
            card.setAlignment(Pos.CENTER);
            HBox.setHgrow(card, Priority.ALWAYS);

            Label dateLbl = new Label(day.date().format(fmt));
            dateLbl.setStyle("-fx-font-weight: bold; -fx-text-fill: white; -fx-font-size: 15px;");
            ImageView icon = new ImageView(new Image("https://openweathermap.org/img/wn/" + day.iconCode() + "@2x.png", true));
            icon.setFitWidth(55);
            icon.setFitHeight(55);
            Label statusLbl = new Label(day.status());
            statusLbl.getStyleClass().add("label-info");
            Label avgLbl = new Label(String.format("Средняя: %.1f°C", day.avgTemp()));
            avgLbl.setStyle("-fx-text-fill: white; -fx-font-weight: bold;");
            Label minMaxLbl = new Label(String.format("%.0f° / %.0f°", day.minTemp(), day.maxTemp()));
            minMaxLbl.getStyleClass().add("label-info");

            card.getChildren().addAll(dateLbl, icon, statusLbl, avgLbl, minMaxLbl);
            forecastContainer.getChildren().add(card);
        }
    }

    private void hideSuggestions() {
        suggestionsList.setVisible(false);
        suggestionsList.setManaged(false);
    }

    private void showAlert(String title, String content) {
        Platform.runLater(() -> {
            Alert alert = new Alert(Alert.AlertType.WARNING);
            alert.setTitle(title);
            alert.setHeaderText(null);
            alert.setContentText(content);
            alert.showAndWait();
        });
    }
}