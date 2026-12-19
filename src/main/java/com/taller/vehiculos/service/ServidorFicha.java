package com.taller.vehiculos.service;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.taller.vehiculos.model.DetalleVehiculo;
import com.taller.vehiculos.model.Trabajo;
import com.taller.vehiculos.model.Vehiculo;
import com.taller.vehiculos.model.dao.VehiculoDAO;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/**
 * Sirve las fichas de los vehículos como páginas web dentro de la red local
 * (el WiFi del taller). Los datos nunca salen a internet: el QR apunta a la
 * dirección de esta computadora, por ejemplo http://192.168.1.50:8080/ficha/3
 */
public final class ServidorFicha {

    private static final int[] PUERTOS = {8080, 8081, 8082, 8083};
    private static HttpServer servidor;
    private static int puerto;

    private ServidorFicha() {
    }

    public static synchronized void iniciar() throws IOException {
        if (servidor != null) {
            return;
        }
        IOException ultimoError = null;
        for (int puertoPrueba : PUERTOS) {
            try {
                servidor = HttpServer.create(new InetSocketAddress(puertoPrueba), 0);
                puerto = puertoPrueba;
                break;
            } catch (IOException e) {
                ultimoError = e;
            }
        }
        if (servidor == null) {
            throw new IOException("No se pudo abrir un puerto local (8080-8083). "
                    + (ultimoError == null ? "" : ultimoError.getMessage()));
        }
        servidor.createContext("/", ServidorFicha::atender);
        servidor.setExecutor(null);
        servidor.start();
    }

    public static synchronized String url(Vehiculo v) throws IOException {
        iniciar();
        return "http://" + ipLocal() + ":" + puerto + "/ficha/" + v.getId();
    }

