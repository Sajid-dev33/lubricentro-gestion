package com.taller.vehiculos.model;

public class Trabajo {

    private int id;
    private String fecha;
    private String descripcion;
    private double costo;

    public Trabajo() {
    }

    public Trabajo(int id, String fecha, String descripcion, double costo) {
        this.id = id;
        this.fecha = fecha;
        this.descripcion = descripcion;
        this.costo = costo;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public double getCosto() {
        return costo;
    }

    public void setCosto(double costo) {
        this.costo = costo;
    }
}
