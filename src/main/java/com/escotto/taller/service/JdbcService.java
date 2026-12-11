package com.escotto.taller.service;

import com.escotto.taller.exception.DataAccessException;
import com.escotto.taller.exception.FicheroException;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Logger;

/**
 * Servicio JDBC (H3, H4, H5). Gestiona su propia conexión mediante el {@link DataSource}
 * recibido por constructor (HikariCP en la aplicación, H2 en los tests).
 */
public class JdbcService {

    private static final Logger LOGGER = Logger.getLogger(JdbcService.class.getName());
    private static final String SCRIPT_ESQUEMA = "/schema.sql";

    private final DataSource dataSource;

    /**
     * @param dataSource origen de conexiones a la base de datos
     */
    public JdbcService(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * Borra y vuelve a crear las tablas ejecutando {@code schema.sql}, para partir de la BD vacía.
     *
     * @throws DataAccessException si falla alguna sentencia DDL
     */
    public void crearEsquema() {
        String script = leerScript();
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            for (String sentencia : script.split(";")) {
                String sql = sentencia.replaceAll("(?m)^--.*$", "").trim();
                if (!sql.isEmpty()) {
                    stmt.execute(sql);
                }
            }
            LOGGER.info("Esquema de la base de datos creado");
        } catch (SQLException e) {
            throw new DataAccessException("Error al crear el esquema de la base de datos", e);
        }
    }

    private String leerScript() {
        try (InputStream in = JdbcService.class.getResourceAsStream(SCRIPT_ESQUEMA)) {
            if (in == null) {
                throw new FicheroException("No se encuentra " + SCRIPT_ESQUEMA, null);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new FicheroException("No se pudo leer " + SCRIPT_ESQUEMA, e);
        }
    }
}
