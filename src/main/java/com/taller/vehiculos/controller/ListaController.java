package com.taller.vehiculos.controller;

import com.taller.vehiculos.excepciones.ExportacionException;
import com.taller.vehiculos.excepciones.PersistenciaException;
import com.taller.vehiculos.model.Vehiculo;
import com.taller.vehiculos.model.dao.Database;
import com.taller.vehiculos.model.dao.IVehiculoDAO;
import com.taller.vehiculos.model.dao.VehiculoDAO;
import com.taller.vehiculos.service.ExportService;
import com.taller.vehiculos.service.IExportador;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Vista 2: consulta de todo lo guardado en la base de datos, con búsquedas,
 * edición, eliminación y exportaciones.
 */
public class ListaController {

    private final IVehiculoDAO dao = new VehiculoDAO();
    private final IExportador exportador = new ExportService();
    private final ObservableList<Vehiculo> datos = FXCollections.observableArrayList();
    private FilteredList<Vehiculo> filtrados;

    @FXML private TextField txtBuscar;
    @FXML private TableView<Vehiculo> tabla;
    @FXML private TableColumn<Vehiculo, Number> colId;
    @FXML private TableColumn<Vehiculo, String> colTipo;
    @FXML private TableColumn<Vehiculo, String> colMarca;
    @FXML private TableColumn<Vehiculo, String> colModelo;
    @FXML private TableColumn<Vehiculo, Number> colAnio;
    @FXML private TableColumn<Vehiculo, String> colPlaca;
    @FXML private TableColumn<Vehiculo, String> colCliente;
    @FXML private TableColumn<Vehiculo, String> colFecha;
    @FXML private TableColumn<Vehiculo, Number> colTotal;
    @FXML private Label lblDb;

    @FXML
    private void initialize() {
        colId.setCellValueFactory(new PropertyValueFactory<>("id"));
        colTipo.setCellValueFactory(new PropertyValueFactory<>("tipo"));
        colMarca.setCellValueFactory(new PropertyValueFactory<>("marca"));
        colModelo.setCellValueFactory(new PropertyValueFactory<>("modelo"));
        colAnio.setCellValueFactory(new PropertyValueFactory<>("anio"));
        colPlaca.setCellValueFactory(new PropertyValueFactory<>("placa"));
        colCliente.setCellValueFactory(new PropertyValueFactory<>("clienteNombre"));
        colFecha.setCellValueFactory(new PropertyValueFactory<>("fechaIngreso"));
        colTotal.setCellValueFactory(new PropertyValueFactory<>("totalTrabajos"));

        filtrados = new FilteredList<>(datos, v -> true);
        SortedList<Vehiculo> ordenados = new SortedList<>(filtrados);
        ordenados.comparatorProperty().bind(tabla.comparatorProperty());
        tabla.setItems(ordenados);

        txtBuscar.textProperty().addListener((obs, viejo, nuevo) -> filtrados.setPredicate(v -> {
            if (nuevo == null || nuevo.isBlank()) {
                return true;
            }
            String q = nuevo.toLowerCase();
            return contiene(v.getTipo(), q) || contiene(v.getMarca(), q) || contiene(v.getModelo(), q)
                    || contiene(v.getPlaca(), q) || contiene(v.getClienteNombre(), q)
                    || contiene(v.getFechaIngreso(), q);
        }));

        lblDb.setText("Base de datos: " + Database.dbPath());
    }

    public void recargar() {
        try {
            datos.setAll(dao.listar());
        } catch (PersistenciaException e) {
            error("Error de base de datos", e.getMessage());
        }
    }

    @FXML
    private void verDetalles() {
        Vehiculo v = seleccion("Seleccione un vehículo de la tabla para ver sus detalles.");
        if (v == null) {
            return;
        }
        Dialog<Void> dialogo = new Dialog<>();
        dialogo.setTitle("Detalles del vehículo");
        dialogo.setHeaderText(n(v.getMarca()) + " " + n(v.getModelo()) + "  (" + n(v.getTipo()) + ")");

        VBox contenido = exportador.tarjetaVisual(v);
        ScrollPane scroll = new ScrollPane(contenido);
        scroll.setFitToWidth(true);
        scroll.setPrefSize(660, 520);
        dialogo.getDialogPane().setContent(scroll);

        ButtonType btnPdf = new ButtonType("Exportar tarjeta PDF", ButtonBar.ButtonData.LEFT);
        ButtonType btnQr = new ButtonType("Exportar QR (PNG)", ButtonBar.ButtonData.LEFT);
        ButtonType btnQrFicha = new ButtonType("QR ficha online", ButtonBar.ButtonData.LEFT);
        ButtonType btnQrWeb = new ButtonType("QR de página web", ButtonBar.ButtonData.LEFT);
        ButtonType btnImprimir = new ButtonType("Imprimir", ButtonBar.ButtonData.LEFT);
        dialogo.getDialogPane().getButtonTypes().setAll(btnPdf, btnQr, btnQrFicha, btnQrWeb, btnImprimir, ButtonType.CLOSE);
        dialogo.setResultConverter(bt -> {
            Window ventana = dialogo.getDialogPane().getScene().getWindow();
            try {
                if (bt == btnPdf) {
                    File f = exportador.exportarTarjetaPdf(v, ventana);
                    if (f != null) {
                        info("Tarjeta PDF generada", "El PDF con el código QR se guardó en:\n" + f.getAbsolutePath());
                    }
                } else if (bt == btnQr) {
                    File f = exportador.exportarQrPng(v, ventana);
                    if (f != null) {
                        info("Código QR generado", "El QR se guardó en:\n" + f.getAbsolutePath());
                    }
                } else if (bt == btnQrFicha) {
                    File f = exportador.exportarQrFichaOnline(v, ventana);
                    if (f != null) {
                        info("QR ficha online generado",
                                "El QR se guardó en:\n" + f.getAbsolutePath()
                                        + "\n\nAl escanearlo con cualquier celular (aun con datos móviles) se abre una"
                                        + " página con la ficha del vehículo. Los datos viajan dentro del propio QR y"
                                        + " no se guardan en ningún servidor.");
                    }
                } else if (bt == btnQrWeb) {
                    File f = exportador.exportarQrPaginaWeb(v, ventana);
                    if (f != null) {
                        info("QR de página web generado",
                                "El QR se guardó en:\n" + f.getAbsolutePath()
                                        + "\n\nApunta a una página con la ficha completa del vehículo, servida por este programa en la red local."
                                        + "\n\nFunciona con cualquier celular conectado al mismo WiFi que la computadora,"
                                        + " mientras este programa esté abierto. Los datos no salen a internet.");
                    }
                } else if (bt == btnImprimir) {
                    exportador.imprimirTarjeta(v, ventana);
                    info("Impresión enviada", "La tarjeta se envió a la impresora correctamente.");
                }
            } catch (ExportacionException e) {
                error("Error al exportar o imprimir", e.getMessage());
            }
            return null;
        });
        dialogo.showAndWait();
    }

