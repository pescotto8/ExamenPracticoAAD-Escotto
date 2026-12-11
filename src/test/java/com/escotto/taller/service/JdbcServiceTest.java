package com.escotto.taller.service;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de JdbcService contra H2 en memoria (modo MySQL), sin depender del servidor real.
 */
class JdbcServiceTest {

    private JdbcDataSource dataSource;
    private JdbcService service;

    @BeforeEach
    void setUp() {
        dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:taller;MODE=MySQL;DB_CLOSE_DELAY=-1");
        service = new JdbcService(dataSource);
        service.crearEsquema();
    }

    @AfterEach
    void tearDown() throws SQLException {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("DROP ALL OBJECTS");
        }
    }

    private int contar(String tabla) throws SQLException {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT COUNT(*) FROM " + tabla);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    void crearEsquema_bdNueva_creaTablasVacias() throws SQLException {
        assertEquals(0, contar("clientes"));
        assertEquals(0, contar("citas"));
    }

    @Test
    void crearEsquema_ejecutadoDosVeces_dejaLaBdVacia() throws SQLException {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("INSERT INTO clientes (nombre, persona_contacto) VALUES ('X', 'Y')");
        }

        service.crearEsquema();

        assertEquals(0, contar("clientes"));
    }
}
