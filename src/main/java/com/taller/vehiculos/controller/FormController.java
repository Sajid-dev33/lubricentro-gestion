package com.taller.vehiculos.controller;

import com.taller.vehiculos.excepciones.PersistenciaException;
import com.taller.vehiculos.excepciones.ValidacionException;
import com.taller.vehiculos.model.DetalleVehiculo;
import com.taller.vehiculos.model.Trabajo;
import com.taller.vehiculos.model.Vehiculo;
import com.taller.vehiculos.model.dao.IVehiculoDAO;
import com.taller.vehiculos.model.dao.VehiculoDAO;
import com.taller.vehiculos.service.IValidadorVehiculo;
import com.taller.vehiculos.service.ValidadorVehiculo;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.control.CheckBox;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Vista 1: formulario para registrar/editar un vehículo, sus detalles adicionales
 * y los trabajos realizados. Toda regla de negocio vive en IValidadorVehiculo y
 * todo acceso a datos en IVehiculoDAO.
 */
public class FormController {

    public static final Map<String, List<String>> CAMPOS_POR_TIPO = new LinkedHashMap<>();

    static {
        CAMPOS_POR_TIPO.put("Automóvil", List.of("Puertas", "Combustible"));
        CAMPOS_POR_TIPO.put("Motocicleta", List.of("Cilindrada (cc)", "Tipo de motor"));
        CAMPOS_POR_TIPO.put("Camión", List.of("Capacidad de carga (kg)", "Ejes"));
        CAMPOS_POR_TIPO.put("Maquinaria", List.of("Horas de uso", "Operador"));
        CAMPOS_POR_TIPO.put("Otro", List.of());
    }

    private final IVehiculoDAO dao = new VehiculoDAO();
    private final IValidadorVehiculo validador = new ValidadorVehiculo();
    private final ObservableList<DetalleVehiculo> detalles = FXCollections.observableArrayList();
    private final ObservableList<Trabajo> trabajos = FXCollections.observableArrayList();
    private final Map<String, TextField> camposEspecificos = new LinkedHashMap<>();

    private int vehiculoId = 0;

    @FXML private Label lblTitulo;
    @FXML private ScrollPane scrollFormulario;
    @FXML private ComboBox<String> cmbTipo;
    @FXML private TextField txtMarca;
    @FXML private TextField txtModelo;
    @FXML private TextField txtAnio;
    @FXML private TextField txtPlaca;
    @FXML private TextField txtVin;
    @FXML private TextField txtColor;
    @FXML private TextField txtKilometraje;
    @FXML private TextField txtCliente;
    @FXML private TextField txtTelefono;
    @FXML private DatePicker dpFecha;
    @FXML private DatePicker dpProximoAceite;
    @FXML private DatePicker dpMantencion;
    @FXML private TextArea txtObservaciones;
    @FXML private GridPane gridEspecificos;
    @FXML private TextField txtClave;
    @FXML private TextField txtValor;
    @FXML private TableView<DetalleVehiculo> tablaDetalles;
    @FXML private TableColumn<DetalleVehiculo, String> colClave;
    @FXML private TableColumn<DetalleVehiculo, String> colValor;
    @FXML private DatePicker dpFechaTrabajo;
    @FXML private TextField txtDescripcionTrabajo;
    @FXML private TextField txtCostoTrabajo;
    @FXML private TableView<Trabajo> tablaTrabajos;
    @FXML private TableColumn<Trabajo, String> colTrabajoFecha;
    @FXML private TableColumn<Trabajo, String> colTrabajoDescripcion;
    @FXML private TableColumn<Trabajo, Number> colTrabajoCosto;
    @FXML private TableColumn<Trabajo, Boolean> colTrabajoPagado;
    @FXML private Label lblTotal;

