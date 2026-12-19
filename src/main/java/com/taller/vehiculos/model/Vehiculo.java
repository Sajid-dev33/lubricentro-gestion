package com.taller.vehiculos.model;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

public class Vehiculo {

    private int id;
    private String tipo;
    private String marca;
    private String modelo;
    private Integer anio;
    private String placa;
    private String vin;
    private String color;
    private Integer kilometraje;
    private String clienteNombre;
    private String clienteTelefono;
    private String fechaIngreso;
    private String proximoAceite;
    private String fechaMantencion;
    private String observaciones;

    private final ObservableList<DetalleVehiculo> detalles = FXCollections.observableArrayList();
    private final ObservableList<Trabajo> trabajos = FXCollections.observableArrayList();

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public Integer getAnio() {
        return anio;
    }

    public void setAnio(Integer anio) {
        this.anio = anio;
    }

    public String getPlaca() {
        return placa;
    }

    public void setPlaca(String placa) {
        this.placa = placa;
    }

    public String getVin() {
        return vin;
    }

    public void setVin(String vin) {
        this.vin = vin;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }

    public Integer getKilometraje() {
        return kilometraje;
    }

    public void setKilometraje(Integer kilometraje) {
        this.kilometraje = kilometraje;
    }

    public String getClienteNombre() {
        return clienteNombre;
    }

    public void setClienteNombre(String clienteNombre) {
        this.clienteNombre = clienteNombre;
    }

    public String getClienteTelefono() {
        return clienteTelefono;
    }

    public void setClienteTelefono(String clienteTelefono) {
        this.clienteTelefono = clienteTelefono;
    }

    public String getFechaIngreso() {
        return fechaIngreso;
    }

    public void setFechaIngreso(String fechaIngreso) {
        this.fechaIngreso = fechaIngreso;
    }

    public String getProximoAceite() {
        return proximoAceite;
    }

    public void setProximoAceite(String proximoAceite) {
        this.proximoAceite = proximoAceite;
    }

    public String getFechaMantencion() {
        return fechaMantencion;
    }

    public void setFechaMantencion(String fechaMantencion) {
        this.fechaMantencion = fechaMantencion;
    }

    public String getObservaciones() {
        return observaciones;
    }

    public void setObservaciones(String observaciones) {
        this.observaciones = observaciones;
    }

    public ObservableList<DetalleVehiculo> getDetalles() {
        return detalles;
    }

    public ObservableList<Trabajo> getTrabajos() {
        return trabajos;
    }

    public double getTotalTrabajos() {
        double total = 0;
        for (Trabajo t : trabajos) {
            total += t.getCosto();
        }
        return total;
    }
}
