package com.escotto.taller.exception;

/**
 * Error de lectura o escritura de ficheros. Envuelve la {@link java.io.IOException}
 * para no propagar excepciones comprobadas fuera del servicio de ficheros.
 */
public class FicheroException extends RuntimeException {

    /**
     * @param mensaje descripción del error
     * @param causa   excepción original
     */
    public FicheroException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
