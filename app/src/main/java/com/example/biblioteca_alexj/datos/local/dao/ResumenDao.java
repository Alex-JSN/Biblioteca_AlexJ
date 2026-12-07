package com.example.biblioteca_alexj.datos.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;

@Dao
public interface ResumenDao
{
    @Query("SELECT COUNT(*) FROM libros " +
            "WHERE Eliminado = 0")
    LiveData<Integer> contarLibros();

    @Query("SELECT COUNT(*) FROM autores " +
            "WHERE Eliminado = 0")
    LiveData<Integer> contarAutores();

    @Query("SELECT COUNT(*) FROM editoriales " +
            "WHERE Eliminado = 0")
    LiveData<Integer> contarEditoriales();

    @Query("SELECT COUNT(*) FROM usuarios " +
            "WHERE Eliminado = 0")
    LiveData<Integer> contarUsuarios();

    @Query("SELECT COUNT(*) FROM prestamos " +
            "WHERE Eliminado = 0 " +
            "AND Devolucion IS NULL")
    LiveData<Integer> contarPrestamosSinDevolver();

    @Query("SELECT COUNT(DISTINCT l.ISBN) " +
            "FROM libros l " +
            "INNER JOIN prestamos p " +
            "ON p.ISBN = l.ISBN " +
            "WHERE p.ClaveUsuario = :clave " +
            "AND l.Eliminado = 0 " +
            "AND p.Eliminado = 0 " +
            "AND p.Devolucion IS NULL " +
            "AND DATE(p.Salida, '+' || :dias || ' days') " +
            ">= DATE('now', 'localtime')")
    LiveData<Integer> contarLibrosDeUsuario(
            String clave,
            int dias
    );

    @Query("SELECT COUNT(*) FROM prestamos p " +
            "INNER JOIN libros l " +
            "ON l.ISBN = p.ISBN " +
            "WHERE p.ClaveUsuario = :clave " +
            "AND p.Eliminado = 0 " +
            "AND l.Eliminado = 0 " +
            "AND p.Devolucion IS NULL " +
            "AND DATE(p.Salida, '+' || :dias || ' days') " +
            ">= DATE('now', 'localtime')")
    LiveData<Integer> contarPrestamosDeUsuario(
            String clave,
            int dias
    );
}
