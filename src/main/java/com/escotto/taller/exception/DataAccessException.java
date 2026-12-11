package com.escotto.taller.exception;

/**
 * Error de acceso a la base de datos. Envuelve la {@link java.sql.SQLException}
 * (o la de Hibernate) para no exponerla fuera de la capa de datos.
 */
public class DataAccessException extends RuntimeException {

    /**
     * @param mensaje descripción del error
     * @param causa   excepción original
     */
    public DataAccessException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
