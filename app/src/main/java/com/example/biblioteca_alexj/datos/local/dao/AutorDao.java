package com.example.biblioteca_alexj.datos.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

import com.example.biblioteca_alexj.datos.local.entidad.Autor;

import java.util.List;

@Dao
public interface AutorDao
{
    @Upsert
    void guardar(Autor autor);

    @Upsert
    void guardarTodos(List<Autor> autores);

    @Query("SELECT * FROM autores WHERE Eliminado = 0 ORDER BY Nombre, Paterno")
    LiveData<List<Autor>> listar();

    @Query("SELECT * FROM autores WHERE Eliminado = 0 AND (" +
            "Nombre LIKE '%' || :texto || '%' OR " +
            "Paterno LIKE '%' || :texto || '%' OR " +
            "COALESCE(Materno, '') LIKE '%' || :texto || '%' OR " +
            "(Nombre || ' ' || Paterno || ' ' || COALESCE(Materno, '')) " +
            "LIKE '%' || :texto || '%') ORDER BY Nombre, Paterno")
    LiveData<List<Autor>> buscar(String texto);

    @Query("SELECT * FROM autores WHERE IdAutor = :id")
    Autor obtener(String id);

    @Query("UPDATE autores SET Eliminado = 1, SyncPendiente = 1, ActualizadoEn = :ahora WHERE IdAutor = :id")
    void eliminar(String id, String ahora);

    @Query("SELECT * FROM autores WHERE SyncPendiente = 1")
    List<Autor> pendientes();

    @Query("UPDATE autores SET SyncPendiente = 0 WHERE IdAutor = :id")
    void marcarSincronizado(String id);

    @Query("SELECT COUNT(*) FROM libros_autores la " +
            "INNER JOIN libros l ON l.ISBN = la.ISBN " +
            "WHERE la.IdAutor = :id AND la.Eliminado = 0 AND l.Eliminado = 0")
    int contarLibrosActivos(String id);
}