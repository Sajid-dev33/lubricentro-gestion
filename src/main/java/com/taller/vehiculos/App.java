package com.taller.vehiculos;

import com.taller.vehiculos.controller.AppContext;
import com.taller.vehiculos.controller.FormController;
import com.taller.vehiculos.controller.ListaController;
import com.taller.vehiculos.excepciones.PersistenciaException;
import com.taller.vehiculos.model.dao.Database;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Pos;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class App extends Application {

    private Parent formView;
    private Parent listaView;
    private Button btnNavForm;
    private Button btnNavLista;

    @Override
    public void start(Stage stage) {
        try {
            Database.init();

            FXMLLoader formLoader = new FXMLLoader(getClass().getResource("/com/taller/vehiculos/view/form_view.fxml"));
            formView = formLoader.load();
            FormController formController = formLoader.getController();

            FXMLLoader listaLoader = new FXMLLoader(getClass().getResource("/com/taller/vehiculos/view/lista_view.fxml"));
            listaView = listaLoader.load();
            ListaController listaController = listaLoader.getController();

            AppContext.set(formController, listaController);
            listaController.recargar();

            BorderPane root = new BorderPane();
            root.setLeft(construirSidebar());
            root.setCenter(construirCentro());

            btnNavForm.setOnAction(e -> cambiarVista(true));
            btnNavLista.setOnAction(e -> cambiarVista(false));
            AppContext.setNavegacion(
                    () -> cambiarVista(true),
                    () -> cambiarVista(false));
            cambiarVista(true);

            Scene scene = new Scene(root, 1150, 760);
            scene.getStylesheets().add(getClass().getResource("/com/taller/vehiculos/styles.css").toExternalForm());

            stage.setTitle("Gestión de Vehículos");
            stage.setMinWidth(1000);
            stage.setMinHeight(640);
            stage.setScene(scene);
            stage.show();
        } catch (PersistenciaException e) {
            errorFatal("Problema con la base de datos", e.getMessage());
        } catch (Exception e) {
            errorFatal("Error al iniciar la aplicación", e.getMessage() == null ? e.toString() : e.getMessage());
        }
    }

    private VBox construirSidebar() {
        Label marca = new Label("Gestión de\nVehículos");
        marca.getStyleClass().add("marca");

        VBox contenido = new VBox(10);
        contenido.getChildren().addAll(marca);

        java.net.URL logoUrl = getClass().getResource("/com/taller/vehiculos/imagenes/logo.png");
        if (logoUrl != null) {
            ImageView logo = new ImageView(new Image(logoUrl.toExternalForm(), 170, 100, true, true));
            logo.setPreserveRatio(true);
            contenido.getChildren().add(0, logo);
        }

        Label subtitulo = new Label("Registro y control de trabajos");
        subtitulo.getStyleClass().add("marca-sub");
        subtitulo.setWrapText(true);

        btnNavForm = new Button("Registrar vehículo");
        btnNavForm.getStyleClass().add("nav-boton");
        btnNavForm.setMaxWidth(Double.MAX_VALUE);
        btnNavForm.setAlignment(Pos.CENTER_LEFT);

        btnNavLista = new Button("Vehículos guardados");
        btnNavLista.getStyleClass().add("nav-boton");
        btnNavLista.setMaxWidth(Double.MAX_VALUE);
        btnNavLista.setAlignment(Pos.CENTER_LEFT);

        Region espaciador = new Region();
        VBox.setVgrow(espaciador, Priority.ALWAYS);

        Label pie = new Label("v1.1\nLos datos se guardan en este equipo.");
        pie.getStyleClass().add("marca-sub");
        pie.setWrapText(true);

        contenido.getChildren().addAll(subtitulo, btnNavForm, btnNavLista, espaciador, pie);

        VBox sidebar = new VBox();
        sidebar.getStyleClass().add("sidebar");
        sidebar.getChildren().add(contenido);
        return sidebar;
    }

    private StackPane construirCentro() {
        listaView.setVisible(false);
        listaView.setManaged(false);
        return new StackPane(formView, listaView);
    }

    private void cambiarVista(boolean mostrarFormulario) {
        formView.setVisible(mostrarFormulario);
        formView.setManaged(mostrarFormulario);
        listaView.setVisible(!mostrarFormulario);
        listaView.setManaged(!mostrarFormulario);
        btnNavForm.getStyleClass().remove("activo");
        btnNavLista.getStyleClass().remove("activo");
        (mostrarFormulario ? btnNavForm : btnNavLista).getStyleClass().add("activo");
    }

    private void errorFatal(String titulo, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.ERROR,
                mensaje + "\n\nSi el problema continúa, avisa a quien instaló el programa.", ButtonType.OK);
        alerta.setHeaderText(titulo);
        alerta.showAndWait();
    }
}
