package com.escotto.taller.model.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CitaCaraDTO(LocalDate fecha, String motivo, BigDecimal importe,
                          String nombreCliente, String personaContacto) {
}
