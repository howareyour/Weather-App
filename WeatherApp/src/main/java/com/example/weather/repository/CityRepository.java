package com.example.weather.repository;

import com.example.weather.config.AppConfig;
import com.example.weather.model.CitySuggestion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.Optional;

public class CityRepository {
    private static final Logger log = LoggerFactory.getLogger(CityRepository.class);

    public CityRepository() {
        initTable();
    }

    private Connection getConnection() throws SQLException {
        return DriverManager.getConnection(
                AppConfig.get("db.url"),
                AppConfig.get("db.user"),
                AppConfig.get("db.password")
        );
    }

    private void initTable() {
        String createSchemaSql = "CREATE SCHEMA IF NOT EXISTS weather_db";
        String createTableSql = """
            CREATE TABLE IF NOT EXISTS weather_db.saved_city (
                id INT PRIMARY KEY,
                name VARCHAR(100) NOT NULL,
                country VARCHAR(50),
                state VARCHAR(100),
                lat DOUBLE PRECISION NOT NULL,
                lon DOUBLE PRECISION NOT NULL,
                updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
            )
            """;
        String alterTableSql = """
            ALTER TABLE weather_db.saved_city
            ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
            """;

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(createSchemaSql);
            stmt.execute(createTableSql);
            stmt.execute(alterTableSql);
        } catch (SQLException e) {
            log.error("Ошибка инициализации схемы/таблицы weather_db.saved_city в PostgreSQL", e);
        }
    }

    public void saveLastCity(CitySuggestion city) {
        String sql = """
            INSERT INTO weather_db.saved_city (id, name, country, state, lat, lon, updated_at)
            VALUES (1, ?, ?, ?, ?, ?, NOW())
            ON CONFLICT (id) DO UPDATE SET
                name = EXCLUDED.name,
                country = EXCLUDED.country,
                state = EXCLUDED.state,
                lat = EXCLUDED.lat,
                lon = EXCLUDED.lon,
                updated_at = NOW()
            """;
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, city.name());
            ps.setString(2, city.country());
            ps.setString(3, city.state());
            ps.setDouble(4, city.lat());
            ps.setDouble(5, city.lon());
            ps.executeUpdate();
            log.info("Город '{}' сохранён в weather_db.saved_city", city.name());
        } catch (SQLException e) {
            log.error("Ошибка сохранения города в weather_db.saved_city", e);
        }
    }

    public Optional<CitySuggestion> getLastCity() {
        String sql = "SELECT name, country, state, lat, lon FROM weather_db.saved_city WHERE id = 1";
        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            if (rs.next()) {
                return Optional.of(new CitySuggestion(
                        rs.getString("name"),
                        rs.getString("country"),
                        rs.getString("state"),
                        rs.getDouble("lat"),
                        rs.getDouble("lon")
                ));
            }
        } catch (SQLException e) {
            log.error("Ошибка загрузки последнего города из weather_db.saved_city", e);
        }
        return Optional.empty();
    }
}