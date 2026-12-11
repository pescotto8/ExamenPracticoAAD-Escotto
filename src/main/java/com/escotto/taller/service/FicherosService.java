package com.escotto.taller.service;

import com.escotto.taller.exception.FicheroException;
import com.escotto.taller.model.Cita;
import com.escotto.taller.model.Cliente;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;

public class FicherosService {
    private static final Logger LOGGER = Logger.getLogger(FicherosService.class.getName());
    private static final String FICHERO_CLIENTES = "clientes.json";

    private final Path directorioDatos;
    private final ObjectMapper mapper;

    public FicherosService(Path directorioDatos) {
        this.directorioDatos = directorioDatos;
        this.mapper = new ObjectMapper();
        this.mapper.registerModule(new JavaTimeModule());
    }

    public List<Cliente> leerClientes() {
        Path fichero = directorioDatos.resolve(FICHERO_CLIENTES);
        try {
            List<Cliente> clientes = mapper.readValue(fichero.toFile(), new TypeReference<List<Cliente>>() {});
            clientes.forEach(cliente -> cliente.getCitas().forEach(cita -> cita.setCliente(cliente)));
            LOGGER.info("Leídos " + clientes.size() + " clientes de " + fichero);
            return clientes;
        } catch (IOException e) {
            throw new FicheroException("No se pudo leer el fichero " + fichero, e);
        }
    }

    public Path generarAgenda(List<Cliente> clientes, LocalDate fecha) {
        List<Cita> citasDelDia = clientes.stream()
                .flatMap(cliente -> cliente.getCitas().stream())
                .filter(cita -> fecha.equals(cita.getFecha()))
                .sorted(Comparator.comparing((Cita cita) -> cita.getCliente().getNombre()))
                .toList();

        Path fichero = directorioDatos.resolve("agenda_" + fecha + ".txt");
        try (BufferedWriter writer = Files.newBufferedWriter(fichero, StandardCharsets.UTF_8)) {
            writer.write("AGENDA DEL DÍA " + fecha);
            writer.newLine();
            writer.write("==========================");
            writer.newLine();
            if (citasDelDia.isEmpty()) {
                writer.write("No hay citas para este día.");
                writer.newLine();
            }
            for (Cita cita : citasDelDia) {
                writer.write(cita.getCliente().getNombre() + " - " + cita.getMotivo());
                writer.newLine();
            }
        } catch (IOException e) {
            throw new FicheroException("No se pudo escribir la agenda " + fichero, e);
        }
        LOGGER.info("Agenda del " + fecha + " generada con " + citasDelDia.size() + " citas");
        return fichero;
    }
}
