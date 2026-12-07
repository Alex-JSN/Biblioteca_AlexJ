package com.example.biblioteca_alexj.datos.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

import com.example.biblioteca_alexj.datos.local.consulta.PrestamoDetalle;
import com.example.biblioteca_alexj.datos.local.entidad.Prestamo;

import java.util.List;

@Dao
public interface PrestamoDao
{
    String CONSULTA_DETALLE =
            "SELECT p.IdPrestamo AS idPrestamo, " +
                    "p.Salida AS salida, " +
                    "p.Devolucion AS devolucion, " +
                    "p.SyncPendiente AS syncPendiente, " +
                    "p.ClaveUsuario AS claveUsuario, " +
                    "TRIM(u.Nombre || ' ' || u.Paterno || ' ' || " +
                    "COALESCE(u.Materno, '')) AS nombreUsuario, " +
                    "p.ISBN AS isbn, " +
                    "l.Titulo AS titulo " +
                    "FROM prestamos p " +
                    "INNER JOIN usuarios u ON u.ClaveUsuario = p.ClaveUsuario " +
                    "INNER JOIN libros l ON l.ISBN = p.ISBN " +
                    "WHERE p.Eliminado = 0";

    String FILTRO_BUSQUEDA =
            " AND (" +
                    "p.ClaveUsuario LIKE '%' || :texto || '%' OR " +
                    "u.Nombre LIKE '%' || :texto || '%' OR " +
                    "u.Paterno LIKE '%' || :texto || '%' OR " +
                    "COALESCE(u.Materno, '') LIKE '%' || :texto || '%' OR " +
                    "(u.Nombre || ' ' || u.Paterno || ' ' || " +
                    "COALESCE(u.Materno, '')) LIKE '%' || :texto || '%' OR " +
                    "l.Titulo LIKE '%' || :texto || '%' OR " +
                    "p.ISBN LIKE '%' || :texto || '%'" +
                    ")";

    @Upsert
    void guardar(Prestamo prestamo);

    @Upsert
    void guardarTodos(List<Prestamo> prestamos);

    @Query("SELECT * FROM prestamos " +
            "WHERE Eliminado = 0 ORDER BY Salida DESC")
    LiveData<List<Prestamo>> listar();

    @Query("SELECT * FROM prestamos " +
            "WHERE Eliminado = 0 AND ClaveUsuario = :clave " +
            "ORDER BY Salida DESC")
    LiveData<List<Prestamo>> listarPorUsuario(String clave);

    @Query(CONSULTA_DETALLE +
            " ORDER BY p.Salida DESC")
    LiveData<List<PrestamoDetalle>> listarDetalle();

    @Query(CONSULTA_DETALLE +
            " AND p.ClaveUsuario = :clave " +
            "ORDER BY p.Salida DESC")
    LiveData<List<PrestamoDetalle>> listarDetallePorUsuario(
            String clave
    );

    @Query(CONSULTA_DETALLE +
            FILTRO_BUSQUEDA +
            " ORDER BY p.Salida DESC")
    LiveData<List<PrestamoDetalle>> buscarDetalle(
            String texto
    );

    @Query(CONSULTA_DETALLE +
            " AND p.ClaveUsuario = :clave " +
            "AND (l.Titulo LIKE '%' || :texto || '%' " +
            "OR p.ISBN LIKE '%' || :texto || '%') " +
            "ORDER BY p.Salida DESC")
    LiveData<List<PrestamoDetalle>> buscarDetallePorUsuario(
            String clave,
            String texto
    );

    @Query("SELECT * FROM prestamos " +
            "WHERE IdPrestamo = :id")
    Prestamo obtener(String id);

    @Query("SELECT * FROM prestamos " +
            "WHERE IdPrestamo = :id AND Eliminado = 0")
    LiveData<Prestamo> observar(String id);

    @Query("UPDATE prestamos SET " +
            "Devolucion = :fecha, " +
            "SyncPendiente = 1, " +
            "ActualizadoEn = :ahora " +
            "WHERE IdPrestamo = :id")
    void registrarDevolucion(
            String id,
            String fecha,
            String ahora
    );

    @Query("UPDATE prestamos SET " +
            "Eliminado = 1, " +
            "SyncPendiente = 1, " +
            "ActualizadoEn = :ahora " +
            "WHERE IdPrestamo = :id")
    void eliminar(String id, String ahora);

    @Query("SELECT * FROM prestamos " +
            "WHERE SyncPendiente = 1")
    List<Prestamo> pendientes();

    @Query("UPDATE prestamos SET SyncPendiente = 0 " +
            "WHERE IdPrestamo = :id")
    void marcarSincronizado(String id);

    @Query("SELECT COUNT(*) FROM prestamos " +
            "WHERE ClaveUsuario = :clave " +
            "AND ISBN = :isbn " +
            "AND Devolucion IS NULL " +
            "AND Eliminado = 0")
    int contarActivosDeUsuarioYLibro(
            String clave,
            String isbn
    );

    @Query("SELECT COUNT(*) FROM prestamos " +
            "WHERE ClaveUsuario = :clave " +
            "AND ISBN = :isbn " +
            "AND Devolucion IS NULL " +
            "AND Eliminado = 0 " +
            "AND IdPrestamo != :id")
    int contarActivosExcepto(
            String clave,
            String isbn,
            String id
    );

    @Query("SELECT Salida FROM prestamos " +
            "WHERE ClaveUsuario = :clave " +
            "AND ISBN = :isbn " +
            "AND Devolucion IS NULL " +
            "AND Eliminado = 0 " +
            "ORDER BY Salida DESC LIMIT 1")
    String salidaActiva(
            String clave,
            String isbn
    );
}
