package com.example.biblioteca_alexj.datos.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

import com.example.biblioteca_alexj.datos.local.consulta.PrestamoDetalle;
import com.example.biblioteca_alexj.datos.local.entidad.Prestamo;

import java.util.List;

@Dao
public interface PrestamoDao {

    String CONSULTA_DETALLE =
            "SELECT p.IdPrestamo AS idPrestamo, p.Salida AS salida, p.Devolucion AS devolucion, " +
                    "p.SyncPendiente AS syncPendiente, " +
                    "p.ClaveUsuario AS claveUsuario, u.Nombre || ' ' || u.Paterno AS nombreUsuario, " +
                    "p.ISBN AS isbn, l.Titulo AS titulo " +
                    "FROM prestamos p " +
                    "INNER JOIN usuarios u ON u.ClaveUsuario = p.ClaveUsuario " +
                    "INNER JOIN libros l ON l.ISBN = p.ISBN " +
                    "WHERE p.Eliminado = 0";

    @Upsert
    void guardar(Prestamo prestamo);

    @Upsert
    void guardarTodos(List<Prestamo> prestamos);

    @Query("SELECT * FROM prestamos WHERE Eliminado = 0 ORDER BY Salida DESC")
    LiveData<List<Prestamo>> listar();

    @Query("SELECT * FROM prestamos WHERE Eliminado = 0 AND ClaveUsuario = :clave ORDER BY Salida DESC")
    LiveData<List<Prestamo>> listarPorUsuario(String clave);

    @Query(CONSULTA_DETALLE + " ORDER BY p.Salida DESC")
    LiveData<List<PrestamoDetalle>> listarDetalle();

    @Query(CONSULTA_DETALLE + " AND p.ClaveUsuario = :clave ORDER BY p.Salida DESC")
    LiveData<List<PrestamoDetalle>> listarDetallePorUsuario(String clave);

    @Query("SELECT * FROM prestamos WHERE IdPrestamo = :id")
    Prestamo obtener(String id);

    @Query("UPDATE prestamos SET Devolucion = :fecha, SyncPendiente = 1, ActualizadoEn = :ahora WHERE IdPrestamo = :id")
    void registrarDevolucion(String id, String fecha, String ahora);

    @Query("UPDATE prestamos SET Eliminado = 1, SyncPendiente = 1, ActualizadoEn = :ahora WHERE IdPrestamo = :id")
    void eliminar(String id, String ahora);

    @Query("SELECT * FROM prestamos WHERE SyncPendiente = 1")
    List<Prestamo> pendientes();

    @Query("UPDATE prestamos SET SyncPendiente = 0 WHERE IdPrestamo = :id")
    void marcarSincronizado(String id);

    // Regla de negocio: un usuario no puede tener el mismo libro dos veces sin devolver
    @Query("SELECT COUNT(*) FROM prestamos WHERE ClaveUsuario = :clave AND ISBN = :isbn AND Devolucion IS NULL AND Eliminado = 0")
    int contarActivosDeUsuarioYLibro(String clave, String isbn);

    // Fecha de salida del préstamo sin devolver de ese usuario y libro (null si no hay)
    @Query("SELECT Salida FROM prestamos WHERE ClaveUsuario = :clave AND ISBN = :isbn " +
            "AND Devolucion IS NULL AND Eliminado = 0 ORDER BY Salida DESC LIMIT 1")
    String salidaActiva(String clave, String isbn);
}