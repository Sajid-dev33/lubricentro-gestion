package com.taller.vehiculos.model.dao;

import com.taller.vehiculos.excepciones.PersistenciaException;
import com.taller.vehiculos.model.DetalleVehiculo;
import com.taller.vehiculos.model.Trabajo;
import com.taller.vehiculos.model.Vehiculo;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

public class VehiculoDAO implements IVehiculoDAO {

    public void guardar(Vehiculo v) {
        Connection con = Database.get();
        try {
            con.setAutoCommit(false);
            if (v.getId() > 0) {
                try (PreparedStatement ps = con.prepareStatement(
                        "UPDATE vehiculo SET tipo=?, marca=?, modelo=?, anio=?, placa=?, vin=?, color=?, kilometraje=?, "
                            + "cliente_nombre=?, cliente_telefono=?, fecha_ingreso=?, proximo_aceite=?, fecha_mantencion=?, "
                            + "observaciones=? WHERE id=?")) {
                    llenar(ps, v);
                    ps.setInt(15, v.getId());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = con.prepareStatement("DELETE FROM vehiculo_detalle WHERE vehiculo_id=?")) {
                    ps.setInt(1, v.getId());
                    ps.executeUpdate();
                }
            } else {
                try (PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO vehiculo (tipo, marca, modelo, anio, placa, vin, color, kilometraje, cliente_nombre, "
                            + "cliente_telefono, fecha_ingreso, proximo_aceite, fecha_mantencion, observaciones) "
                            + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    llenar(ps, v);
                    ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) {
                        if (rs.next()) {
                            v.setId(rs.getInt(1));
                        }
                    }
                }
            }
            try (PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO vehiculo_detalle (vehiculo_id, clave, valor) VALUES (?,?,?)")) {
                for (DetalleVehiculo d : v.getDetalles()) {
                    ps.setInt(1, v.getId());
                    ps.setString(2, d.getClave());
                    ps.setString(3, d.getValor());
                    ps.addBatch();
                }
                ps.executeBatch();
            }
            try (PreparedStatement psNuevo = con.prepareStatement(
                        "INSERT INTO trabajo (vehiculo_id, descripcion, costo, fecha, pagado) VALUES (?,?,?,?,?)");
                 PreparedStatement psPagado = con.prepareStatement(
                        "UPDATE trabajo SET pagado=? WHERE id=?")) {
                for (Trabajo t : v.getTrabajos()) {
                    if (t.getId() > 0) {
                        // trabajo ya guardado: solo sincronizamos el estado de pago
                        psPagado.setInt(1, t.isPagado() ? 1 : 0);
                        psPagado.setInt(2, t.getId());
                        psPagado.addBatch();
                        continue;
                    }
                    psNuevo.setInt(1, v.getId());
                    psNuevo.setString(2, t.getDescripcion());
                    psNuevo.setDouble(3, t.getCosto());
                    psNuevo.setString(4, t.getFecha());
                    psNuevo.setInt(5, t.isPagado() ? 1 : 0);
                    psNuevo.addBatch();
                }
                psNuevo.executeBatch();
                psPagado.executeBatch();
            }
            con.commit();
        } catch (SQLException e) {
            try {
                con.rollback();
            } catch (SQLException ignore) {
                // se ignora: ya se va a informar el error principal
            }
            throw new PersistenciaException("Error al guardar el vehículo: " + e.getMessage(), e);
        } finally {
            try {
                con.setAutoCommit(true);
            } catch (SQLException ignore) {
                // se ignora
            }
        }
    }

    public List<Vehiculo> listar() {
        List<Vehiculo> lista = new ArrayList<>();
        try (Statement st = Database.get().createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM vehiculo ORDER BY id DESC")) {
            while (rs.next()) {
                Vehiculo v = new Vehiculo();
                v.setId(rs.getInt("id"));
                v.setTipo(rs.getString("tipo"));
                v.setMarca(rs.getString("marca"));
                v.setModelo(rs.getString("modelo"));
                int anio = rs.getInt("anio");
                v.setAnio(rs.wasNull() ? null : anio);
                v.setPlaca(rs.getString("placa"));
                v.setVin(rs.getString("vin"));
                v.setColor(rs.getString("color"));
                int km = rs.getInt("kilometraje");
                v.setKilometraje(rs.wasNull() ? null : km);
                v.setClienteNombre(rs.getString("cliente_nombre"));
                v.setClienteTelefono(rs.getString("cliente_telefono"));
                v.setFechaIngreso(rs.getString("fecha_ingreso"));
                v.setProximoAceite(rs.getString("proximo_aceite"));
                v.setFechaMantencion(rs.getString("fecha_mantencion"));
                v.setObservaciones(rs.getString("observaciones"));
                cargarDetalles(v);
                cargarTrabajos(v);
                lista.add(v);
            }
            return lista;
        } catch (SQLException e) {
            throw new PersistenciaException("Error al leer los vehículos: " + e.getMessage(), e);
        }
    }

