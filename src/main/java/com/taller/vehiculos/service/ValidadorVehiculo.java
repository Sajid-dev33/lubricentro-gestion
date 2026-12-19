package com.taller.vehiculos.service;

import com.taller.vehiculos.excepciones.ValidacionException;
import com.taller.vehiculos.model.Vehiculo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Implementación de las reglas de validación. Toda regla incumplida se acumula
 * y se informa de una sola vez al usuario mediante ValidacionException.
 */
public class ValidadorVehiculo implements IValidadorVehiculo {

    private static final Pattern TELEFONO = Pattern.compile("[0-9+()\\-\\s]{6,20}");
    private static final Pattern PLACA = Pattern.compile("[A-Za-z0-9\\-]{3,12}");
    private static final Pattern VIN = Pattern.compile("[A-Za-z0-9]{6,25}");

    @Override
    public void validarVehiculo(Vehiculo v) throws ValidacionException {
        List<String> errores = new ArrayList<>();

        if (texto(v.getTipo()).isEmpty()) {
            errores.add("• Seleccione el tipo de vehículo.");
        }
        if (texto(v.getMarca()).isEmpty()) {
            errores.add("• La marca es obligatoria.");
        }
        if (texto(v.getFechaIngreso()).isEmpty()) {
            errores.add("• La fecha de ingreso es obligatoria.");
        } else {
            try {
                if (LocalDate.parse(v.getFechaIngreso()).isAfter(LocalDate.now())) {
                    errores.add("• La fecha de ingreso no puede ser futura.");
                }
            } catch (Exception e) {
                errores.add("• La fecha de ingreso no es válida.");
            }
        }
        if (v.getAnio() != null && (v.getAnio() < 1900 || v.getAnio() > LocalDate.now().getYear() + 1)) {
            errores.add("• El año debe estar entre 1900 y " + (LocalDate.now().getYear() + 1) + ".");
        }
        if (v.getKilometraje() == null) {
            errores.add("• El kilometraje actual es obligatorio.");
        } else if (v.getKilometraje() < 0 || v.getKilometraje() > 10_000_000) {
            errores.add("• El kilometraje actual debe ser un número positivo.");
        }
        String placa = texto(v.getPlaca());
        if (placa.isEmpty()) {
            errores.add("• La placa es obligatoria.");
        } else if (!PLACA.matcher(placa).matches()) {
            errores.add("• La placa solo puede tener letras, números y guiones (3 a 12 caracteres).");
        }
        validarFechaOpcional(v.getProximoAceite(), "próximo cambio de aceite", errores);
        validarFechaOpcional(v.getFechaMantencion(), "fecha de mantención", errores);
        String vin = texto(v.getVin());
        if (!vin.isEmpty() && !VIN.matcher(vin).matches()) {
            errores.add("• El N° de serie (VIN) solo puede tener letras y números (6 a 25 caracteres).");
        }
        try {
            validarTelefono(v.getClienteTelefono());
        } catch (ValidacionException e) {
            errores.addAll(e.getErrores());
        }
        for (var d : v.getDetalles()) {
            if (texto(d.getClave()).isEmpty()) {
                errores.add("• Hay un detalle adicional sin nombre.");
            }
        }
        if (!errores.isEmpty()) {
            throw new ValidacionException(errores);
        }
    }

    @Override
    public void validarTelefono(String telefono) throws ValidacionException {
        String t = texto(telefono);
        if (t.isEmpty()) {
            return;
        }
        if (!TELEFONO.matcher(t).matches()) {
            throw new ValidacionException(
                    "• El teléfono no es válido: solo puede contener números y los símbolos + ( ) - (6 a 20 caracteres).");
        }
    }

    @Override
    public void validarDetalle(String clave, String valor) throws ValidacionException {
        if (texto(clave).isEmpty()) {
            throw new ValidacionException("Escriba el nombre del detalle (por ejemplo: Llantas).");
        }
        if (clave.length() > 60) {
            throw new ValidacionException("El nombre del detalle es demasiado largo (máximo 60 caracteres).");
        }
        if (valor != null && valor.length() > 200) {
            throw new ValidacionException("El valor del detalle es demasiado largo (máximo 200 caracteres).");
        }
    }

    @Override
    public Integer parseEnteroOpcional(String texto, String nombreCampo) throws ValidacionException {
        String t = texto(texto);
        if (t.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(t);
        } catch (NumberFormatException e) {
            throw new ValidacionException("• El " + nombreCampo + " debe ser un número entero sin letras (ejemplo: 2020).");
        }
    }

    @Override
    public double parseCostoOpcional(String texto) throws ValidacionException {
        String t = texto(texto).replace(",", ".");
        if (t.isEmpty()) {
            return 0;
        }
        try {
            double costo = Double.parseDouble(t);
            if (costo < 0 || costo > 100_000_000) {
                throw new NumberFormatException();
            }
            return costo;
        } catch (NumberFormatException e) {
            throw new ValidacionException("• El costo debe ser un número positivo, por ejemplo 150 o 150.50.");
        }
    }

    private void validarFechaOpcional(String fecha, String nombreCampo, List<String> errores) {
        String f = texto(fecha);
        if (f.isEmpty()) {
            return;
        }
        try {
            LocalDate.parse(f);
        } catch (Exception e) {
            errores.add("• La " + nombreCampo + " no es una fecha válida.");
        }
    }

    private String texto(String s) {
        return s == null ? "" : s.trim();
    }
}
