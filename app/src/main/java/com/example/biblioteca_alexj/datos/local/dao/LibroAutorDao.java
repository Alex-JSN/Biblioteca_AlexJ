package com.example.biblioteca_alexj.datos.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

import com.example.biblioteca_alexj.datos.local.entidad.Autor;
import com.example.biblioteca_alexj.datos.local.entidad.LibroAutor;

import java.util.List;

@Dao
public interface LibroAutorDao
{
    @Upsert
    void guardar(LibroAutor relacion);

    @Upsert
    void guardarTodos(List<LibroAutor> relaciones);

    // Los autores de un libro, para mostrar en pantalla
    @Query("SELECT a.* FROM autores a " +
            "INNER JOIN libros_autores la ON la.IdAutor = a.IdAutor " +
            "WHERE la.ISBN = :isbn AND la.Eliminado = 0 AND a.Eliminado = 0 " +
            "ORDER BY a.Nombre, a.Paterno")
    LiveData<List<Autor>> autoresDeLibro(String isbn);

    // Todas las relaciones del libro (incluso las eliminadas), para el formulario de edición
    @Query("SELECT * FROM libros_autores WHERE ISBN = :isbn")
    List<LibroAutor> relacionesDeLibro(String isbn);

    @Query("UPDATE libros_autores SET Eliminado = 1, SyncPendiente = 1, ActualizadoEn = :ahora WHERE ISBN = :isbn AND IdAutor = :idAutor")
    void quitar(String isbn, String idAutor, String ahora);

    @Query("SELECT * FROM libros_autores WHERE SyncPendiente = 1")
    List<LibroAutor> pendientes();

    @Query("UPDATE libros_autores SET SyncPendiente = 0 WHERE ISBN = :isbn AND IdAutor = :idAutor")
    void marcarSincronizado(String isbn, String idAutor);

    @Query("SELECT * FROM libros_autores WHERE ISBN = :isbn AND IdAutor = :idAutor")
    LibroAutor obtener(String isbn, String idAutor);
}