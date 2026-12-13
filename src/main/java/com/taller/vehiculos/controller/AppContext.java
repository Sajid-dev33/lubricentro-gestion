package com.taller.vehiculos.controller;

public final class AppContext {

    private static FormController form;
    private static ListaController lista;
    private static Runnable navegacionFormulario;
    private static Runnable navegacionListado;

    private AppContext() {
    }

    public static void set(FormController formController, ListaController listaController) {
        form = formController;
        lista = listaController;
    }

    public static FormController getForm() {
        return form;
    }

    public static ListaController getLista() {
        return lista;
    }

    public static void setNavegacion(Runnable alFormulario, Runnable alListado) {
        navegacionFormulario = alFormulario;
        navegacionListado = alListado;
    }

    public static void irAlFormulario() {
        if (navegacionFormulario != null) {
            navegacionFormulario.run();
        }
    }

    public static void irAlListado() {
        if (navegacionListado != null) {
            navegacionListado.run();
        }
    }
}
