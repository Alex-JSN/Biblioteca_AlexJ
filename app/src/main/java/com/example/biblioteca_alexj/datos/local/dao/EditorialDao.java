package com.example.biblioteca_alexj.datos.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

import com.example.biblioteca_alexj.datos.local.entidad.Editorial;

import java.util.List;

@Dao
public interface EditorialDao
{
    @Upsert
    void guardar(Editorial editorial);

    @Upsert
    void guardarTodas(List<Editorial> editoriales);

    @Query("SELECT * FROM editoriales WHERE Eliminado = 0 ORDER BY Editorial")
    LiveData<List<Editorial>> listar();

    @Query("SELECT * FROM editoriales WHERE Eliminado = 0 " +
            "AND Editorial LIKE '%' || :texto || '%' " +
            "ORDER BY Editorial")
    LiveData<List<Editorial>> buscar(String texto);

    @Query("SELECT * FROM editoriales WHERE IdEditorial = :id")
    Editorial obtener(String id);

    @Query("UPDATE editoriales SET Eliminado = 1, SyncPendiente = 1, ActualizadoEn = :ahora WHERE IdEditorial = :id")
    void eliminar(String id, String ahora);

    @Query("SELECT * FROM editoriales WHERE SyncPendiente = 1")
    List<Editorial> pendientes();

    @Query("UPDATE editoriales SET SyncPendiente = 0 WHERE IdEditorial = :id")
    void marcarSincronizada(String id);

    @Query("SELECT COUNT(*) FROM libros WHERE IdEditorial = :id AND Eliminado = 0")
    int contarLibrosActivos(String id);
}