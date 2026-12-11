package com.escotto.taller.model.dto;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * Resultado de H5: importe total facturado a un cliente.
 *
 * @param clienteId id del cliente en la BD
 * @param total     suma de los importes de sus citas (0 si no tiene)
 */
public record FacturacionCliente(int clienteId, BigDecimal total) {

    public FacturacionCliente {
        Objects.requireNonNull(total, "El total no puede ser null");
    }
}
