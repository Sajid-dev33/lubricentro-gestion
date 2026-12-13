package com.taller.vehiculos.service;

import com.taller.vehiculos.excepciones.ExportacionException;
import com.taller.vehiculos.model.DetalleVehiculo;
import com.taller.vehiculos.model.Trabajo;
import com.taller.vehiculos.model.Vehiculo;
import javafx.geometry.Insets;
import javafx.print.PrinterJob;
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

/**
 * Exportación de la información: tarjeta PDF con QR, QR en PNG, reporte PDF,
 * CSV e impresión directa. Lanza ExportacionException cuando algo falla.
 */
public class ExportService implements IExportador {

    @Override
    public VBox tarjetaVisual(Vehiculo v) {
        VBox box = new VBox(5);
        box.setPadding(new Insets(18));
        box.setPrefWidth(620);
        box.getStyleClass().add("tarjeta");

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

    @Override
    public File exportarTarjetaPdf(Vehiculo v, Window owner) {
        File destino = elegirArchivo(owner, "tarjeta_" + nombreArchivo(v) + ".pdf");
        if (destino == null) {
            return null;
        }
        try (PDDocument doc = new PDDocument()) {
            PdfSalida out = new PdfSalida(doc, 785, 13);
            out.linea(true, 15, "TARJETA / BOLETA DEL VEHICULO");
            byte[] qr = QrService.generarPng(QrService.contenidoUrl(v), 320);
            PDImageXObject imagen = PDImageXObject.createFromByteArray(doc, qr, "qr.png");
            out.imagen(imagen, 495, 700, 90, 90);
            out.y = 760;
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
            out.linea(false, 7, "Generado el " + LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) + "  |  Gestión de Vehículos");
            out.cerrar();
            doc.save(destino);
            return destino;
        } catch (Exception e) {
            throw new ExportacionException("No se pudo generar la tarjeta PDF: " + mensaje(e), e);
        }
    }

    @Override
    public File exportarReportePdf(List<Vehiculo> vehiculos, Window owner) {
        if (vehiculos == null || vehiculos.isEmpty()) {
            throw new ExportacionException("No hay vehículos para exportar.");
        }
        File destino = elegirArchivo(owner, "reporte_vehiculos.pdf");
        if (destino == null) {
            return null;
        }
        try (PDDocument doc = new PDDocument()) {
            PdfSalida out = new PdfSalida(doc, 750, 16);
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
            return destino;
        } catch (ExportacionException e) {
            throw e;
        } catch (Exception e) {
            throw new ExportacionException("No se pudo generar el reporte PDF: " + mensaje(e), e);
        }
    }

    @Override
    public File exportarQrPng(Vehiculo v, Window owner) {
        File destino = elegirArchivo(owner, "qr_" + nombreArchivo(v) + ".png");
        if (destino == null) {
            return null;
        }
        try {
            byte[] png = QrService.generarPng(QrService.contenidoUrl(v), 600);
            Files.write(destino.toPath(), png);
            return destino;
        } catch (Exception e) {
            throw new ExportacionException("No se pudo generar el código QR: " + mensaje(e), e);
        }
    }

    @Override
    public File exportarCsv(List<Vehiculo> vehiculos, Window owner) {
        if (vehiculos == null || vehiculos.isEmpty()) {
            throw new ExportacionException("No hay vehículos para exportar.");
        }
        File destino = elegirArchivo(owner, "vehiculos.csv");
        if (destino == null) {
            return null;
        }
        try {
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
            return destino;
        } catch (ExportacionException e) {
            throw e;
        } catch (Exception e) {
            throw new ExportacionException("No se pudo exportar el CSV: " + mensaje(e), e);
        }
    }

    @Override
    public void imprimirTarjeta(Vehiculo v, Window owner) {
        try {
            PrinterJob job = PrinterJob.createPrinterJob();
            if (job == null) {
                throw new ExportacionException(
                        "No se detectó ninguna impresora instalada.\n\nAlternativa: exporta la tarjeta en PDF e imprime ese archivo.");
            }
            if (!job.showPrintDialog(owner)) {
                return;
            }
            VBox tarjeta = tarjetaVisual(v);
            tarjeta.applyCss();
            tarjeta.autosize();
            if (!job.printPage(tarjeta)) {
                throw new ExportacionException("No se pudo enviar la impresión. Verifique la impresora seleccionada.");
            }
            job.endJob();
        } catch (ExportacionException e) {
            throw e;
        } catch (Exception e) {
            throw new ExportacionException("Error al imprimir: " + mensaje(e), e);
        }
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

    private static String mensaje(Exception e) {
        return e.getMessage() == null ? e.toString() : e.getMessage();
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

    /**
     * Escritor de PDF con salto de página automático.
     */
    private static final class PdfSalida {

        private final PDDocument doc;
        private final float yInicial;
        private final float paso;
        private PDPageContentStream cs;
        private float y;

        private PdfSalida(PDDocument doc, float yInicial, float paso) throws IOException {
            this.doc = doc;
            this.yInicial = yInicial;
            this.paso = paso;
            nuevaPagina();
        }

        private void nuevaPagina() throws IOException {
            PDPage pagina = new PDPage(PDRectangle.LETTER);
            doc.addPage(pagina);
            cs = new PDPageContentStream(doc, pagina);
            y = yInicial;
        }

        private void asegurarEspacio() throws IOException {
            if (y < 60) {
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
            y -= paso;
        }

        private void dato(String etiqueta, String valor) throws IOException {
            cs.beginText();
            cs.setFont(PDType1Font.HELVETICA_BOLD, 9);
            cs.newLineAtOffset(50, y);
            cs.showText(truncar((etiqueta == null ? "" : etiqueta) + ":", 25));
            cs.endText();
            cs.beginText();
            cs.setFont(PDType1Font.HELVETICA, 9);
            cs.newLineAtOffset(150, y);
            cs.showText(truncar(valor == null ? "" : valor, 85));
            cs.endText();
            y -= paso - 1;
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
