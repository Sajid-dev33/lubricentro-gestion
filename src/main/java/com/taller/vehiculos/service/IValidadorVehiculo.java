package com.taller.vehiculos.service;

import com.taller.vehiculos.excepciones.ValidacionException;
import com.taller.vehiculos.model.Vehiculo;

/**
 * Contrato de validación de datos del vehículo y de los campos que se ingresan
 * en el formulario (teléfonos, números, costos, detalles).
 */
public interface IValidadorVehiculo {

    void validarVehiculo(Vehiculo v) throws ValidacionException;

    void validarTelefono(String telefono) throws ValidacionException;

    void validarDetalle(String clave, String valor) throws ValidacionException;

    Integer parseEnteroOpcional(String texto, String nombreCampo) throws ValidacionException;

    double parseCostoOpcional(String texto) throws ValidacionException;
}
