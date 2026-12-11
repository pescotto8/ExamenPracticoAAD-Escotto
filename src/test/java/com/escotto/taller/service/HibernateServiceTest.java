package com.escotto.taller.service;

import com.escotto.taller.exception.NotFoundException;
import com.escotto.taller.model.Cita;
import com.escotto.taller.model.Cliente;
import com.escotto.taller.repository.CitaRepoImpl;
import com.escotto.taller.repository.ClienteRepoImpl;
import com.escotto.taller.repository.HibernateTestUtil;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de HibernateService con los repositorios reales sobre H2 en memoria.
 */
class HibernateServiceTest {

    private SessionFactory sessionFactory;
    private HibernateService service;

    @BeforeEach
    void setUp() {
        sessionFactory = HibernateTestUtil.crearSessionFactory();
        service = new HibernateService(new ClienteRepoImpl(sessionFactory), new CitaRepoImpl(sessionFactory));
    }

    @AfterEach
    void tearDown() {
        sessionFactory.close(); // create-drop: borra el esquema
    }

    private Cliente clienteNuevo(String nombre, String contacto) {
        return Cliente.builder().nombre(nombre).personaContacto(contacto).tipo("Particular").build();
    }

    private Cita cita(LocalDate fecha, String motivo, String importe) {
        return Cita.builder().fecha(fecha).motivo(motivo).importe(new BigDecimal(importe)).build();
    }

    private long contarCitas() {
        return sessionFactory.fromSession(s ->
                s.createSelectionQuery("select count(c) from Cita c", Long.class).getSingleResult());
    }

    // ---------- H6 guardarClienteConCitas ----------

    @Test
    void guardarClienteConCitas_clienteValido_guardaClienteYCitasConIds() {
        Cliente cliente = clienteNuevo("Taxis Ruiz", "Luis Ruiz");
        cliente.addCita(cita(LocalDate.of(2026, 1, 10), "Cambio de aceite", "90.00"));
        cliente.addCita(cita(LocalDate.of(2026, 5, 3), "Frenos", "200.00"));

        Cliente guardado = service.guardarClienteConCitas(cliente);

        assertNotNull(guardado.getId());
        guardado.getCitas().forEach(c -> assertNotNull(c.getId()));
        assertEquals(2, contarCitas());
        assertEquals(LocalDate.of(2026, 5, 3), guardado.getUltimaCita());
    }

    @Test
    void guardarClienteConCitas_sinCitas_guardaSoloElCliente() {
        Cliente guardado = service.guardarClienteConCitas(clienteNuevo("Taxis Ruiz", "Luis Ruiz"));

        assertNotNull(guardado.getId());
        assertEquals(0, contarCitas());
    }

    @Test
    void guardarClienteConCitas_clienteRepetido_lanzaIllegalArgument() {
        service.guardarClienteConCitas(clienteNuevo("Taxis Ruiz", "Luis Ruiz"));

        assertThrows(IllegalArgumentException.class,
                () -> service.guardarClienteConCitas(clienteNuevo("Taxis Ruiz", "Luis Ruiz")));
    }

    @Test
    void guardarClienteConCitas_sinNombre_lanzaIllegalArgument() {
        assertThrows(IllegalArgumentException.class,
                () -> service.guardarClienteConCitas(clienteNuevo(" ", "Luis Ruiz")));
    }

    // ---------- H7 buscarFichaCompleta ----------

    @Test
    void buscarFichaCompleta_clienteExistente_devuelveClienteConTodasSusCitasOrdenadas() {
        Cliente cliente = clienteNuevo("Taxis Ruiz", "Luis Ruiz");
        cliente.addCita(cita(LocalDate.of(2026, 5, 3), "Frenos", "200.00"));
        cliente.addCita(cita(LocalDate.of(2026, 1, 10), "Cambio de aceite", "90.00"));
        int id = service.guardarClienteConCitas(cliente).getId();

        Cliente ficha = service.buscarFichaCompleta(id); // fuera de sesión: las citas ya están cargadas

        assertEquals("Taxis Ruiz", ficha.getNombre());
        assertEquals(2, ficha.getCitas().size());
        assertEquals("Cambio de aceite", ficha.getCitas().get(0).getMotivo());
    }

    @Test
    void buscarFichaCompleta_clienteInexistente_lanzaNotFound() {
        assertThrows(NotFoundException.class, () -> service.buscarFichaCompleta(999));
    }

    // ---------- H8 moverCita ----------

    @Test
    void moverCita_datosValidos_laCitaPasaAlDestinoConservandoSusDatos() {
        Cliente origen = clienteNuevo("Taxis Ruiz", "Luis Ruiz");
        origen.addCita(cita(LocalDate.of(2026, 5, 3), "Frenos", "200.00"));
        origen = service.guardarClienteConCitas(origen);
        Cliente destino = service.guardarClienteConCitas(clienteNuevo("Grúas Pérez", "Ana Pérez"));
        int idCita = origen.getCitas().get(0).getId();

        service.moverCita(idCita, destino.getId());

        assertTrue(service.buscarFichaCompleta(origen.getId()).getCitas().isEmpty());
        Cita movida = service.buscarFichaCompleta(destino.getId()).getCitas().get(0);
        assertEquals(idCita, movida.getId());
        assertEquals(LocalDate.of(2026, 5, 3), movida.getFecha());
        assertEquals("Frenos", movida.getMotivo());
        assertEquals(0, new BigDecimal("200.00").compareTo(movida.getImporte()));
    }

    @Test
    void moverCita_citaInexistente_lanzaNotFound() {
        Cliente destino = service.guardarClienteConCitas(clienteNuevo("Grúas Pérez", "Ana Pérez"));

        assertThrows(NotFoundException.class, () -> service.moverCita(999, destino.getId()));
    }

    @Test
    void moverCita_clienteDestinoInexistente_lanzaNotFoundYNoCambiaNada() {
        Cliente origen = clienteNuevo("Taxis Ruiz", "Luis Ruiz");
        origen.addCita(cita(LocalDate.of(2026, 5, 3), "Frenos", "200.00"));
        origen = service.guardarClienteConCitas(origen);
        int idCita = origen.getCitas().get(0).getId();

        assertThrows(NotFoundException.class, () -> service.moverCita(idCita, 999));
        assertEquals(1, service.buscarFichaCompleta(origen.getId()).getCitas().size());
    }

    @Test
    void moverCita_mismoCliente_lanzaIllegalArgument() {
        Cliente origen = clienteNuevo("Taxis Ruiz", "Luis Ruiz");
        origen.addCita(cita(LocalDate.of(2026, 5, 3), "Frenos", "200.00"));
        Cliente guardado = service.guardarClienteConCitas(origen);
        int idCita = guardado.getCitas().get(0).getId();

        assertThrows(IllegalArgumentException.class, () -> service.moverCita(idCita, guardado.getId()));
    }
}
