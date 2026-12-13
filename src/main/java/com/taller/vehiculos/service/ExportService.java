package com.taller.vehiculos.service;

import com.taller.vehiculos.model.DetalleVehiculo;
import com.taller.vehiculos.model.Trabajo;
import com.taller.vehiculos.model.Vehiculo;
import javafx.geometry.Insets;
import javafx.print.PrinterJob;
import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;
import javafx.stage.Window;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public final class ExportService {

    private ExportService() {
    }

    // ---------- Vista previa (tarjeta visual reutilizada en el diálogo y en la impresión) ----------

    public static VBox tarjetaVisual(Vehiculo v) {
        VBox box = new VBox(5);
        box.setPadding(new Insets(15));
        box.setPrefWidth(620);

        Label titulo = new Label("TARJETA DEL VEHÍCULO");
        titulo.getStyleClass().add("titulo-seccion");
        box.getChildren().add(titulo);

        box.getChildren().add(fila("ID", String.valueOf(v.getId())));
        box.getChildren().add(fila("Tipo", v.getTipo()));
        box.getChildren().add(fila("Marca", v.getMarca()));
        box.getChildren().add(fila("Modelo", v.getModelo()));
        box.getChildren().add(fila("Año", v.getAnio() == null ? "" : String.valueOf(v.getAnio())));
        box.getChildren().add(fila("Placa", v.getPlaca()));
        box.getChildren().add(fila("N° de serie (VIN)", v.getVin()));
        box.getChildren().add(fila("Color", v.getColor()));
        box.getChildren().add(fila("Kilometraje", v.getKilometraje() == null ? "" : String.valueOf(v.getKilometraje())));
        box.getChildren().add(fila("Cliente", v.getClienteNombre()));
        box.getChildren().add(fila("Teléfono", v.getClienteTelefono()));
        box.getChildren().add(fila("Fecha de ingreso", v.getFechaIngreso()));

        if (!v.getDetalles().isEmpty()) {
            box.getChildren().add(seccion("Detalles adicionales"));
            for (DetalleVehiculo d : v.getDetalles()) {
                box.getChildren().add(fila(d.getClave(), d.getValor()));
            }
        }
        if (!v.getTrabajos().isEmpty()) {
            box.getChildren().add(seccion("Trabajos realizados"));
            for (Trabajo t : v.getTrabajos()) {
                box.getChildren().add(fila(t.getFecha(),
                        t.getDescripcion() + "  —  " + String.format("$%,.2f", t.getCosto())));
            }
            box.getChildren().add(fila("TOTAL", String.format("$%,.2f", v.getTotalTrabajos())));
        }
        if (v.getObservaciones() != null && !v.getObservaciones().isBlank()) {
            box.getChildren().add(seccion("Observaciones"));
            Label obs = new Label(v.getObservaciones());
            obs.setWrapText(true);
            box.getChildren().add(obs);
        }
        return box;
    }

    private static HBox fila(String etiqueta, String valor) {
        Label l = new Label((etiqueta == null ? "" : etiqueta) + ":");
        l.getStyleClass().add("label-form");
        Label v = new Label(valor == null ? "" : valor);
        v.setWrapText(true);
        return new HBox(8, l, v);
    }

    private static Label seccion(String texto) {
        Label l = new Label(texto);
        l.getStyleClass().add("titulo-seccion");
        return l;
    }

    // ---------- Exportaciones con aviso ----------

    public static File exportarTarjetaPdfConAviso(Vehiculo v, Window owner) {
        try {
            File destino = elegirArchivo(owner, "tarjeta_" + nombreArchivo(v) + ".pdf");
            if (destino == null) {
                return null;
            }
            try (PDDocument doc = new PDDocument()) {
                PdfSalida out = new PdfSalida(doc);
                out.linea(true, 18, "TARJETA DEL VEHICULO");
                byte[] qr = QrService.generarPng(QrService.contenido(v), 320);
                PDImageXObject imagen = PDImageXObject.createFromByteArray(doc, qr, "qr.png");
                out.imagen(imagen, 445, 620, 120, 120);
                out.y = 720;
                out.dato("ID", String.valueOf(v.getId()));
                out.dato("Tipo", v.getTipo());
                out.dato("Marca", v.getMarca());
                out.dato("Modelo", v.getModelo());
                out.dato("Año", v.getAnio() == null ? "" : String.valueOf(v.getAnio()));
                out.dato("Placa", v.getPlaca());
                out.dato("N° de serie (VIN)", v.getVin());
                out.dato("Color", v.getColor());
                out.dato("Kilometraje", v.getKilometraje() == null ? "" : String.valueOf(v.getKilometraje()));
                out.dato("Cliente", v.getClienteNombre());
                out.dato("Teléfono", v.getClienteTelefono());
                out.dato("Fecha de ingreso", v.getFechaIngreso());
                out.espaciar();
                if (!v.getDetalles().isEmpty()) {
                    out.titulo("Detalles adicionales");
                    for (DetalleVehiculo d : v.getDetalles()) {
                        out.dato(d.getClave(), d.getValor());
                    }
                    out.espaciar();
                }
                if (!v.getTrabajos().isEmpty()) {
                    out.titulo("Trabajos realizados");
                    for (Trabajo t : v.getTrabajos()) {
                        out.asegurarEspacio();
                        out.linea(false, 10, t.getFecha() + "  |  " + t.getDescripcion()
                                + "  |  $" + String.format("%.2f", t.getCosto()));
                    }
                    out.asegurarEspacio();
                    out.linea(true, 12, "TOTAL: $" + String.format("%.2f", v.getTotalTrabajos()));
                    out.espaciar();
                }
                if (v.getObservaciones() != null && !v.getObservaciones().isBlank()) {
                    out.titulo("Observaciones");
                    for (String parte : partir(v.getObservaciones().trim(), 90)) {
                        out.asegurarEspacio();
                        out.linea(false, 10, parte);
                    }
                }
                out.asegurarEspacio();
                out.espaciar();
                out.linea(false, 8, "Generado el " + LocalDateTime.now()
                        .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) + "  |  Gestión de Vehículos");
                out.cerrar();
                doc.save(destino);
            }
            info("Tarjeta PDF generada", "El PDF con el código QR se guardó en:\n" + destino.getAbsolutePath());
            return destino;
        } catch (Exception e) {
            error("Error al generar la tarjeta PDF", e);
            return null;
        }
    }

    public static File exportarReportePdfConAviso(List<Vehiculo> vehiculos, Window owner) {
        if (vehiculos.isEmpty()) {
            aviso("No hay vehículos para exportar.");
            return null;
        }
        try {
            File destino = elegirArchivo(owner, "reporte_vehiculos.pdf");
            if (destino == null) {
                return null;
            }
            try (PDDocument doc = new PDDocument()) {
                PdfSalida out = new PdfSalida(doc);
                out.linea(true, 18, "REPORTE DE VEHÍCULOS");
                out.linea(false, 10, vehiculos.size() + " vehículo(s)  |  Generado el "
                        + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
                out.espaciar();
                for (Vehiculo v : vehiculos) {
                    out.asegurarEspacio();
                    out.linea(true, 12, "ID " + v.getId() + "  |  " + n(v.getMarca()) + " " + n(v.getModelo())
                            + " (" + n(v.getTipo()) + ")");
                    out.dato("Placa", v.getPlaca());
                    out.dato("Cliente", v.getClienteNombre());
                    out.dato("Fecha de ingreso", v.getFechaIngreso());
                    out.dato("Trabajos", v.getTrabajos().size() + " trabajo(s) — Total: $"
                            + String.format("%.2f", v.getTotalTrabajos()));
                    out.espaciar();
                }
                out.cerrar();
                doc.save(destino);
            }
            info("Reporte PDF generado", "El reporte se guardó en:\n" + destino.getAbsolutePath());
            return destino;
        } catch (Exception e) {
            error("Error al generar el reporte PDF", e);
            return null;
        }
    }

    public static File exportarQrPngConAviso(Vehiculo v, Window owner) {
        try {
            File destino = elegirArchivo(owner, "qr_" + nombreArchivo(v) + ".png");
            if (destino == null) {
                return null;
            }
            byte[] png = QrService.generarPng(QrService.contenido(v), 600);
            Files.write(destino.toPath(), png);
            info("Código QR generado", "El QR se guardó en:\n" + destino.getAbsolutePath()
                    + "\n\nSe puede imprimir y pegar en el vehículo: al escanearlo con el celular se ven los datos.");
            return destino;
        } catch (Exception e) {
            error("Error al generar el código QR", e);
            return null;
        }
    }

    public static File exportarCsvConAviso(List<Vehiculo> vehiculos, Window owner) {
        if (vehiculos.isEmpty()) {
            aviso("No hay vehículos para exportar.");
            return null;
        }
        try {
            File destino = elegirArchivo(owner, "vehiculos.csv");
            if (destino == null) {
                return null;
            }
            StringBuilder sb = new StringBuilder();
            sb.append('\uFEFF');
            sb.append("VEHICULOS\n");
            sb.append("id;tipo;marca;modelo;anio;placa;vin;color;kilometraje;cliente;telefono;fecha_ingreso;observaciones\n");
            for (Vehiculo v : vehiculos) {
                sb.append(campo(String.valueOf(v.getId()))).append(';')
                  .append(campo(v.getTipo())).append(';')
                  .append(campo(v.getMarca())).append(';')
                  .append(campo(v.getModelo())).append(';')
                  .append(campo(v.getAnio() == null ? "" : String.valueOf(v.getAnio()))).append(';')
                  .append(campo(v.getPlaca())).append(';')
                  .append(campo(v.getVin())).append(';')
                  .append(campo(v.getColor())).append(';')
                  .append(campo(v.getKilometraje() == null ? "" : String.valueOf(v.getKilometraje()))).append(';')
                  .append(campo(v.getClienteNombre())).append(';')
                  .append(campo(v.getClienteTelefono())).append(';')
                  .append(campo(v.getFechaIngreso())).append(';')
                  .append(campo(v.getObservaciones())).append('\n');
            }
            sb.append("\nDETALLES\nvehiculo_id;clave;valor\n");
            for (Vehiculo v : vehiculos) {
                for (DetalleVehiculo d : v.getDetalles()) {
                    sb.append(v.getId()).append(';')
                      .append(campo(d.getClave())).append(';')
                      .append(campo(d.getValor())).append('\n');
                }
            }
            sb.append("\nTRABAJOS\nvehiculo_id;fecha;descripcion;costo\n");
            for (Vehiculo v : vehiculos) {
                for (Trabajo t : v.getTrabajos()) {
                    sb.append(v.getId()).append(';')
                      .append(campo(t.getFecha())).append(';')
                      .append(campo(t.getDescripcion())).append(';')
                      .append(t.getCosto()).append('\n');
                }
            }
            Files.writeString(destino.toPath(), sb.toString(), StandardCharsets.UTF_8);
            info("Archivo CSV generado", "El CSV se guardó en:\n" + destino.getAbsolutePath());
            return destino;
        } catch (Exception e) {
            error("Error al exportar CSV", e);
            return null;
        }
    }

    public static void imprimirTarjetaConAviso(Vehiculo v, Window owner) {
        try {
            PrinterJob job = PrinterJob.createPrinterJob();
            if (job == null) {
                aviso("No se detectó ninguna impresora instalada.\n\nAlternativa: exporta la tarjeta en PDF e imprime ese archivo.");
                return;
            }
            if (!job.showPrintDialog(owner)) {
                return;
            }
            Node tarjeta = tarjetaVisual(v);
            tarjeta.applyCss();
            tarjeta.layout();
            if (job.printPage(tarjeta)) {
                job.endJob();
                info("Impresión enviada", "La tarjeta se envió a la impresora correctamente.");
            } else {
                aviso("No se pudo enviar la impresión. Verifique la impresora seleccionada.");
            }
        } catch (Exception e) {
            error("Error al imprimir", e);
        }
    }

    // ---------- Ayudantes internos ----------

    private static File elegirArchivo(Window owner, String nombreInicial) {
        FileChooser fc = new FileChooser();
        fc.setTitle("Guardar archivo");
        fc.setInitialFileName(nombreInicial);
        String nombre = nombreInicial.toLowerCase();
        if (nombre.endsWith(".pdf")) {
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Documento PDF (*.pdf)", "*.pdf"));
        } else if (nombre.endsWith(".png")) {
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Imagen PNG (*.png)", "*.png"));
        } else {
            fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Archivo CSV (*.csv)", "*.csv"));
        }
        return fc.showSaveDialog(owner);
    }

    private static String nombreArchivo(Vehiculo v) {
        String base = (v.getPlaca() != null && !v.getPlaca().isBlank())
                ? v.getPlaca()
                : "vehiculo_" + v.getId();
        return base.replaceAll("[^A-Za-z0-9\\-_]", "_");
    }

    private static String campo(String valor) {
        String v = valor == null ? "" : valor;
        if (v.contains(";") || v.contains("\n") || v.contains("\"")) {
            return '"' + v.replace("\"", "\"\"") + '"';
        }
        return v;
    }

    private static String n(String s) {
        return s == null ? "" : s;
    }

    private static List<String> partir(String texto, int maximo) {
        List<String> partes = new ArrayList<>();
        String restante = texto;
        while (restante.length() > maximo) {
            partes.add(restante.substring(0, maximo));
            restante = restante.substring(maximo);
        }
        partes.add(restante);
        return partes;
    }

    private static void info(String titulo, String mensaje) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, mensaje, ButtonType.OK);
        a.setHeaderText(titulo);
        a.showAndWait();
    }

    private static void aviso(String mensaje) {
        Alert a = new Alert(Alert.AlertType.WARNING, mensaje, ButtonType.OK);
        a.setHeaderText("Atención");
        a.showAndWait();
    }

    private static void error(String titulo, Exception e) {
        Alert a = new Alert(Alert.AlertType.ERROR,
                (e.getMessage() == null ? e.toString() : e.getMessage()), ButtonType.OK);
        a.setHeaderText(titulo);
        a.showAndWait();
    }

    /**
     * Escritor de PDF con salto de página automático.
     */
    private static final class PdfSalida {

        private final PDDocument doc;
        private PDPageContentStream cs;
        private float y = 750;

        private PdfSalida(PDDocument doc) throws IOException {
            this.doc = doc;
            nuevaPagina();
        }

        private void nuevaPagina() throws IOException {
            PDPage pagina = new PDPage(PDRectangle.LETTER);
            doc.addPage(pagina);
            cs = new PDPageContentStream(doc, pagina);
            y = 750;
        }

        private void asegurarEspacio() throws IOException {
            if (y < 80) {
                cs.close();
                nuevaPagina();
            }
        }

        private void cerrar() throws IOException {
            cs.close();
        }

        private void linea(boolean negrita, float tamano, String texto) throws IOException {
            cs.beginText();
            cs.setFont(negrita ? PDType1Font.HELVETICA_BOLD : PDType1Font.HELVETICA, tamano);
            cs.newLineAtOffset(50, y);
            cs.showText(truncar(texto == null ? "" : texto, 90));
            cs.endText();
            y -= 16;
        }

        private void dato(String etiqueta, String valor) throws IOException {
            cs.beginText();
            cs.setFont(PDType1Font.HELVETICA_BOLD, 10);
            cs.newLineAtOffset(50, y);
            cs.showText(truncar((etiqueta == null ? "" : etiqueta) + ":", 25));
            cs.endText();
            cs.beginText();
            cs.setFont(PDType1Font.HELVETICA, 10);
            cs.newLineAtOffset(160, y);
            cs.showText(truncar(valor == null ? "" : valor, 80));
            cs.endText();
            y -= 15;
        }

        private void titulo(String texto) throws IOException {
            y -= 6;
            linea(true, 13, texto);
        }

        private void espaciar() {
            y -= 10;
        }

        private void imagen(PDImageXObject imagen, float x, float yImagen, float ancho, float alto) throws IOException {
            cs.drawImage(imagen, x, yImagen, ancho, alto);
        }

        private static String truncar(String texto, int maximo) {
            return texto.length() <= maximo ? texto : texto.substring(0, maximo - 3) + "...";
        }
    }
}
