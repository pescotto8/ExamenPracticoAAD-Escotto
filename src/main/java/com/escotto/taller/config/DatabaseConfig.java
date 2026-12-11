package com.escotto.taller.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;

/**
 * Singleton con el pool de conexiones HikariCP que usa {@code JdbcService}.
 */
public final class DatabaseConfig {

    private static HikariDataSource dataSource;

    private DatabaseConfig() {
    }

    /**
     * Crea el pool la primera vez que se pide (inicialización perezosa).
     *
     * @return el {@link DataSource} compartido
     */
    public static synchronized DataSource getDataSource() {
        if (dataSource == null) {
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(AppProperties.get("DB_URL"));
            config.setUsername(AppProperties.get("DB_USER"));
            config.setPassword(AppProperties.get("DB_PASSWORD"));
            config.setMaximumPoolSize(10);
            dataSource = new HikariDataSource(config);
        }
        return dataSource;
    }

    /** Cierra el pool al terminar la aplicación. */
    public static synchronized void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
