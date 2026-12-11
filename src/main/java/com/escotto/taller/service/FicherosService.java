package com.escotto.taller.service;

import com.escotto.taller.exception.FicheroException;
import com.escotto.taller.model.Cliente;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Logger;

/**
 * Servicio de ficheros (H1, H2). Su "conexión" es el directorio de datos que recibe por constructor.
 */
public class FicherosService {

    private static final Logger LOGGER = Logger.getLogger(FicherosService.class.getName());
    private static final String FICHERO_CLIENTES = "clientes.json";

    private final Path directorioDatos;
    private final ObjectMapper mapper;

    /**
     * @param directorioDatos carpeta donde está {@code clientes.json} y donde se generan las agendas
     */
    public FicherosService(Path directorioDatos) {
        this.directorioDatos = directorioDatos;
        this.mapper = new ObjectMapper();
        // Las fechas del JSON vienen como yyyy-MM-dd: hace falta el módulo de java.time
        this.mapper.registerModule(new JavaTimeModule());
    }

    /**
     * H1 leerClientes: carga {@code clientes.json} en memoria.
     * Cada cita queda enlazada con su cliente (referencia inversa, que no viene en el JSON).
     *
     * @return lista de clientes con sus citas
     * @throws FicheroException si el fichero no existe o no se puede leer
     */
    public List<Cliente> leerClientes() {
        Path fichero = directorioDatos.resolve(FICHERO_CLIENTES);
        try {
            List<Cliente> clientes = mapper.readValue(fichero.toFile(), new TypeReference<List<Cliente>>() {});
            clientes.forEach(cliente -> cliente.getCitas().forEach(cita -> cita.setCliente(cliente)));
            LOGGER.info(() -> "Leídos " + clientes.size() + " clientes de " + fichero);
            return clientes;
        } catch (IOException e) {
            throw new FicheroException("No se pudo leer el fichero " + fichero, e);
        }
    }
}
