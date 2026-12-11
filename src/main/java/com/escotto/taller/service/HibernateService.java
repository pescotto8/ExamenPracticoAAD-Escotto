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

/**
 * Servicio Hibernate (H6–H9). Contiene las reglas de negocio y delega el acceso a datos
 * en los repositorios, que comparten la SessionFactory que gestiona este servicio.
 */
public class HibernateService {

    private static final Logger LOGGER = Logger.getLogger(HibernateService.class.getName());

    private final ClienteRepo clienteRepo;
    private final CitaRepo citaRepo;

    /**
     * @param clienteRepo repositorio de clientes
     * @param citaRepo    repositorio de citas
     */
    public HibernateService(ClienteRepo clienteRepo, CitaRepo citaRepo) {
        this.clienteRepo = clienteRepo;
        this.citaRepo = citaRepo;
    }

    /**
     * H6 guardarClienteConCitas: guarda un cliente nuevo junto con sus citas en una sola operación
     * (persist en cascada dentro de una transacción). Su ultima_cita se toma de la cita más reciente.
     *
     * @param cliente cliente nuevo con sus citas
     * @return el cliente guardado, con los ids generados
     * @throws IllegalArgumentException si faltan datos, ya tiene id o ya existe un cliente
     *                                  con el mismo nombre y persona de contacto
     */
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

    /**
     * H7 buscarFichaCompleta: ficha de un cliente con todas sus citas (EAGER), ordenadas por fecha.
     *
     * @param idCliente id del cliente
     * @return el cliente con sus citas cargadas
     * @throws NotFoundException si no existe el cliente
     */
    public Cliente buscarFichaCompleta(int idCliente) {
        Cliente cliente = clienteRepo.findById(idCliente)
                .orElseThrow(() -> new NotFoundException("No existe el cliente con id " + idCliente));
        cliente.getCitas().sort(Comparator.comparing(Cita::getFecha));
        return cliente;
    }

    /**
     * H8 moverCita: pasa una cita registrada en el cliente equivocado a otro cliente.
     * Solo cambia el cliente (la FK); fecha, motivo e importe se conservan.
     *
     * @param idCita           id de la cita a mover
     * @param idClienteDestino id del cliente al que pasa la cita
     * @return la cita ya asignada al cliente de destino
     * @throws NotFoundException        si no existe la cita o el cliente de destino
     * @throws IllegalArgumentException si la cita ya pertenece al cliente de destino
     */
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

    /**
     * H9 citasCaras: citas cuyo importe supera el mínimo indicado, con fecha, motivo, importe,
     * nombre del cliente y persona de contacto, de mayor a menor importe.
     *
     * @param importeMinimo importe que deben superar las citas
     * @return citas caras ordenadas por importe descendente
     * @throws IllegalArgumentException si el importe es nulo o negativo
     */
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
