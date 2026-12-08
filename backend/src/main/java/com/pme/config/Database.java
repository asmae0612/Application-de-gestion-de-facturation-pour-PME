package com.pme.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.flywaydb.core.Flyway;

import javax.sql.DataSource;

public class Database {

    private static HikariDataSource dataSource;

    public static synchronized DataSource getDataSource() {
        if (dataSource == null) {
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(System.getenv().getOrDefault(
                    "DB_URL", "jdbc:postgresql://localhost:5433/facturation?sslmode=disable"));
            config.setUsername(System.getenv().getOrDefault("DB_USER", "admin"));
            config.setPassword(System.getenv().getOrDefault("DB_PASSWORD", "admin"));
            config.setMaximumPoolSize(10);
            dataSource = new HikariDataSource(config);
        }
        return dataSource;
    }

    public static void migrate() {
        Flyway flyway = Flyway.configure()
                .dataSource(getDataSource())
                .load();
        flyway.repair();
        flyway.migrate();
    }
}