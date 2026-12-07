package com.example.biblioteca_alexj.datos.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

import com.example.biblioteca_alexj.datos.local.entidad.Libro;

import java.util.List;

@Dao
public interface LibroDao
{
    @Upsert
    void guardar(Libro libro);

    @Upsert
    void guardarTodos(List<Libro> libros);

    @Query("SELECT * FROM libros " +
            "WHERE Eliminado = 0 " +
            "ORDER BY Titulo")
    LiveData<List<Libro>> listar();

    @Query("SELECT * FROM libros " +
            "WHERE Eliminado = 0 " +
            "AND Titulo LIKE '%' || :texto || '%' " +
            "ORDER BY Titulo")
    LiveData<List<Libro>> buscar(String texto);

    @Query("SELECT * FROM libros WHERE ISBN = :isbn")
    Libro obtener(String isbn);

    @Query("UPDATE libros SET " +
            "Eliminado = 1, " +
            "SyncPendiente = 1, " +
            "ActualizadoEn = :ahora " +
            "WHERE ISBN = :isbn")
    void eliminar(String isbn, String ahora);

    @Query("SELECT * FROM libros " +
            "WHERE SyncPendiente = 1")
    List<Libro> pendientes();

    @Query("UPDATE libros SET SyncPendiente = 0 " +
            "WHERE ISBN = :isbn")
    void marcarSincronizado(String isbn);

    @Query("UPDATE libros SET PdfLocal = :ruta " +
            "WHERE ISBN = :isbn")
    void guardarRutaPdf(String isbn, String ruta);

    @Query("SELECT COUNT(*) FROM prestamos " +
            "WHERE ISBN = :isbn " +
            "AND Devolucion IS NULL " +
            "AND Eliminado = 0")
    int contarPrestamosActivos(String isbn);

    @Query("SELECT DISTINCT l.* FROM libros l " +

            "INNER JOIN prestamos p " +
            "ON p.ISBN = l.ISBN " +

            "WHERE p.ClaveUsuario = :clave " +

            "AND p.Eliminado = 0 " +

            "AND l.Eliminado = 0 " +

            "AND p.Devolucion IS NULL " +

            "AND DATE(p.Salida, '+' || :dias || ' days') " +
            ">= DATE('now', 'localtime') " +

            "AND l.Titulo LIKE '%' || :texto || '%' " +

            "ORDER BY l.Titulo")
    LiveData<List<Libro>> buscarDeUsuario(
            String clave,
            String texto,
            int dias
    );

    @Query("SELECT * FROM libros " +
            "WHERE ISBN = :isbn " +
            "AND Eliminado = 0")
    LiveData<Libro> observar(String isbn);

    @Query("SELECT e.Editorial FROM editoriales e " +
            "INNER JOIN libros l " +
            "ON l.IdEditorial = e.IdEditorial " +
            "WHERE l.ISBN = :isbn")
    LiveData<String> observarNombreEditorial(String isbn);

    @Query("SELECT * FROM libros")
    List<Libro> todos();
}