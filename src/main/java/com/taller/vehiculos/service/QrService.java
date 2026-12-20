package com.taller.vehiculos.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.taller.vehiculos.model.DetalleVehiculo;
import com.taller.vehiculos.model.Trabajo;
import com.taller.vehiculos.model.Vehiculo;

import java.io.ByteArrayOutputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;

/**
 * Genera el código QR del vehículo. El QR contiene un resumen de los datos en
 * texto plano: la información viaja dentro del propio QR y no se publica en
 * ningún sitio de internet.
 */
public final class QrService {

    /**
     * Dirección de la ficha online (página estática en GitHub Pages, carpeta docs/).
     * Se puede cambiar sin recompilar pasando la propiedad del sistema -Dficha.url.base=...
     * OJO: si algún día cambia esta dirección, los QRs ya impresos dejan de abrir;
     * por eso la boleta también conserva la opción del QR de texto privado.
     */
    public static final String URL_BASE_FICHA = System.getProperty("ficha.url.base",
            "https://sajid-dev33.github.io/lubricentro-gestion/ficha.html");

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
     * URL de la ficha online del vehículo. Los datos viajan en el fragmento (#) de
     * la URL: esa parte NUNCA llega a ningún servidor, el navegador la procesa
     * localmente. Se dejan fuera teléfono, nombre del cliente y VIN (datos sensibles),
     * y se usan claves cortas para que el QR sea fácil de escanear desde el papel.
     */
    public static String urlFichaOnline(Vehiculo v) {
        StringBuilder sb = new StringBuilder(URL_BASE_FICHA);
        sb.append('#');
        agregarParametro(sb, "i", String.valueOf(v.getId()));
        agregarParametro(sb, "t", v.getTipo());
        agregarParametro(sb, "b", v.getMarca());
        agregarParametro(sb, "mo", v.getModelo());
        agregarParametro(sb, "a", v.getAnio() == null ? "" : String.valueOf(v.getAnio()));
        agregarParametro(sb, "p", v.getPlaca());
        agregarParametro(sb, "km", v.getKilometraje() == null ? "" : String.valueOf(v.getKilometraje()));
        agregarParametro(sb, "f", v.getFechaIngreso());
        agregarParametro(sb, "oa", v.getProximoAceite());
        agregarParametro(sb, "fm", v.getFechaMantencion());
        return sb.toString();
    }

    private static void agregarParametro(StringBuilder sb, String clave, String valor) {
        if (valor == null || valor.isBlank()) {
            return;
        }
        if (sb.charAt(sb.length() - 1) != '#') {
            sb.append('&');
        }
        sb.append(clave).append('=')
          .append(URLEncoder.encode(valor.trim(), StandardCharsets.UTF_8));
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
        if (v.getKilometraje() != null) sb.append("Kilometraje actual: ").append(v.getKilometraje()).append('\n');
        if (noVacio(v.getClienteNombre())) sb.append("Cliente: ").append(ascii(v.getClienteNombre())).append('\n');
        if (noVacio(v.getClienteTelefono())) sb.append("Telefono: ").append(ascii(v.getClienteTelefono())).append('\n');
        sb.append("Fecha ingreso: ").append(v.getFechaIngreso()).append('\n');
        if (noVacio(v.getProximoAceite())) sb.append("Proximo cambio de aceite: ").append(v.getProximoAceite()).append('\n');
        if (noVacio(v.getFechaMantencion())) sb.append("Fecha mantencion: ").append(v.getFechaMantencion()).append('\n');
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
