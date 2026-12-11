package com.escotto.taller.model.dto;

import java.math.BigDecimal;
import java.util.Objects;

public record FacturacionCliente(int clienteId, BigDecimal total) {
    public FacturacionCliente {
        Objects.requireNonNull(total, "El total no puede ser null");
    }
}
