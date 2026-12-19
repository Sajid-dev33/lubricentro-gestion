package com.taller.vehiculos.model.dao;

import com.taller.vehiculos.model.Vehiculo;

import java.util.List;

/**
 * Contrato de acceso a datos de vehículos. Permite cambiar la implementación
 * (por ejemplo, de SQLite a otro motor) sin tocar la interfaz ni los controladores.
 */
public interface IVehiculoDAO {

    void guardar(Vehiculo v);

    List<Vehiculo> listar();

    void eliminar(int id);

    void eliminarTrabajo(int id);

    /**
     * Marca o desmarca un trabajo como pagado (dato interno del administrador).
     */
    void actualizarPagado(int trabajoId, boolean pagado);
}
