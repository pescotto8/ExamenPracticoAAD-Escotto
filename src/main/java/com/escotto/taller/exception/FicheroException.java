package com.escotto.taller.exception;

public class FicheroException extends RuntimeException {
    public FicheroException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