    private static void atender(HttpExchange exchange) throws IOException {
        try {
            String ruta = exchange.getRequestURI().getPath();
            String html;
            if (ruta.startsWith("/ficha/")) {
                html = paginaFicha(ruta.substring("/ficha/".length()));
            } else {
                html = paginaIndice();
            }
            byte[] bytes = html.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream salida = exchange.getResponseBody()) {
                salida.write(bytes);
            }
        } finally {
            exchange.close();
        }
    }

    private static String paginaFicha(String idTexto) {
        int id;
        try {
            id = Integer.parseInt(idTexto.trim());
        } catch (NumberFormatException e) {
            return paginaMensaje("Ficha no encontrada", "La dirección solicitada no es válida.");
        }
        for (Vehiculo v : new VehiculoDAO().listar()) {
            if (v.getId() == id) {
                return fichaHtml(v);
            }
        }
        return paginaMensaje("Ficha no disponible",
                "La ficha #" + id + " ya no existe: el vehículo fue eliminado o su número cambió. "
                        + "Vuelve a imprimir el QR desde el programa.");
    }

    private static String fichaHtml(Vehiculo v) {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang=\"es\"><head><meta charset=\"utf-8\">")
          .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
          .append("<title>Vehículo #").append(v.getId()).append("</title><style>")
          .append("body{font-family:system-ui,Arial,sans-serif;background:#eef2f7;margin:0;padding:16px}")
          .append(".tarjeta{background:#fff;border-radius:12px;padding:20px;max-width:620px;margin:0 auto;")
          .append("box-shadow:0 4px 14px rgba(15,23,42,.08)}")
          .append("h1{font-size:20px;color:#0f172a;margin:0 0 4px 0}")
          .append(".sub{color:#64748b;font-size:13px;margin:0 0 14px 0}")
          .append("table{width:100%;border-collapse:collapse;margin-bottom:4px}")
          .append("td{padding:7px 8px;border-bottom:1px solid #eef2f7;font-size:14px;color:#1e293b;vertical-align:top}")
          .append("td.k{font-weight:bold;color:#334155;width:42%}")
          .append(".seccion{margin:16px 0 6px 0;font-size:12px;font-weight:bold;color:#2563eb}")
          .append(".total{font-size:16px;font-weight:bold;color:#0f172a;margin-top:14px}")
          .append(".pie{color:#94a3b8;font-size:11px;margin-top:16px}")
          .append("</style></head><body><div class=\"tarjeta\">");

        sb.append("<h1>Tarjeta del vehículo #").append(v.getId()).append("</h1>");
        sb.append("<p class=\"sub\">").append(esc(v.getMarca())).append(' ').append(esc(v.getModelo()))
          .append(" &middot; ").append(esc(v.getTipo())).append("</p>");

        sb.append("<table>");
        fila(sb, "Placa", v.getPlaca());
        fila(sb, "Año", v.getAnio() == null ? "" : String.valueOf(v.getAnio()));
        fila(sb, "Color", v.getColor());
        fila(sb, "N° de serie (VIN)", v.getVin());
        fila(sb, "Kilometraje actual", v.getKilometraje() == null ? "" : String.valueOf(v.getKilometraje()));
        fila(sb, "Cliente", v.getClienteNombre());
        fila(sb, "Teléfono", v.getClienteTelefono());
        fila(sb, "Fecha de ingreso", v.getFechaIngreso());
        fila(sb, "Próximo cambio de aceite", v.getProximoAceite());
        fila(sb, "Fecha de mantención", v.getFechaMantencion());
        sb.append("</table>");

        if (!v.getDetalles().isEmpty()) {
            sb.append("<div class=\"seccion\">DETALLES ADICIONALES</div><table>");
            for (DetalleVehiculo d : v.getDetalles()) {
                fila(sb, d.getClave(), d.getValor());
            }
            sb.append("</table>");
        }
        if (!v.getTrabajos().isEmpty()) {
            sb.append("<div class=\"seccion\">TRABAJOS REALIZADOS</div><table>");
            for (Trabajo t : v.getTrabajos()) {
                sb.append("<tr><td class=\"k\">").append(esc(t.getFecha())).append("</td><td>")
                  .append(esc(t.getDescripcion())).append("</td><td style=\"text-align:right\">")
                  .append(String.format("$%,.2f", t.getCosto())).append("</td></tr>");
            }
            sb.append("</table>");
            sb.append("<p class=\"total\">Total de trabajos: ")
              .append(String.format("$%,.2f", v.getTotalTrabajos())).append("</p>");
        }
        if (v.getObservaciones() != null && !v.getObservaciones().isBlank()) {
            sb.append("<div class=\"seccion\">OBSERVACIONES</div><p style=\"font-size:14px\">")
              .append(esc(v.getObservaciones())).append("</p>");
        }
        sb.append("<p class=\"pie\">Ficha servida localmente por el programa Gestión de Vehículos.</p>");
        sb.append("</div></body></html>");
        return sb.toString();
    }

    private static String paginaIndice() {
        StringBuilder sb = new StringBuilder();
        sb.append("<!DOCTYPE html><html lang=\"es\"><head><meta charset=\"utf-8\">")
          .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
          .append("<title>Vehículos</title><style>")
          .append("body{font-family:system-ui,Arial,sans-serif;background:#eef2f7;margin:0;padding:16px}")
          .append(".tarjeta{background:#fff;border-radius:12px;padding:20px;max-width:620px;margin:0 auto;box-shadow:0 4px 14px rgba(15,23,42,.08)}")
          .append("h1{font-size:20px;color:#0f172a}li{margin:6px 0;font-size:15px}")
          .append("a{color:#2563eb;text-decoration:none}</style></head><body><div class=\"tarjeta\"><h1>Vehículos registrados</h1><ul>");
        for (Vehiculo v : new VehiculoDAO().listar()) {
            sb.append("<li><a href=\"/ficha/").append(v.getId()).append("\">#").append(v.getId())
              .append(" — ").append(esc(v.getMarca())).append(' ').append(esc(v.getModelo()))
              .append(" (").append(esc(v.getPlaca() == null ? "" : v.getPlaca())).append(")</a></li>");
        }
        sb.append("</ul></div></body></html>");
        return sb.toString();
    }

    private static String paginaMensaje(String titulo, String mensaje) {
        return "<!DOCTYPE html><html lang=\"es\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
                + "<title>" + esc(titulo) + "</title>"
                + "<style>body{font-family:system-ui,Arial,sans-serif;background:#eef2f7;padding:24px}"
                + ".tarjeta{background:#fff;border-radius:12px;padding:24px;max-width:520px;margin:40px auto}</style></head>"
                + "<body><div class=\"tarjeta\"><h1>" + esc(titulo) + "</h1><p>" + esc(mensaje) + "</p></div></body></html>";
    }

    private static void fila(StringBuilder sb, String etiqueta, String valor) {
        // La ficha pública solo muestra datos generales donde se escribió algo.
        if (valor == null || valor.isBlank()) {
            return;
        }
        sb.append("<tr><td class=\"k\">").append(esc(etiqueta)).append("</td><td>")
          .append(esc(valor)).append("</td></tr>");
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String ipLocal() {
        try {
            for (NetworkInterface ni : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                for (var direccion : ni.getInterfaceAddresses()) {
                    if (direccion.getAddress().isSiteLocalAddress()
                            && direccion.getAddress().getHostAddress().contains(".")) {
                        return direccion.getAddress().getHostAddress();
                    }
                }
            }
        } catch (SocketException ignore) {
            // sin red: se usa localhost
        }
        return "127.0.0.1";
    }
}
