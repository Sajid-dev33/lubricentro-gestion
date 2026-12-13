package com.taller.vehiculos.controller;

public final class AppContext {

    private static FormController form;
    private static ListaController lista;
    private static Runnable navegacionFormulario;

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

    public static void setNavegacion(Runnable navegacion) {
        navegacionFormulario = navegacion;
    }

    public static void irAlFormulario() {
        if (navegacionFormulario != null) {
            navegacionFormulario.run();
        }
    }
}
