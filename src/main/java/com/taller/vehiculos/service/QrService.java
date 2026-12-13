package com.taller.vehiculos.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.taller.vehiculos.model.DetalleVehiculo;
import com.taller.vehiculos.model.Vehiculo;

import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;

/**
 * Genera el código QR del vehículo. El QR contiene un resumen de todos los datos,
 * de modo que al escanearlo con el celular se puedan leer sin abrir el programa.
 */
public final class QrService {

    private QrService() {
    }

    public static byte[] generarPng(String contenido, int tamano) {
        try {
            BitMatrix matriz = new QRCodeWriter().encode(contenido, BarcodeFormat.QR_CODE, tamano, tamano);
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matriz, "PNG", salida);
            return salida.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("No se pudo generar el código QR: " + e.getMessage(), e);
        }
    }

    /**
     * Contenido del QR como URL: al escanearlo, cualquier celular abre el navegador
     * (Google) con la información del vehículo visible en la búsqueda.
     */
    public static String contenidoUrl(Vehiculo v) {
        StringBuilder sb = new StringBuilder();
        sb.append("Vehiculo #").append(v.getId());
        sb.append(" | ").append(ascii(v.getMarca())).append(' ').append(ascii(v.getModelo()));
        if (v.getAnio() != null) {
            sb.append(" | ").append(v.getAnio());
        }
        if (noVacio(v.getPlaca())) {
            sb.append(" | Placa ").append(ascii(v.getPlaca()));
        }
        sb.append(" | Tipo ").append(ascii(v.getTipo()));
        if (noVacio(v.getClienteNombre())) {
            sb.append(" | Cliente ").append(ascii(v.getClienteNombre()));
        }
        if (noVacio(v.getClienteTelefono())) {
            sb.append(" | Tel ").append(ascii(v.getClienteTelefono()));
        }
        sb.append(" | Ingreso ").append(v.getFechaIngreso());
        sb.append(" | Trabajos: ").append(v.getTrabajos().size())
          .append(" ($").append(String.format("%.2f", v.getTotalTrabajos())).append(")");
        int numero = 1;
        for (var t : v.getTrabajos()) {
            sb.append(" | ").append(numero++).append(". ").append(ascii(t.getDescripcion()));
        }
        String datos = sb.toString();
        if (datos.length() > 900) {
            datos = datos.substring(0, 900);
        }
        return "https://www.google.com/search?q=" + URLEncoder.encode(datos, StandardCharsets.UTF_8);
    }

    public static String contenido(Vehiculo v) {
        StringBuilder sb = new StringBuilder();
        sb.append("TARJETA DE VEHICULO\n");
        sb.append("ID: ").append(v.getId()).append('\n');
        sb.append("Tipo: ").append(ascii(v.getTipo())).append('\n');
        sb.append("Marca: ").append(ascii(v.getMarca())).append('\n');
        if (noVacio(v.getModelo())) sb.append("Modelo: ").append(ascii(v.getModelo())).append('\n');
        if (v.getAnio() != null) sb.append("Anio: ").append(v.getAnio()).append('\n');
        if (noVacio(v.getPlaca())) sb.append("Placa: ").append(ascii(v.getPlaca())).append('\n');
        if (noVacio(v.getVin())) sb.append("VIN: ").append(ascii(v.getVin())).append('\n');
        if (noVacio(v.getColor())) sb.append("Color: ").append(ascii(v.getColor())).append('\n');
        if (v.getKilometraje() != null) sb.append("Kilometraje: ").append(v.getKilometraje()).append('\n');
        if (noVacio(v.getClienteNombre())) sb.append("Cliente: ").append(ascii(v.getClienteNombre())).append('\n');
        if (noVacio(v.getClienteTelefono())) sb.append("Telefono: ").append(ascii(v.getClienteTelefono())).append('\n');
        sb.append("Fecha ingreso: ").append(v.getFechaIngreso()).append('\n');
        for (DetalleVehiculo d : v.getDetalles()) {
            if (noVacio(d.getClave())) {
                sb.append(ascii(d.getClave())).append(": ").append(ascii(d.getValor())).append('\n');
            }
        }
        sb.append("Trabajos realizados: ").append(v.getTrabajos().size())
          .append(" (Total: $").append(String.format("%.2f", v.getTotalTrabajos())).append(")\n");
        int numero = 1;
        for (var t : v.getTrabajos()) {
            sb.append(numero++).append(". ").append(ascii(t.getFecha())).append(" - ")
              .append(ascii(t.getDescripcion())).append(" ($").append(String.format("%.2f", t.getCosto())).append(")\n");
        }
        return sb.toString();
    }

    private static boolean noVacio(String s) {
        return s != null && !s.isBlank();
    }

    private static String ascii(String s) {
        if (s == null) {
            return "";
        }
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
    }
}
