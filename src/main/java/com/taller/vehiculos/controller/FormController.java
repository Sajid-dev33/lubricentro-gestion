package com.taller.vehiculos.controller;

import com.taller.vehiculos.model.DetalleVehiculo;
import com.taller.vehiculos.model.Trabajo;
import com.taller.vehiculos.model.Vehiculo;
import com.taller.vehiculos.model.dao.VehiculoDAO;
import javafx.collections.FXCollections;
import javafx.collections.ListChangeListener;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.GridPane;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Vista 1: formulario para registrar/editar un vehículo, sus detalles adicionales
 * y los trabajos realizados.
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

    private final VehiculoDAO dao = new VehiculoDAO();
    private final ObservableList<DetalleVehiculo> detalles = FXCollections.observableArrayList();
    private final ObservableList<Trabajo> trabajos = FXCollections.observableArrayList();
    private final Map<String, TextField> camposEspecificos = new LinkedHashMap<>();

    private int vehiculoId = 0;

    @FXML private Label lblTitulo;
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

        tablaDetalles.setItems(detalles);
        tablaTrabajos.setItems(trabajos);
        trabajos.addListener((ListChangeListener<Trabajo>) cambio -> actualizarTotal());

        dpFecha.setValue(LocalDate.now());
        dpFechaTrabajo.setValue(LocalDate.now());
    }

    @FXML
    private void guardar() {
        StringBuilder errores = new StringBuilder();
        String tipo = cmbTipo.getValue();
        String marca = texto(txtMarca);
        if (tipo == null || tipo.isBlank()) {
            errores.append("• Seleccione el tipo de vehículo.\n");
        }
        if (marca.isEmpty()) {
            errores.append("• La marca es obligatoria.\n");
        }
        Integer anio = entero(txtAnio, "año", errores);
        Integer kilometraje = entero(txtKilometraje, "kilometraje", errores);
        if (dpFecha.getValue() == null) {
            errores.append("• La fecha de ingreso es obligatoria.\n");
        }
        if (!errores.isEmpty()) {
            error("Datos incompletos", errores.toString());
            return;
        }

        try {
            Vehiculo v = new Vehiculo();
            v.setId(vehiculoId);
            v.setTipo(tipo.trim());
            v.setMarca(marca);
            v.setModelo(texto(txtModelo));
            v.setAnio(anio);
            v.setPlaca(texto(txtPlaca));
            v.setVin(texto(txtVin));
            v.setColor(texto(txtColor));
            v.setKilometraje(kilometraje);
            v.setClienteNombre(texto(txtCliente));
            v.setClienteTelefono(texto(txtTelefono));
            v.setFechaIngreso(dpFecha.getValue().toString());
            v.setObservaciones(texto(txtObservaciones));

            for (Map.Entry<String, TextField> e : camposEspecificos.entrySet()) {
                String valor = texto(e.getValue());
                if (!valor.isEmpty()) {
                    v.getDetalles().add(new DetalleVehiculo(0, e.getKey(), valor));
                }
            }
            v.getDetalles().addAll(detalles);
            v.getTrabajos().addAll(trabajos);

            dao.guardar(v);
            AppContext.getLista().recargar();
            boolean eraEdicion = vehiculoId > 0;
            info("Vehículo guardado", eraEdicion
                    ? "Los cambios se guardaron correctamente."
                    : "El vehículo se registró correctamente.");
            limpiar();
        } catch (Exception e) {
            error("Error al guardar", e.getMessage() == null ? e.toString() : e.getMessage());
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
        dpFechaTrabajo.setValue(LocalDate.now());
        lblTitulo.setText("Registrar nuevo vehículo");
    }

    @FXML
    private void agregarDetalle() {
        String clave = texto(txtClave);
        String valor = texto(txtValor);
        if (clave.isEmpty()) {
            error("Dato faltante", "Escriba el nombre del detalle (por ejemplo: Llantas).");
            return;
        }
        detalles.add(new DetalleVehiculo(0, clave, valor));
        txtClave.clear();
        txtValor.clear();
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
        String descripcion = texto(txtDescripcionTrabajo);
        if (descripcion.isEmpty()) {
            error("Dato faltante", "Escriba la descripción del trabajo realizado.");
            return;
        }
        double costo = 0;
        String costoTexto = texto(txtCostoTrabajo);
        if (!costoTexto.isEmpty()) {
            try {
                costo = Double.parseDouble(costoTexto.replace(",", "."));
            } catch (NumberFormatException e) {
                error("Dato inválido", "El costo debe ser un número, por ejemplo 150 o 150.50.");
                return;
            }
        }
        LocalDate fecha = dpFechaTrabajo.getValue();
        trabajos.add(new Trabajo(0, fecha == null ? LocalDate.now().toString() : fecha.toString(), descripcion, costo));
        txtDescripcionTrabajo.clear();
        txtCostoTrabajo.clear();
        dpFechaTrabajo.setValue(LocalDate.now());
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
            } catch (Exception e) {
                error("Error al eliminar", e.getMessage() == null ? e.toString() : e.getMessage());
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
            trabajos.add(new Trabajo(t.getId(), t.getFecha(), t.getDescripcion(), t.getCosto()));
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

    private Integer entero(TextField campo, String nombre, StringBuilder errores) {
        String t = texto(campo);
        if (t.isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(t);
        } catch (NumberFormatException e) {
            errores.append("• El ").append(nombre).append(" debe ser un número entero.\n");
            return null;
        }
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
        Alert a = new Alert(Alert.AlertType.ERROR, mensaje == null || mensaje.isBlank() ? "Error inesperado." : mensaje, ButtonType.OK);
        a.setHeaderText(titulo);
        a.showAndWait();
    }

    private void info(String titulo, String mensaje) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, mensaje, ButtonType.OK);
        a.setHeaderText(titulo);
        a.showAndWait();
    }
}
