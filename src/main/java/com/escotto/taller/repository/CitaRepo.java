package com.escotto.taller.repository;

import com.escotto.taller.model.Cita;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface CitaRepo {
    Optional<Cita> findById(Integer id);

    void update(Cita cita);

    List<Cita> findByImporteMayorQue(BigDecimal importeMinimo);
}
