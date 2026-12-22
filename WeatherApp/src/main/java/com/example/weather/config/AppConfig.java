package com.example.weather.config;

import java.io.InputStream;
import java.util.Properties;

public class AppConfig {
    private static final Properties props = new Properties();

    static {
        try (InputStream is = AppConfig.class.getResourceAsStream("/config.properties")) {
            if (is == null) {
                throw new RuntimeException("Файл config.properties не найден в src/main/resources");
            }
            props.load(is);
        } catch (Exception e) {
            throw new RuntimeException("Ошибка загрузки config.properties", e);
        }
    }

    public static String get(String key) {
        return props.getProperty(key);
    }
}
