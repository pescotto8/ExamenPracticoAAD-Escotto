package com.escotto.taller.service;

import com.escotto.taller.exception.NotFoundException;
import com.escotto.taller.model.Cita;
import com.escotto.taller.model.Cliente;
import com.escotto.taller.model.dto.CitaCaraDTO;
import com.escotto.taller.repository.CitaRepo;
import com.escotto.taller.repository.ClienteRepo;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.logging.Logger;

public class HibernateService {
    private static final Logger LOGGER = Logger.getLogger(HibernateService.class.getName());

    private final ClienteRepo clienteRepo;
    private final CitaRepo citaRepo;

    public HibernateService(ClienteRepo clienteRepo, CitaRepo citaRepo) {
        this.clienteRepo = clienteRepo;
        this.citaRepo = citaRepo;
    }

    public Cliente guardarClienteConCitas(Cliente cliente) {
        validarClienteNuevo(cliente);
        cliente.getCitas().forEach(cita -> cita.setCliente(cliente));
        cliente.getCitas().stream()
                .map(Cita::getFecha)
                .max(Comparator.naturalOrder())
                .ifPresent(cliente::setUltimaCita);
        Cliente guardado = clienteRepo.save(cliente);
        LOGGER.info("Cliente " + guardado.getId() + " guardado con " + guardado.getCitas().size() + " citas");
        return guardado;
    }

    public Cliente buscarFichaCompleta(int idCliente) {
        Cliente cliente = clienteRepo.findById(idCliente)
                .orElseThrow(() -> new NotFoundException("No existe el cliente con id " + idCliente));
        cliente.getCitas().sort(Comparator.comparing(Cita::getFecha));
        return cliente;
    }

    public Cita moverCita(int idCita, int idClienteDestino) {
        Cita cita = citaRepo.findById(idCita)
                .orElseThrow(() -> new NotFoundException("No existe la cita con id " + idCita));
        Cliente destino = clienteRepo.findById(idClienteDestino)
                .orElseThrow(() -> new NotFoundException("No existe el cliente con id " + idClienteDestino));
        Integer idOrigen = cita.getCliente().getId();
        if (idOrigen.equals(destino.getId())) {
            throw new IllegalArgumentException("La cita " + idCita + " ya pertenece al cliente " + idClienteDestino);
        }
        cita.setCliente(destino);
        citaRepo.update(cita);
        LOGGER.info("Cita " + idCita + " movida del cliente " + idOrigen + " al " + idClienteDestino);
        return cita;
    }

    public List<CitaCaraDTO> citasCaras(BigDecimal importeMinimo) {
        if (importeMinimo == null || importeMinimo.signum() < 0) {
            throw new IllegalArgumentException("El importe mínimo debe ser un número positivo");
        }
        return citaRepo.findByImporteMayorQue(importeMinimo).stream()
                .map(cita -> new CitaCaraDTO(cita.getFecha(), cita.getMotivo(), cita.getImporte(),
                        cita.getCliente().getNombre(), cita.getCliente().getPersonaContacto()))
                .toList();
    }

    private void validarClienteNuevo(Cliente cliente) {
        if (cliente.getId() != null) {
            throw new IllegalArgumentException("Un cliente nuevo no puede traer id");
        }
        if (esVacio(cliente.getNombre()) || esVacio(cliente.getPersonaContacto())) {
            throw new IllegalArgumentException("El nombre y la persona de contacto son obligatorios");
        }
        if (clienteRepo.findByNombreAndPersonaContacto(cliente.getNombre(), cliente.getPersonaContacto()).isPresent()) {
            throw new IllegalArgumentException("Ya existe el cliente " + cliente.getNombre()
                    + " con contacto " + cliente.getPersonaContacto());
        }
    }

    private static boolean esVacio(String texto) {
        return texto == null || texto.isBlank();
    }
}
