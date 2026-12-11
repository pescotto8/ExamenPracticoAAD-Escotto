package com.escotto.taller.repository;

import com.escotto.taller.model.Cita;

import java.util.Optional;

/**
 * Repositorio de citas (Hibernate).
 */
public interface CitaRepo {

    /**
     * Busca una cita por id (con su cliente, que es EAGER por ser @ManyToOne).
     *
     * @param id id de la cita
     * @return la cita si existe
     */
    Optional<Cita> findById(Integer id);

    /**
     * Actualiza una cita separada (merge) en una transacción.
     *
     * @param cita cita con los cambios
     * @return la cita ya gestionada tras el merge
     */
    Cita update(Cita cita);
}
