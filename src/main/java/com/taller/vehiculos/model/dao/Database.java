package com.taller.vehiculos.model.dao;

import com.taller.vehiculos.excepciones.PersistenciaException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;

/**
 * Conexión SQLite local. La base de datos se crea automáticamente la primera vez
 * que se abre el programa, en la carpeta de datos del usuario (no requiere servidor).
 */
public final class Database {

    private static Connection connection;

    private Database() {
    }

    private static Path carpetaDatos() {
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            String appData = System.getenv("APPDATA");
            if (appData != null && !appData.isBlank()) {
                return Paths.get(appData, "GestionVehiculos");
            }
        }
        return Paths.get(System.getProperty("user.home"), ".gestion-vehiculos");
    }

    public static String dbPath() {
        return carpetaDatos().resolve("gestion.db").toString();
    }

    public static synchronized Connection get() {
        try {
            if (connection == null || connection.isClosed()) {
                Files.createDirectories(carpetaDatos());
                connection = DriverManager.getConnection("jdbc:sqlite:" + dbPath());
                try (Statement st = connection.createStatement()) {
                    st.execute("PRAGMA foreign_keys = ON");
                }
            }
            return connection;
        } catch (Exception e) {
            throw new PersistenciaException("No se pudo abrir la base de datos: " + e.getMessage(), e);
        }
    }

    public static synchronized void init() {
        String[] sentencias = {
            "CREATE TABLE IF NOT EXISTS vehiculo ("
                + " id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " tipo TEXT NOT NULL,"
                + " marca TEXT NOT NULL,"
                + " modelo TEXT,"
                + " anio INTEGER,"
                + " placa TEXT,"
                + " vin TEXT,"
                + " color TEXT,"
                + " kilometraje INTEGER,"
                + " cliente_nombre TEXT,"
                + " cliente_telefono TEXT,"
                + " fecha_ingreso TEXT NOT NULL,"
                + " observaciones TEXT)",
            "CREATE TABLE IF NOT EXISTS vehiculo_detalle ("
                + " id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " vehiculo_id INTEGER NOT NULL,"
                + " clave TEXT NOT NULL,"
                + " valor TEXT,"
                + " FOREIGN KEY (vehiculo_id) REFERENCES vehiculo(id) ON DELETE CASCADE)",
            "CREATE TABLE IF NOT EXISTS trabajo ("
                + " id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + " vehiculo_id INTEGER NOT NULL,"
                + " descripcion TEXT NOT NULL,"
                + " costo REAL NOT NULL DEFAULT 0,"
                + " fecha TEXT NOT NULL,"
                + " pagado INTEGER NOT NULL DEFAULT 0,"
                + " FOREIGN KEY (vehiculo_id) REFERENCES vehiculo(id) ON DELETE CASCADE)"
        };
        try (Statement st = get().createStatement()) {
            for (String sql : sentencias) {
                st.execute(sql);
            }
            migrar(st);
        } catch (Exception e) {
            throw new PersistenciaException("No se pudo preparar la base de datos: " + e.getMessage(), e);
        }
    }

    /**
     * Migraciones para bases de datos creadas con versiones anteriores:
     * agrega columnas nuevas sin perder los datos ya guardados.
     */
    private static void migrar(Statement st) {
        String[][] migraciones = {
            {"vehiculo", "proximo_aceite", "TEXT"},
            {"vehiculo", "fecha_mantencion", "TEXT"},
            {"trabajo", "pagado", "INTEGER NOT NULL DEFAULT 0"}
        };
        for (String[] m : migraciones) {
            try {
                st.execute("ALTER TABLE " + m[0] + " ADD COLUMN " + m[1] + " " + m[2]);
            } catch (Exception yaExiste) {
                // la columna ya existe en esta base de datos: nada que hacer
            }
        }
    }
}
