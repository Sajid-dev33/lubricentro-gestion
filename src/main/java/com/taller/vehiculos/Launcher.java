package com.taller.vehiculos;

import javafx.application.Application;

/**
 * Punto de entrada usado por el JAR empaquetado (fat jar / jpackage).
 * Evita el problema de iniciar JavaFX desde un classloader distinto al del sistema.
 */
public class Launcher {

    public static void main(String[] args) {
        Application.launch(App.class, args);
    }
}
