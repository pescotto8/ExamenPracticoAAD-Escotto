package com.escotto.taller.config;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import javax.sql.DataSource;

/**
 * Singleton con el pool de conexiones HikariCP que usa {@code JdbcService}.
 * Las credenciales se leen de las variables de entorno DB_URL, DB_USER y DB_PASSWORD.
 */
public class DatabaseConfig {

    private static HikariDataSource dataSource;

    static {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl(System.getenv("DB_URL"));
        config.setUsername(System.getenv("DB_USER"));
        config.setPassword(System.getenv("DB_PASSWORD"));
        config.setMaximumPoolSize(10);
        dataSource = new HikariDataSource(config);
    }

    /**
     * @return el {@link DataSource} compartido
     */
    public static DataSource getDataSource() {
        return dataSource;
    }

    /** Cierra el pool al terminar la aplicación. */
    public static void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
        }
    }
}
