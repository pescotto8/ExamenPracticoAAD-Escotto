package com.escotto.taller.repository;

import com.escotto.taller.model.Cliente;

import java.util.Optional;

/**
 * Repositorio de clientes (Hibernate).
 */
public interface ClienteRepo {

    /**
     * Guarda un cliente nuevo y, en cascada, sus citas, en una sola transacción.
     *
     * @param cliente cliente transitorio (sin id)
     * @return el mismo cliente, ya con el id generado
     */
    Cliente save(Cliente cliente);

    /**
     * Busca un cliente por nombre y persona de contacto (criterio de cliente repetido).
     *
     * @param nombre          nombre del cliente
     * @param personaContacto persona de contacto
     * @return el cliente si existe
     */
    Optional<Cliente> findByNombreAndPersonaContacto(String nombre, String personaContacto);

    /**
     * Busca un cliente por id cargando también todas sus citas (join fetch),
     * para poder usarlas fuera de la sesión sin LazyInitializationException.
     *
     * @param id id del cliente
     * @return el cliente con sus citas, si existe
     */
    Optional<Cliente> findByIdConCitas(Integer id);

    /**
     * Busca un cliente por id (sin cargar sus citas).
     *
     * @param id id del cliente
     * @return el cliente si existe
     */
    Optional<Cliente> findById(Integer id);
}
