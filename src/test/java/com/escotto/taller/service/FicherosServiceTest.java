package com.escotto.taller.service;

import com.escotto.taller.exception.FicheroException;
import com.escotto.taller.model.Cliente;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FicherosServiceTest {

    private static final String JSON = """
            [
              {"id": 1, "nombre": "Transportes Lara", "tipo": "Empresa", "fechaAlta": "2020-09-01",
               "personaContacto": "Elena Lara", "telefonoContacto": "600777888",
               "ultimaCita": null, "citas": []},
              {"id": 2, "nombre": "Construcciones Medina", "tipo": "Empresa", "fechaAlta": "2019-04-15",
               "personaContacto": "Antonio Medina", "telefonoContacto": "622334455",
               "ultimaCita": "2026-02-18",
               "citas": [
                 {"id": 1, "fecha": "2025-06-12", "motivo": "Cambio de neumáticos", "importe": 480.00},
                 {"id": 2, "fecha": "2026-02-18", "motivo": "Revisión general", "importe": 150.00}
               ]}
            ]
            """;

    @TempDir
    Path directorio;

    private FicherosService service;

    @BeforeEach
    void setUp() {
        service = new FicherosService(directorio);
    }

    private void escribirJson() throws IOException {
        Files.writeString(directorio.resolve("clientes.json"), JSON);
    }

    @Test
    void leerClientes_ficheroValido_devuelveTodosLosClientes() throws IOException {
        escribirJson();

        List<Cliente> clientes = service.leerClientes();

        assertEquals(2, clientes.size());
        assertEquals("Transportes Lara", clientes.get(0).getNombre());
        assertTrue(clientes.get(0).getCitas().isEmpty());
        assertNull(clientes.get(0).getUltimaCita());
    }

    @Test
    void leerClientes_fechasEImportes_seConviertenALocalDateYBigDecimal() throws IOException {
        escribirJson();

        Cliente medina = service.leerClientes().get(1);

        assertEquals(LocalDate.of(2019, 4, 15), medina.getFechaAlta());
        assertEquals(LocalDate.of(2026, 2, 18), medina.getUltimaCita());
        assertEquals(2, medina.getCitas().size());
        assertEquals(0, new BigDecimal("480.00").compareTo(medina.getCitas().get(0).getImporte()));
    }

    @Test
    void leerClientes_citas_quedanEnlazadasConSuCliente() throws IOException {
        escribirJson();

        Cliente medina = service.leerClientes().get(1);

        medina.getCitas().forEach(cita -> assertSame(medina, cita.getCliente()));
    }

    @Test
    void leerClientes_ficheroInexistente_lanzaFicheroException() {
        assertThrows(FicheroException.class, () -> service.leerClientes());
    }
}
