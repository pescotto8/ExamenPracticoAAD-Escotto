package com.escotto.taller.service;

import com.escotto.taller.exception.DataAccessException;
import com.escotto.taller.exception.NotFoundException;
import com.escotto.taller.model.Cita;
import com.escotto.taller.model.Cliente;
import com.escotto.taller.model.dto.FacturacionCliente;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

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
        assertEquals(0, contar("cliente"));
        assertEquals(0, contar("cita"));
    }

    @Test
    void crearEsquema_ejecutadoDosVeces_dejaLaBdVacia() throws SQLException {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("INSERT INTO cliente (nombre, tipo, persona_contacto) VALUES ('X', 'Empresa', 'Y')");
        }

        service.crearEsquema();

        assertEquals(0, contar("cliente"));
    }

    // ---------- H3 importarClientes ----------

    private List<Cliente> clientesJson() {
        Cliente lara = Cliente.builder().nombre("Transportes Lara").tipo("Empresa")
                .personaContacto("Elena Lara").fechaAlta(LocalDate.of(2020, 9, 1)).build();
        Cliente medina = Cliente.builder().nombre("Construcciones Medina").tipo("Empresa")
                .personaContacto("Antonio Medina").ultimaCita(LocalDate.of(2026, 2, 18)).build();
        medina.addCita(Cita.builder().fecha(LocalDate.of(2025, 6, 12)).motivo("Neumáticos")
                .importe(new BigDecimal("480.00")).build());
        medina.addCita(Cita.builder().fecha(LocalDate.of(2026, 2, 18)).motivo("Revisión")
                .importe(new BigDecimal("150.00")).build());
        return List.of(lara, medina);
    }

    @Test
    void importarClientes_bdVacia_insertaTodosConSusCitas() throws SQLException {
        int insertados = service.importarClientes(clientesJson());

        assertEquals(2, insertados);
        assertEquals(2, contar("cliente"));
        assertEquals(2, contar("cita"));
    }

    @Test
    void importarClientes_ejecutadoDosVeces_laSegundaInsertaCero() throws SQLException {
        service.importarClientes(clientesJson());

        int segunda = service.importarClientes(clientesJson());

        assertEquals(0, segunda);
        assertEquals(2, contar("cliente"));
        assertEquals(2, contar("cita"));
    }

    @Test
    void importarClientes_mismoNombreOtroContacto_seConsideraClienteNuevo() {
        service.importarClientes(clientesJson());
        Cliente otro = Cliente.builder().nombre("Transportes Lara").tipo("Empresa").personaContacto("Pedro Lara").build();

        assertEquals(1, service.importarClientes(List.of(otro)));
    }

    // ---------- H4 registrarCita ----------

    private LocalDate ultimaCitaDe(String nombre) throws SQLException {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT ultima_cita FROM cliente WHERE nombre = ?")) {
            ps.setString(1, nombre);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                java.sql.Date fecha = rs.getDate(1);
                return fecha == null ? null : fecha.toLocalDate();
            }
        }
    }

    private Cita cita(LocalDate fecha, String importe) {
        return Cita.builder().fecha(fecha).motivo("Cambio de aceite").importe(new BigDecimal(importe)).build();
    }

    @Test
    void registrarCita_clienteExistente_insertaCitaYActualizaUltimaCita() throws SQLException {
        service.importarClientes(clientesJson()); // Transportes Lara tiene id 1 y ultima_cita null
        LocalDate fecha = LocalDate.of(2026, 12, 20);

        int idCita = service.registrarCita(1, cita(fecha, "90.00"));

        assertTrue(idCita > 0);
        assertEquals(3, contar("cita"));
        assertEquals(fecha, ultimaCitaDe("Transportes Lara"));
    }

    @Test
    void registrarCita_citaAnteriorALaUltima_noRetrocedeUltimaCita() throws SQLException {
        service.importarClientes(clientesJson()); // Medina (id 2) tiene ultima_cita 2026-02-18

        service.registrarCita(2, cita(LocalDate.of(2024, 1, 1), "50.00"));

        assertEquals(LocalDate.of(2026, 2, 18), ultimaCitaDe("Construcciones Medina"));
    }

    @Test
    void registrarCita_clienteInexistente_lanzaNotFoundYNoInsertaNada() throws SQLException {
        service.importarClientes(clientesJson());

        assertThrows(NotFoundException.class, () -> service.registrarCita(99, cita(LocalDate.now(), "10.00")));
        assertEquals(2, contar("cita"));
    }

    @Test
    void registrarCita_falloAlInsertarCita_haceRollbackDeUltimaCita() throws SQLException {
        service.importarClientes(clientesJson());
        Cita sinImporte = Cita.builder().fecha(LocalDate.of(2026, 12, 20)).motivo("Sin importe").build();

        assertThrows(DataAccessException.class, () -> service.registrarCita(1, sinImporte));
        assertNull(ultimaCitaDe("Transportes Lara"));
        assertEquals(2, contar("cita"));
    }

    // ---------- H5 facturacionPorCliente ----------

    @Test
    void facturacionPorCliente_bdVacia_devuelveListaVacia() {
        assertTrue(service.facturacionPorCliente().isEmpty());
    }

    @Test
    void facturacionPorCliente_conCitas_sumaImportesPorCliente() {
        service.importarClientes(clientesJson());
        service.registrarCita(2, cita(LocalDate.of(2026, 12, 20), "70.00"));

        List<FacturacionCliente> facturacion = service.facturacionPorCliente();

        assertEquals(2, facturacion.size());
        assertEquals(1, facturacion.get(0).clienteId());
        assertEquals(0, BigDecimal.ZERO.compareTo(facturacion.get(0).total()));     // sin citas
        assertEquals(2, facturacion.get(1).clienteId());
        assertEquals(0, new BigDecimal("700.00").compareTo(facturacion.get(1).total())); // 480 + 150 + 70
    }
}
