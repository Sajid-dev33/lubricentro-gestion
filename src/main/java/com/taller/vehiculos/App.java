package com.taller.vehiculos;

import com.taller.vehiculos.controller.AppContext;
import com.taller.vehiculos.controller.FormController;
import com.taller.vehiculos.controller.ListaController;
import com.taller.vehiculos.model.dao.Database;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.stage.Stage;

public class App extends Application {

    @Override
    public void start(Stage stage) {
        try {
            Database.init();

            FXMLLoader formLoader = new FXMLLoader(getClass().getResource("/com/taller/vehiculos/view/form_view.fxml"));
            Parent formView = formLoader.load();
            FormController formController = formLoader.getController();

            FXMLLoader listaLoader = new FXMLLoader(getClass().getResource("/com/taller/vehiculos/view/lista_view.fxml"));
            Parent listaView = listaLoader.load();
            ListaController listaController = listaLoader.getController();

            AppContext.set(formController, listaController);
            listaController.recargar();

            Tab tabForm = new Tab("Registrar vehículo", formView);
            Tab tabLista = new Tab("Vehículos guardados", listaView);
            tabForm.setClosable(false);
            tabLista.setClosable(false);

            TabPane root = new TabPane(tabForm, tabLista);
            AppContext.setNavegacion(() -> root.getSelectionModel().select(tabForm));

            Scene scene = new Scene(root, 1100, 720);
            scene.getStylesheets().add(getClass().getResource("/com/taller/vehiculos/styles.css").toExternalForm());

            stage.setTitle("Gestión de Vehículos");
            stage.setMinWidth(950);
            stage.setMinHeight(620);
            stage.setScene(scene);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            Alert alerta = new Alert(Alert.AlertType.ERROR,
                    "No se pudo iniciar la aplicación.\n\nDetalle: " + e.getMessage(), javafx.scene.control.ButtonType.OK);
            alerta.setHeaderText("Error al iniciar");
            alerta.showAndWait();
        }
    }
}