    @FXML
    private void editar() {
        Vehiculo v = seleccion("Seleccione un vehículo de la tabla para editarlo.");
        if (v == null) {
            return;
        }
        AppContext.getForm().cargarVehiculo(v);
        AppContext.irAlFormulario();
    }

    @FXML
    private void eliminar() {
        Vehiculo v = seleccion("Seleccione un vehículo de la tabla para eliminarlo.");
        if (v == null) {
            return;
        }
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Eliminar el vehículo " + n(v.getMarca()) + " " + n(v.getModelo())
                        + " y todos sus detalles y trabajos?\nEsta acción no se puede deshacer.",
                ButtonType.OK, ButtonType.CANCEL);
        confirmacion.setHeaderText("Confirmar eliminación");
        confirmacion.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.OK) {
                try {
                    dao.eliminar(v.getId());
                    recargar();
                } catch (PersistenciaException e) {
                    error("Error de base de datos", e.getMessage());
                }
            }
        });
    }

    @FXML
    private void exportarTarjeta() {
        Vehiculo v = seleccion("Seleccione un vehículo para exportar su tarjeta en PDF.");
        if (v == null) {
            return;
        }
        try {
            File f = exportador.exportarTarjetaPdf(v, ventana());
            if (f != null) {
                info("Tarjeta PDF generada", "El PDF con el código QR se guardó en:\n" + f.getAbsolutePath());
            }
        } catch (ExportacionException e) {
            error("Error al exportar", e.getMessage());
        }
    }

    @FXML
    private void exportarQr() {
        Vehiculo v = seleccion("Seleccione un vehículo para exportar su código QR.");
        if (v == null) {
            return;
        }
        try {
            File f = exportador.exportarQrPng(v, ventana());
            if (f != null) {
                info("Código QR generado",
                        "El QR se guardó en:\n" + f.getAbsolutePath()
                                + "\n\nAl escanearlo con el celular se abre el navegador (Google) con la información del vehículo.");
            }
        } catch (ExportacionException e) {
            error("Error al exportar", e.getMessage());
        }
    }

    @FXML
    private void exportarReporte() {
        try {
            List<Vehiculo> lista = new ArrayList<>(filtrados);
            File f = exportador.exportarReportePdf(lista, ventana());
            if (f != null) {
                info("Reporte PDF generado", "El reporte se guardó en:\n" + f.getAbsolutePath());
            }
        } catch (ExportacionException e) {
            error("Error al exportar", e.getMessage());
        }
    }

    @FXML
    private void exportarCsv() {
        try {
            List<Vehiculo> lista = new ArrayList<>(filtrados);
            File f = exportador.exportarCsv(lista, ventana());
            if (f != null) {
                info("Archivo CSV generado", "El CSV se guardó en:\n" + f.getAbsolutePath());
            }
        } catch (ExportacionException e) {
            error("Error al exportar", e.getMessage());
        }
    }

    private Window ventana() {
        return tabla.getScene() == null ? null : tabla.getScene().getWindow();
    }

    private Vehiculo seleccion(String mensajeSiNoHay) {
        Vehiculo v = tabla.getSelectionModel().getSelectedItem();
        if (v == null) {
            aviso("Sin selección", mensajeSiNoHay);
        }
        return v;
    }

    private boolean contiene(String valor, String consulta) {
        return valor != null && valor.toLowerCase().contains(consulta);
    }

    private String n(String s) {
        return s == null ? "" : s;
    }

    private void aviso(String titulo, String mensaje) {
        Alert a = new Alert(Alert.AlertType.WARNING, mensaje, ButtonType.OK);
        a.setHeaderText(titulo);
        a.showAndWait();
    }

    private void info(String titulo, String mensaje) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, mensaje, ButtonType.OK);
        a.setHeaderText(titulo);
        a.showAndWait();
    }

    private void error(String titulo, String mensaje) {
        Alert a = new Alert(Alert.AlertType.ERROR,
                mensaje == null || mensaje.isBlank() ? "Error inesperado." : mensaje, ButtonType.OK);
        a.setHeaderText(titulo);
        a.showAndWait();
    }
}
