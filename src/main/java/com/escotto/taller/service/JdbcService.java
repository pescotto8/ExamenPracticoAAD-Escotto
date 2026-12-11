package com.escotto.taller.service;

import com.escotto.taller.exception.DataAccessException;
import com.escotto.taller.exception.FicheroException;
import com.escotto.taller.exception.NotFoundException;
import com.escotto.taller.model.Cita;
import com.escotto.taller.model.Cliente;
import com.escotto.taller.model.dto.FacturacionCliente;

import javax.sql.DataSource;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Servicio JDBC (H3, H4, H5). Gestiona su propia conexión mediante el {@link DataSource}
 * recibido por constructor (HikariCP en la aplicación, H2 en los tests).
 */
public class JdbcService {

    private static final Logger LOGGER = Logger.getLogger(JdbcService.class.getName());
    private static final String SCRIPT_ESQUEMA = "/schema.sql";

    private static final String SQL_EXISTE_CLIENTE =
            "SELECT id FROM clientes WHERE nombre = ? AND persona_contacto = ?";
    private static final String SQL_INSERT_CLIENTE =
            "INSERT INTO clientes (nombre, tipo, fecha_alta, persona_contacto, telefono_contacto, ultima_cita) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
    private static final String SQL_INSERT_CITA =
            "INSERT INTO citas (fecha, motivo, importe, cliente_id) VALUES (?, ?, ?, ?)";

    /** ultima_cita pasa a ser la fecha más reciente entre la que tenía y la de la nueva cita. */
    private static final String SQL_ACTUALIZAR_ULTIMA_CITA =
            "UPDATE clientes SET ultima_cita = GREATEST(COALESCE(ultima_cita, ?), ?) WHERE id = ?";

    private static final String SQL_FACTURACION =
            "SELECT c.id AS cliente_id, COALESCE(SUM(ci.importe), 0) AS total "
                    + "FROM clientes c LEFT JOIN citas ci ON ci.cliente_id = c.id "
                    + "GROUP BY c.id ORDER BY c.id";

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

    /**
     * H3 importarClientes: inserta en la BD los clientes (con sus citas) que todavía no existen.
     * Un cliente existe si coinciden nombre y persona de contacto, por lo que una segunda
     * importación del mismo JSON inserta 0 clientes. Toda la importación es una transacción.
     *
     * @param clientes clientes leídos del JSON (H1)
     * @return número de clientes insertados
     * @throws DataAccessException si falla la base de datos (se hace rollback)
     */
    public int importarClientes(List<Cliente> clientes) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int insertados = 0;
                for (Cliente cliente : clientes) {
                    if (!existeCliente(conn, cliente)) {
                        int idCliente = insertarCliente(conn, cliente);
                        for (Cita cita : cliente.getCitas()) {
                            insertarCita(conn, cita, idCliente);
                        }
                        insertados++;
                    }
                }
                conn.commit();
                LOGGER.info("Importación terminada: " + insertados + " clientes insertados");
                return insertados;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error al importar los clientes", e);
        }
    }

    /**
     * H4 registrarCita: inserta una cita para un cliente existente y actualiza su
     * {@code ultima_cita}. Ambas operaciones van en la misma transacción: o se hacen las dos o ninguna.
     *
     * @param idCliente id del cliente en la BD
     * @param cita      cita a registrar (fecha, motivo e importe)
     * @return id generado para la cita
     * @throws NotFoundException   si el cliente no existe (se hace rollback)
     * @throws DataAccessException si falla la base de datos (se hace rollback)
     */
    public int registrarCita(int idCliente, Cita cita) {
        try (Connection conn = dataSource.getConnection()) {
            conn.setAutoCommit(false);
            try {
                if (actualizarUltimaCita(conn, idCliente, cita.getFecha()) == 0) {
                    conn.rollback();
                    throw new NotFoundException("No existe el cliente con id " + idCliente);
                }
                int idCita = insertarCita(conn, cita, idCliente);
                conn.commit();
                LOGGER.info(() -> "Cita " + idCita + " registrada para el cliente " + idCliente);
                return idCita;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error al registrar la cita del cliente " + idCliente, e);
        }
    }

    /**
     * H5 facturacionPorCliente: importe total facturado a cada cliente, identificado por su id.
     * Los clientes sin citas aparecen con total 0.
     *
     * @return una fila por cliente, ordenadas por id
     * @throws DataAccessException si falla la consulta
     */
    public List<FacturacionCliente> facturacionPorCliente() {
        try (Connection conn = dataSource.getConnection();
             PreparedStatement ps = conn.prepareStatement(SQL_FACTURACION);
             ResultSet rs = ps.executeQuery()) {
            List<FacturacionCliente> resultado = new ArrayList<>();
            while (rs.next()) {
                resultado.add(mapFacturacion(rs));
            }
            return resultado;
        } catch (SQLException e) {
            throw new DataAccessException("Error al calcular la facturación por cliente", e);
        }
    }

    private FacturacionCliente mapFacturacion(ResultSet rs) throws SQLException {
        return new FacturacionCliente(rs.getInt("cliente_id"), rs.getBigDecimal("total"));
    }

    private int actualizarUltimaCita(Connection conn, int idCliente, LocalDate fecha) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_ACTUALIZAR_ULTIMA_CITA)) {
            ps.setDate(1, toSqlDate(fecha));
            ps.setDate(2, toSqlDate(fecha));
            ps.setInt(3, idCliente);
            return ps.executeUpdate();
        }
    }

    private boolean existeCliente(Connection conn, Cliente cliente) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_EXISTE_CLIENTE)) {
            ps.setString(1, cliente.getNombre());
            ps.setString(2, cliente.getPersonaContacto());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private int insertarCliente(Connection conn, Cliente cliente) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_CLIENTE, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, cliente.getNombre());
            ps.setString(2, cliente.getTipo());
            ps.setDate(3, toSqlDate(cliente.getFechaAlta()));
            ps.setString(4, cliente.getPersonaContacto());
            ps.setString(5, cliente.getTelefonoContacto());
            ps.setDate(6, toSqlDate(cliente.getUltimaCita()));
            ps.executeUpdate();
            return claveGenerada(ps);
        }
    }

    private int insertarCita(Connection conn, Cita cita, int idCliente) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(SQL_INSERT_CITA, Statement.RETURN_GENERATED_KEYS)) {
            ps.setDate(1, toSqlDate(cita.getFecha()));
            ps.setString(2, cita.getMotivo());
            ps.setBigDecimal(3, cita.getImporte());
            ps.setInt(4, idCliente);
            ps.executeUpdate();
            return claveGenerada(ps);
        }
    }

    private int claveGenerada(PreparedStatement ps) throws SQLException {
        try (ResultSet keys = ps.getGeneratedKeys()) {
            if (!keys.next()) {
                throw new SQLException("La BD no devolvió el id generado");
            }
            return keys.getInt(1);
        }
    }

    private static Date toSqlDate(LocalDate fecha) {
        return fecha == null ? null : Date.valueOf(fecha);
    }
}
