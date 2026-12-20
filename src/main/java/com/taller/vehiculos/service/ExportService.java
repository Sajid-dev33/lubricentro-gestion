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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Exportación de la información: tarjeta PDF tipo boleta con QR, QR en PNG
 * (texto privado) o QR hacia la página web local, reporte PDF, CSV e impresión.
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
        agregarFila(box, "Tipo", v.getTipo());
        agregarFila(box, "Marca", v.getMarca());
        agregarFila(box, "Modelo", v.getModelo());
        agregarFila(box, "Año", v.getAnio() == null ? "" : String.valueOf(v.getAnio()));
        agregarFila(box, "Placa", v.getPlaca());
        agregarFila(box, "N° de serie (VIN)", v.getVin());
        agregarFila(box, "Color", v.getColor());
        agregarFila(box, "Kilometraje actual", v.getKilometraje() == null ? "" : String.valueOf(v.getKilometraje()));
        agregarFila(box, "Cliente", v.getClienteNombre());
        agregarFila(box, "Teléfono", v.getClienteTelefono());
        agregarFila(box, "Fecha de ingreso", fechaBonita(v.getFechaIngreso()));
        agregarFila(box, "Próximo cambio de aceite", fechaBonita(v.getProximoAceite()));
        agregarFila(box, "Fecha de mantención", fechaBonita(v.getFechaMantencion()));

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
            // Boleta en tamaño carta (216 × 279 mm = 612 × 792 pt): al imprimir, el PDF
            // sale 1:1 y llena la hoja en lugar de quedar en una esquina.
            PdfSalida out = new PdfSalida(doc, 758, 24, 50, 200, 452, 562);

            out.linea(true, 20, "TARJETA DEL VEHÍCULO");
            out.linea(false, 10, "ID " + v.getId() + "  |  Ingreso " + n(v.getFechaIngreso())
                    + "  |  " + n(v.getTipo()));
            out.lineaSeparadora();

            // El QR de la boleta abre la ficha online (página pública): funciona en
            // cualquier celular con internet. Los datos van en el fragmento (#) de la
            // URL, que nunca llega a ningún servidor.
            byte[] qr = QrService.generarPng(QrService.urlFichaOnline(v), 400);
            PDImageXObject imagen = PDImageXObject.createFromByteArray(doc, qr, "qr.png");
            out.imagen(imagen, 452, 620, 110, 110);
            out.rectangulo(452, 620, 110, 110);
            out.textoEn(452, 607, 8, "Escanea con tu celular");

            // Solo se escriben los datos generales donde el usuario escribió algo.
            out.dato("ID", String.valueOf(v.getId()), 40);
            out.datoSiHay("Tipo", v.getTipo(), 40);
            out.datoSiHay("Marca", v.getMarca(), 40);
            out.datoSiHay("Modelo", v.getModelo(), 40);
            out.datoSiHay("Año", v.getAnio() == null ? "" : String.valueOf(v.getAnio()), 40);
            out.datoSiHay("Placa", v.getPlaca(), 40);
            out.datoSiHay("N° de serie (VIN)", v.getVin(), 40);
            out.datoSiHay("Color", v.getColor(), 40);
            out.datoSiHay("Kilometraje actual", v.getKilometraje() == null ? "" : String.valueOf(v.getKilometraje()), 40);
            out.datoSiHay("Cliente", v.getClienteNombre(), 40);
            out.datoSiHay("Teléfono", v.getClienteTelefono(), 40);
            out.datoSiHay("Fecha de ingreso", fechaBonita(v.getFechaIngreso()), 40);
            out.datoSiHay("Próximo cambio de aceite", fechaBonita(v.getProximoAceite()), 40);
            out.datoSiHay("Fecha de mantención", fechaBonita(v.getFechaMantencion()), 40);

            if (!v.getDetalles().isEmpty()) {
                out.seccion("DETALLES ADICIONALES");
                for (DetalleVehiculo d : v.getDetalles()) {
                    out.asegurarEspacio();
                    out.dato(d.getClave(), d.getValor(), 40);
                }
            }
            if (!v.getTrabajos().isEmpty()) {
                out.seccion("TRABAJOS REALIZADOS");
                for (Trabajo t : v.getTrabajos()) {
                    out.asegurarEspacio();
                    out.linea(false, 10, t.getFecha() + "  |  " + t.getDescripcion()
                            + "  |  $" + String.format("%.2f", t.getCosto()));
                }
                out.asegurarEspacio();
                out.linea(true, 13, "TOTAL: $" + String.format("%.2f", v.getTotalTrabajos()));
            }
            if (hayDato(v.getObservaciones())) {
                out.seccion("OBSERVACIONES");
                for (String parte : partir(v.getObservaciones().trim(), 78)) {
                    out.asegurarEspacio();
                    out.linea(false, 10, parte);
                }
            }
            out.asegurarEspacio();
            out.linea(false, 8, "Generado el " + LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")) + "  |  Gestión de Vehículos");
            out.cerrar();

            agregarReverso(doc);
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
            PdfSalida out = new PdfSalida(doc, 750, 16, 40, 150, 472, 572);
            out.linea(true, 18, "REPORTE DE VEHÍCULOS");
            out.linea(false, 10, vehiculos.size() + " vehículo(s)  |  Generado el "
                    + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")));
            out.espaciar();
            for (Vehiculo v : vehiculos) {
                out.asegurarEspacio();
                out.linea(true, 12, "ID " + v.getId() + "  |  " + n(v.getMarca()) + " " + n(v.getModelo())
                        + " (" + n(v.getTipo()) + ")");
                out.dato("Placa", v.getPlaca(), 85);
                out.dato("Cliente", v.getClienteNombre(), 85);
                out.dato("Fecha de ingreso", v.getFechaIngreso(), 85);
                out.dato("Trabajos", v.getTrabajos().size() + " trabajo(s) — Total: $"
                        + String.format("%.2f", v.getTotalTrabajos()), 85);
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
            byte[] png = QrService.generarPng(QrService.contenido(v), 600);
            Files.write(destino.toPath(), png);
            return destino;
        } catch (Exception e) {
            throw new ExportacionException("No se pudo generar el código QR: " + mensaje(e), e);
        }
    }

    @Override
    public File exportarQrPaginaWeb(Vehiculo v, Window owner) {
        String url;
        try {
            url = ServidorFicha.url(v);
        } catch (Exception e) {
            throw new ExportacionException("No se pudo iniciar la página local: " + mensaje(e), e);
        }
        File destino = elegirArchivo(owner, "qr_web_" + nombreArchivo(v) + ".png");
        if (destino == null) {
            return null;
        }
        try {
            byte[] png = QrService.generarPng(url, 600);
            Files.write(destino.toPath(), png);
            return destino;
        } catch (Exception e) {
            throw new ExportacionException("No se pudo generar el código QR: " + mensaje(e), e);
        }
    }

    @Override
    public File exportarQrFichaOnline(Vehiculo v, Window owner) {
        File destino = elegirArchivo(owner, "qr_ficha_online_" + nombreArchivo(v) + ".png");
        if (destino == null) {
            return null;
        }
        try {
            byte[] png = QrService.generarPng(QrService.urlFichaOnline(v), 600);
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
            sb.append("id;tipo;marca;modelo;anio;placa;vin;color;kilometraje_actual;cliente;telefono;fecha_ingreso;proximo_aceite;fecha_mantencion;observaciones\n");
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
                  .append(campo(v.getProximoAceite())).append(';')
                  .append(campo(v.getFechaMantencion())).append(';')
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
            sb.append("\nTRABAJOS\nvehiculo_id;fecha;descripcion;costo;pagado\n");
            for (Vehiculo v : vehiculos) {
                for (Trabajo t : v.getTrabajos()) {
                    sb.append(v.getId()).append(';')
                      .append(campo(t.getFecha())).append(';')
                      .append(campo(t.getDescripcion())).append(';')
                      .append(t.getCosto()).append(';')
                      .append(t.isPagado() ? "SI" : "NO").append('\n');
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

    /** Devuelve true si el texto tiene contenido visible (para omitir campos vacíos). */
    private static boolean hayDato(String valor) {
        return valor != null && !valor.isBlank();
    }

    /** Convierte una fecha ISO (2025-01-15) a formato 15/01/2025; si no es fecha, la devuelve tal cual. */
    private static String fechaBonita(String iso) {
        if (!hayDato(iso)) {
            return "";
        }
        try {
            return LocalDate.parse(iso.trim()).format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
        } catch (Exception e) {
            return iso.trim();
        }
    }

    /** Agrega la fila solo si el valor tiene contenido: la boleta no muestra campos vacíos. */
    private static void agregarFila(VBox box, String etiqueta, String valor) {
        if (hayDato(valor)) {
            box.getChildren().add(fila(etiqueta, valor));
        }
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
     * Agrega el reverso de la boleta con el logo del lubricentro. Si aún no existe
     * el archivo "logo-lubricentro.png" en las imágenes del programa, no se agrega
     * nada (el PDF queda con una sola página). Cuando el cliente entregue su logo,
     * basta con guardar el archivo con ese nombre y reconstruir la aplicación.
     */
    private static void agregarReverso(PDDocument doc) throws IOException {
        java.net.URL logoUrl = ExportService.class.getResource("/com/taller/vehiculos/imagenes/logo-lubricentro.png");
        if (logoUrl == null) {
            return;
        }
        PDImageXObject logo = PDImageXObject.createFromByteArray(doc,
                logoUrl.openStream().readAllBytes(), "logo-lubricentro.png");
        PDPage reverso = new PDPage(PDRectangle.LETTER);
        doc.addPage(reverso);
        try (PDPageContentStream cs = new PDPageContentStream(doc, reverso)) {
            // Escala el logo para que quepa centrado en la hoja.
            float maxAncho = 380;
            float maxAlto = 380;
            float escala = Math.min(1, Math.min(maxAncho / logo.getWidth(), maxAlto / logo.getHeight()));
            float ancho = logo.getWidth() * escala;
            float alto = logo.getHeight() * escala;
            float x = (PDRectangle.LETTER.getWidth() - ancho) / 2;
            float y = (PDRectangle.LETTER.getHeight() - alto) / 2;
            cs.drawImage(logo, x, y, ancho, alto);
        }
    }

    /**
     * Escritor de PDF con salto de página automático y geometría controlada.
     */
    private static final class PdfSalida {

        private final float xEtiqueta;
        private final float xValor;
        private final float xQr;
        private final float xFin;

        private final PDDocument doc;
        private final float yInicial;
        private final float paso;
        private PDPageContentStream cs;
        private float y;

        private PdfSalida(PDDocument doc, float yInicial, float paso,
                          float xEtiqueta, float xValor, float xQr, float xFin) throws IOException {
            this.doc = doc;
            this.yInicial = yInicial;
            this.paso = paso;
            this.xEtiqueta = xEtiqueta;
            this.xValor = xValor;
            this.xQr = xQr;
            this.xFin = xFin;
            nuevaPagina();
        }

        private void nuevaPagina() throws IOException {
            PDPage pagina = new PDPage(PDRectangle.LETTER);
            doc.addPage(pagina);
            cs = new PDPageContentStream(doc, pagina);
            y = yInicial;
        }

        private void asegurarEspacio() throws IOException {
            if (y < 70) {
                cs.close();
                nuevaPagina();
            }
        }

        private void cerrar() throws IOException {
            cs.close();
        }

        private void textoEn(float x, float yTexto, float tamano, String texto) throws IOException {
            cs.beginText();
            cs.setFont(PDType1Font.HELVETICA, tamano);
            cs.newLineAtOffset(x, yTexto);
            cs.showText(texto == null ? "" : texto);
            cs.endText();
        }

        private void linea(boolean negrita, float tamano, String texto) throws IOException {
            cs.beginText();
            cs.setFont(negrita ? PDType1Font.HELVETICA_BOLD : PDType1Font.HELVETICA, tamano);
            cs.newLineAtOffset(xEtiqueta, y);
            cs.showText(truncar(texto == null ? "" : texto, 85));
            cs.endText();
            y -= paso;
        }

        private void dato(String etiqueta, String valor, int maxCaracteresValor) throws IOException {
            cs.beginText();
            cs.setFont(PDType1Font.HELVETICA_BOLD, 11);
            cs.newLineAtOffset(xEtiqueta, y);
            cs.showText(truncar((etiqueta == null ? "" : etiqueta) + ":", 26));
            cs.endText();
            cs.beginText();
            cs.setFont(PDType1Font.HELVETICA, 11);
            cs.newLineAtOffset(xValor, y);
            cs.showText(truncar(valor == null ? "" : valor, maxCaracteresValor));
            cs.endText();
            y -= paso - 6;
        }

        /** Escribe un dato solo si el valor tiene contenido (la boleta no muestra campos vacíos). */
        private void datoSiHay(String etiqueta, String valor, int maxCaracteresValor) throws IOException {
            if (hayDato(valor)) {
                dato(etiqueta, valor, maxCaracteresValor);
            }
        }

        private void seccion(String texto) throws IOException {
            y -= 10;
            linea(true, 13, texto);
            y += 6;
        }

        private void espaciar() {
            y -= 8;
        }

        private void lineaSeparadora() throws IOException {
            cs.setLineWidth(1);
            cs.moveTo(xEtiqueta, y);
            cs.lineTo(xFin, y);
            cs.stroke();
            y -= 18;
        }

        private void rectangulo(float x, float yRec, float ancho, float alto) throws IOException {
            cs.setLineWidth(0.8f);
            cs.addRect(x, yRec, ancho, alto);
            cs.stroke();
        }

        private void imagen(PDImageXObject imagen, float x, float yImagen, float ancho, float alto) throws IOException {
            cs.drawImage(imagen, x, yImagen, ancho, alto);
        }

        private static String truncar(String texto, int maximo) {
            return texto.length() <= maximo ? texto : texto.substring(0, maximo - 3) + "...";
        }
    }
}
