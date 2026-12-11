package com.escotto.taller.exception;

/**
 * Se lanza cuando no existe el cliente o la cita indicados.
 */
public class NotFoundException extends RuntimeException {

    /**
     * @param mensaje descripción del recurso que no se encontró
     */
    public NotFoundException(String mensaje) {
        super(mensaje);
    }
}
