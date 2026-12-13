package com.taller.vehiculos.excepciones;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Se lanza cuando los datos ingresados por el usuario no cumplen las reglas
 * de validación (campos obligatorios, formatos, rangos numéricos, etc.).
 */
public class ValidacionException extends Exception {

    private final List<String> errores;

    public ValidacionException(String mensaje) {
        super(mensaje);
        this.errores = List.of(mensaje);
    }

    public ValidacionException(List<String> errores) {
        super(String.join("\n", errores));
        this.errores = new ArrayList<>(errores);
    }

    public List<String> getErrores() {
        return Collections.unmodifiableList(errores);
    }
}
