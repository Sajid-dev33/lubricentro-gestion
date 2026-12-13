package com.taller.vehiculos.excepciones;

/**
 * Se lanza cuando falla la comunicación con la base de datos local
 * (no se pudo abrir, leer o escribir).
 */
public class PersistenciaException extends RuntimeException {

    public PersistenciaException(String mensaje) {
        super(mensaje);
    }

    public PersistenciaException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
