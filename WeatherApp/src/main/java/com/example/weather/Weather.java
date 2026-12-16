// WeatherApp.java
package com.example.weather;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class WeatherApp extends Application {
    @id86240433 (@Override)
    public void start(Stage stage) throws Exception {
        FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/main-view.fxml"));
        Scene scene = new Scene(loader.load(), 780, 560);
        stage.setTitle("Прогноз погоды");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) { launch(); }
}