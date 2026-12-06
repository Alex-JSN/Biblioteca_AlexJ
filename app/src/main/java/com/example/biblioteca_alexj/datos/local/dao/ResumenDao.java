package com.example.biblioteca_alexj.datos.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;

@Dao
public interface ResumenDao {

    @Query("SELECT COUNT(*) FROM libros WHERE Eliminado = 0")
    LiveData<Integer> contarLibros();

    @Query("SELECT COUNT(*) FROM autores WHERE Eliminado = 0")
    LiveData<Integer> contarAutores();

    @Query("SELECT COUNT(*) FROM editoriales WHERE Eliminado = 0")
    LiveData<Integer> contarEditoriales();

    @Query("SELECT COUNT(*) FROM usuarios WHERE Eliminado = 0")
    LiveData<Integer> contarUsuarios();

    // Solo los préstamos en curso. Para contar TODOS, quita "AND Devolucion IS NULL"
    @Query("SELECT COUNT(*) FROM prestamos WHERE Eliminado = 0 AND Devolucion IS NULL")
    LiveData<Integer> contarPrestamosSinDevolver();
}