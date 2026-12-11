package com.escotto.taller.repository;

import com.escotto.taller.model.Cita;

import java.math.BigDecimal;
import java.util.List;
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
     */
    void update(Cita cita);

    /**
     * Citas cuyo importe supera el mínimo (con su cliente), ordenadas de mayor a menor importe.
     *
     * @param importeMinimo importe que hay que superar (estrictamente mayor)
     * @return lista de citas caras (vacía si no hay)
     */
    List<Cita> findByImporteMayorQue(BigDecimal importeMinimo);
}
