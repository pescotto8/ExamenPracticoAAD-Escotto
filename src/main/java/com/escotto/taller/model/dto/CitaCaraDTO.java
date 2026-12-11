package com.escotto.taller.model.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Resultado de H9: una cita cara con los datos del cliente que interesan al gerente.
 *
 * @param fecha           fecha de la cita
 * @param motivo          motivo de la cita
 * @param importe         importe de la cita
 * @param nombreCliente   nombre del cliente
 * @param personaContacto persona de contacto del cliente
 */
public record CitaCaraDTO(LocalDate fecha, String motivo, BigDecimal importe,
                          String nombreCliente, String personaContacto) {
}