    public void eliminar(int id) {
        Connection con = Database.get();
        try {
            con.setAutoCommit(false);
            try (Statement st = con.createStatement()) {
                st.execute("PRAGMA defer_foreign_keys = ON");
            }
            try (PreparedStatement ps = con.prepareStatement("DELETE FROM vehiculo WHERE id=?")) {
                ps.setInt(1, id);
                ps.executeUpdate();
            }
            reordenarIds(con);
            con.commit();
        } catch (SQLException e) {
            try {
                con.rollback();
            } catch (SQLException ignore) {
                // se ignora: ya se informa el error principal
            }
            throw new PersistenciaException("Error al eliminar el vehículo: " + e.getMessage(), e);
        } finally {
            try {
                con.setAutoCommit(true);
            } catch (SQLException ignore) {
                // se ignora
            }
        }
    }

    /**
     * Renúmero los vehículos de forma consecutiva (1, 2, 3, ...) después de eliminar,
     * actualizando también detalles y trabajos para que las referencias sigan siendo correctas.
     * Si la tabla queda vacía, el próximo vehículo vuelve a ser el ID 1.
     */
    private void reordenarIds(Connection con) throws SQLException {
        final int desfase = 1_000_000;
        try (Statement st = con.createStatement()) {
            st.executeUpdate("UPDATE vehiculo SET id = id + " + desfase);
            st.executeUpdate("UPDATE vehiculo_detalle SET vehiculo_id = vehiculo_id + " + desfase);
            st.executeUpdate("UPDATE trabajo SET vehiculo_id = vehiculo_id + " + desfase);
        }
        List<Integer> idsActuales = new ArrayList<>();
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT id FROM vehiculo ORDER BY id")) {
            while (rs.next()) {
                idsActuales.add(rs.getInt(1));
            }
        }
        int nuevoId = 1;
        try (PreparedStatement psVehiculo = con.prepareStatement("UPDATE vehiculo SET id=? WHERE id=?");
             PreparedStatement psDetalle = con.prepareStatement("UPDATE vehiculo_detalle SET vehiculo_id=? WHERE vehiculo_id=?");
             PreparedStatement psTrabajo = con.prepareStatement("UPDATE trabajo SET vehiculo_id=? WHERE vehiculo_id=?")) {
            for (Integer idViejo : idsActuales) {
                psVehiculo.setInt(1, nuevoId);
                psVehiculo.setInt(2, idViejo);
                psVehiculo.executeUpdate();
                psDetalle.setInt(1, nuevoId);
                psDetalle.setInt(2, idViejo);
                psDetalle.executeUpdate();
                psTrabajo.setInt(1, nuevoId);
                psTrabajo.setInt(2, idViejo);
                psTrabajo.executeUpdate();
                nuevoId++;
            }
        }
        try (Statement st = con.createStatement()) {
            st.executeUpdate("UPDATE sqlite_sequence SET seq=" + idsActuales.size() + " WHERE name='vehiculo'");
        } catch (SQLException ignore) {
            // sqlite_sequence puede no existir; el contador se ajusta solo
        }
    }

    public void eliminarTrabajo(int id) {
        try (PreparedStatement ps = Database.get().prepareStatement("DELETE FROM trabajo WHERE id=?")) {
            ps.setInt(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al eliminar el trabajo: " + e.getMessage(), e);
        }
    }

    public void actualizarPagado(int trabajoId, boolean pagado) {
        try (PreparedStatement ps = Database.get().prepareStatement("UPDATE trabajo SET pagado=? WHERE id=?")) {
            ps.setInt(1, pagado ? 1 : 0);
            ps.setInt(2, trabajoId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new PersistenciaException("Error al actualizar el estado de pago: " + e.getMessage(), e);
        }
    }

    private void cargarDetalles(Vehiculo v) throws SQLException {
        try (PreparedStatement ps = Database.get().prepareStatement(
                "SELECT id, clave, valor FROM vehiculo_detalle WHERE vehiculo_id=? ORDER BY id")) {
            ps.setInt(1, v.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    v.getDetalles().add(new DetalleVehiculo(rs.getInt(1), rs.getString(2), rs.getString(3)));
                }
            }
        }
    }

    private void cargarTrabajos(Vehiculo v) throws SQLException {
        try (PreparedStatement ps = Database.get().prepareStatement(
                "SELECT id, fecha, descripcion, costo, pagado FROM trabajo WHERE vehiculo_id=? ORDER BY id")) {
            ps.setInt(1, v.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    v.getTrabajos().add(new Trabajo(rs.getInt(1), rs.getString(2), rs.getString(3),
                            rs.getDouble(4), rs.getInt(5) != 0));
                }
            }
        }
    }

    private void llenar(PreparedStatement ps, Vehiculo v) throws SQLException {
        ps.setString(1, v.getTipo());
        ps.setString(2, v.getMarca());
        ps.setString(3, v.getModelo());
        if (v.getAnio() == null) {
            ps.setNull(4, Types.INTEGER);
        } else {
            ps.setInt(4, v.getAnio());
        }
        ps.setString(5, v.getPlaca());
        ps.setString(6, v.getVin());
        ps.setString(7, v.getColor());
        if (v.getKilometraje() == null) {
            ps.setNull(8, Types.INTEGER);
        } else {
            ps.setInt(8, v.getKilometraje());
        }
        ps.setString(9, v.getClienteNombre());
        ps.setString(10, v.getClienteTelefono());
        ps.setString(11, v.getFechaIngreso());
        ps.setString(12, v.getProximoAceite());
        ps.setString(13, v.getFechaMantencion());
        ps.setString(14, v.getObservaciones());
    }
}
