package com.taller.vehiculos.excepciones;

/**
 * Se lanza cuando falla una exportación o impresión
 * (generar PDF, código QR, CSV o enviar a la impresora).
 */
public class ExportacionException extends RuntimeException {

    public ExportacionException(String mensaje) {
        super(mensaje);
    }

    public ExportacionException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
