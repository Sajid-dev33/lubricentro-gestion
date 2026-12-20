package com.taller.vehiculos.service;

import com.taller.vehiculos.model.Vehiculo;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.io.File;
import java.util.List;

/**
 * Contrato de exportación e impresión de la información de los vehículos.
 */
public interface IExportador {

    VBox tarjetaVisual(Vehiculo v);

    File exportarTarjetaPdf(Vehiculo v, Window owner);

    File exportarReportePdf(List<Vehiculo> vehiculos, Window owner);

    File exportarQrPng(Vehiculo v, Window owner);

    File exportarQrPaginaWeb(Vehiculo v, Window owner);

    /**
     * QR que abre la ficha online (página estática pública) con los datos del
     * vehículo. Funciona desde cualquier celular con internet, sin estar en
     * la misma red que el programa.
     */
    File exportarQrFichaOnline(Vehiculo v, Window owner);

    File exportarCsv(List<Vehiculo> vehiculos, Window owner);

    void imprimirTarjeta(Vehiculo v, Window owner);
}