    @FXML
    private void initialize() {
        cmbTipo.setItems(FXCollections.observableArrayList(CAMPOS_POR_TIPO.keySet()));
        cmbTipo.valueProperty().addListener((obs, viejo, nuevo) -> construirCamposEspecificos(nuevo));

        colClave.setCellValueFactory(new PropertyValueFactory<>("clave"));
        colValor.setCellValueFactory(new PropertyValueFactory<>("valor"));
        colTrabajoFecha.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        colTrabajoDescripcion.setCellValueFactory(new PropertyValueFactory<>("descripcion"));
        colTrabajoCosto.setCellValueFactory(new PropertyValueFactory<>("costo"));
        colTrabajoCosto.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Number item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : String.format("$%,.2f", item.doubleValue()));
            }
        });
        colTrabajoPagado.setCellValueFactory(new PropertyValueFactory<>("pagado"));
        colTrabajoPagado.setCellFactory(col -> new TableCell<>() {
            private final CheckBox casilla = new CheckBox();

            {
                casilla.setOnAction(e -> {
                    Trabajo t = getTableRow() == null ? null : getTableRow().getItem();
                    if (t != null) {
                        t.setPagado(casilla.isSelected());
                        if (t.getId() > 0) {
                            try {
                                dao.actualizarPagado(t.getId(), casilla.isSelected());
                            } catch (Exception ex) {
                                error("Error de base de datos",
                                        "No se pudo guardar el estado de pago: " + ex.getMessage());
                            }
                        }
                    }
                });
            }

            @Override
            protected void updateItem(Boolean item, boolean empty) {
                super.updateItem(item, empty);
                Trabajo t = empty ? null : getTableRow() == null ? null : getTableRow().getItem();
                setGraphic(t == null ? null : casilla);
                if (t != null) {
                    casilla.setSelected(t.isPagado());
                }
            }
        });

        tablaDetalles.setItems(detalles);
        tablaTrabajos.setItems(trabajos);
        trabajos.addListener((ListChangeListener<Trabajo>) cambio -> actualizarTotal());

        acelerarScroll();

        dpFecha.setValue(LocalDate.now());
        dpFechaTrabajo.setValue(LocalDate.now());
    }

    /**
     * Hace que la rueda del mouse desplace el formulario mucho más rápido
     * que la velocidad por defecto de JavaFX.
     */
    private void acelerarScroll() {
        scrollFormulario.addEventFilter(ScrollEvent.SCROLL, evento -> {
            if (evento.getDeltaY() == 0 || scrollFormulario.getContent() == null) {
                return;
            }
            double altoContenido = scrollFormulario.getContent().getBoundsInLocal().getHeight();
            double altoVisible = scrollFormulario.getViewportBounds().getHeight();
            double rango = altoContenido - altoVisible;
            if (rango <= 0) {
                return;
            }
            double nuevoValor = scrollFormulario.getVvalue() - evento.getDeltaY() * 3.0 / rango;
            scrollFormulario.setVvalue(Math.max(0, Math.min(1, nuevoValor)));
            evento.consume();
        });
    }

    @FXML
    private void guardar() {
        Vehiculo v = new Vehiculo();
        v.setId(vehiculoId);
        try {
            v.setTipo(cmbTipo.getValue() == null ? "" : cmbTipo.getValue().trim());
            v.setMarca(texto(txtMarca));
            v.setModelo(texto(txtModelo));
            v.setAnio(validador.parseEnteroOpcional(texto(txtAnio), "año"));
            v.setPlaca(texto(txtPlaca));
            v.setVin(texto(txtVin));
            v.setColor(texto(txtColor));
            v.setKilometraje(validador.parseEnteroOpcional(texto(txtKilometraje), "kilometraje"));
            v.setClienteNombre(texto(txtCliente));
            v.setClienteTelefono(texto(txtTelefono));
            if (dpFecha.getValue() == null) {
                throw new ValidacionException("• La fecha de ingreso es obligatoria.");
            }
            v.setFechaIngreso(dpFecha.getValue().toString());
            v.setProximoAceite(dpProximoAceite.getValue() == null ? "" : dpProximoAceite.getValue().toString());
            v.setFechaMantencion(dpMantencion.getValue() == null ? "" : dpMantencion.getValue().toString());
            v.setObservaciones(texto(txtObservaciones));

            for (Map.Entry<String, TextField> e : camposEspecificos.entrySet()) {
                String valor = texto(e.getValue());
                if (!valor.isEmpty()) {
                    v.getDetalles().add(new DetalleVehiculo(0, e.getKey(), valor));
                }
            }
            v.getDetalles().addAll(detalles);
            v.getTrabajos().addAll(trabajos);

            validador.validarVehiculo(v);
            dao.guardar(v);
            AppContext.getLista().recargar();
            boolean eraEdicion = vehiculoId > 0;
            limpiar();
            AppContext.irAlListado();
            info("Vehículo guardado", eraEdicion
                    ? "Los cambios se guardaron correctamente."
                    : "El vehículo se registró correctamente. Ya aparece en la lista de vehículos guardados.");
        } catch (ValidacionException e) {
            error("No se pudo guardar el vehículo", e.getMessage());
        } catch (PersistenciaException e) {
            error("Error de base de datos", e.getMessage());
        } catch (Exception e) {
            error("Error inesperado", e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }

    @FXML
    private void limpiar() {
        vehiculoId = 0;
        cmbTipo.setValue(null);
        construirCamposEspecificos(null);
        txtMarca.clear();
        txtModelo.clear();
        txtAnio.clear();
        txtPlaca.clear();
        txtVin.clear();
        txtColor.clear();
        txtKilometraje.clear();
        txtCliente.clear();
        txtTelefono.clear();
        txtObservaciones.clear();
        txtClave.clear();
        txtValor.clear();
        txtDescripcionTrabajo.clear();
        txtCostoTrabajo.clear();
        detalles.clear();
        trabajos.clear();
        dpFecha.setValue(LocalDate.now());
        dpProximoAceite.setValue(null);
        dpMantencion.setValue(null);
        dpFechaTrabajo.setValue(LocalDate.now());
        lblTitulo.setText("Registrar nuevo vehículo");
    }

    @FXML
    private void agregarDetalle() {
        try {
            String clave = texto(txtClave);
            String valor = texto(txtValor);
            validador.validarDetalle(clave, valor);
            detalles.add(new DetalleVehiculo(0, clave, valor));
            txtClave.clear();
            txtValor.clear();
        } catch (ValidacionException e) {
            error("Detalle no agregado", e.getMessage());
        }
    }

    @FXML
    private void quitarDetalle() {
        DetalleVehiculo seleccionado = tablaDetalles.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            error("Sin selección", "Seleccione un detalle de la tabla para eliminarlo.");
            return;
        }
        detalles.remove(seleccionado);
    }

    @FXML
    private void agregarTrabajo() {
        try {
            String descripcion = texto(txtDescripcionTrabajo);
            if (descripcion.isEmpty()) {
                throw new ValidacionException("Escriba la descripción del trabajo realizado.");
            }
            double costo = validador.parseCostoOpcional(texto(txtCostoTrabajo));
            LocalDate fecha = dpFechaTrabajo.getValue() == null ? LocalDate.now() : dpFechaTrabajo.getValue();
            trabajos.add(new Trabajo(0, fecha.toString(), descripcion, costo));
            txtDescripcionTrabajo.clear();
            txtCostoTrabajo.clear();
            dpFechaTrabajo.setValue(LocalDate.now());
        } catch (ValidacionException e) {
            error("Trabajo no agregado", e.getMessage());
        }
    }

    @FXML
    private void quitarTrabajo() {
        Trabajo seleccionado = tablaTrabajos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            error("Sin selección", "Seleccione un trabajo de la tabla para eliminarlo.");
            return;
        }
        if (vehiculoId > 0 && seleccionado.getId() > 0) {
            try {
                dao.eliminarTrabajo(seleccionado.getId());
            } catch (PersistenciaException e) {
                error("Error de base de datos", e.getMessage());
                return;
            }
        }
        trabajos.remove(seleccionado);
    }

    public void cargarVehiculo(Vehiculo v) {
        limpiar();
        vehiculoId = v.getId();
        cmbTipo.setValue(v.getTipo());
        txtMarca.setText(n(v.getMarca()));
        txtModelo.setText(n(v.getModelo()));
        txtAnio.setText(v.getAnio() == null ? "" : String.valueOf(v.getAnio()));
        txtPlaca.setText(n(v.getPlaca()));
        txtVin.setText(n(v.getVin()));
        txtColor.setText(n(v.getColor()));
        txtKilometraje.setText(v.getKilometraje() == null ? "" : String.valueOf(v.getKilometraje()));
        txtCliente.setText(n(v.getClienteNombre()));
        txtTelefono.setText(n(v.getClienteTelefono()));
        dpFecha.setValue(parsearFecha(v.getFechaIngreso()));
        dpProximoAceite.setValue(parsearFecha(v.getProximoAceite()));
        dpMantencion.setValue(parsearFecha(v.getFechaMantencion()));
        txtObservaciones.setText(n(v.getObservaciones()));

        for (Map.Entry<String, TextField> e : camposEspecificos.entrySet()) {
            for (DetalleVehiculo d : v.getDetalles()) {
                if (e.getKey().equalsIgnoreCase(d.getClave())) {
                    e.getValue().setText(n(d.getValor()));
                    break;
                }
            }
        }
        for (DetalleVehiculo d : v.getDetalles()) {
            boolean especifico = camposEspecificos.keySet().stream().anyMatch(k -> k.equalsIgnoreCase(d.getClave()));
            if (!especifico) {
                detalles.add(new DetalleVehiculo(0, d.getClave(), d.getValor()));
            }
        }
        for (Trabajo t : v.getTrabajos()) {
            trabajos.add(new Trabajo(t.getId(), t.getFecha(), t.getDescripcion(), t.getCosto(), t.isPagado()));
        }
        lblTitulo.setText("Editando vehículo #" + v.getId());
    }

    private void construirCamposEspecificos(String tipo) {
        gridEspecificos.getChildren().clear();
        camposEspecificos.clear();
        List<String> claves = tipo == null ? List.of() : CAMPOS_POR_TIPO.getOrDefault(tipo, List.of());
        if (claves.isEmpty()) {
            Label aviso = new Label(tipo == null
                    ? "Seleccione un tipo de vehículo para ver sus campos específicos."
                    : "Este tipo de vehículo no tiene campos específicos adicionales.");
            aviso.getStyleClass().add("texto-tenue");
            gridEspecificos.add(aviso, 0, 0);
            return;
        }
        int fila = 0;
        for (String clave : claves) {
            TextField campo = new TextField();
            campo.setPromptText(clave);
            campo.setMaxWidth(Double.MAX_VALUE);
            camposEspecificos.put(clave, campo);
            Label etiqueta = new Label(clave);
            etiqueta.getStyleClass().add("label-form");
            gridEspecificos.add(etiqueta, 0, fila);
            gridEspecificos.add(campo, 1, fila);
            fila++;
        }
    }

    private void actualizarTotal() {
        double total = 0;
        for (Trabajo t : trabajos) {
            total += t.getCosto();
        }
        lblTotal.setText(String.format("Total de trabajos: $%,.2f", total));
    }

    private String texto(TextInputControl campo) {
        return campo.getText() == null ? "" : campo.getText().trim();
    }

    private LocalDate parsearFecha(String s) {
        try {
            return LocalDate.parse(s);
        } catch (Exception e) {
            return LocalDate.now();
        }
    }

    private String n(String s) {
        return s == null ? "" : s;
    }

    private void error(String titulo, String mensaje) {
        Alert a = new Alert(Alert.AlertType.ERROR,
                mensaje == null || mensaje.isBlank() ? "Error inesperado." : mensaje, ButtonType.OK);
        a.setHeaderText(titulo);
        a.showAndWait();
    }

    private void info(String titulo, String mensaje) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, mensaje, ButtonType.OK);
        a.setHeaderText(titulo);
        a.showAndWait();
    }
}
