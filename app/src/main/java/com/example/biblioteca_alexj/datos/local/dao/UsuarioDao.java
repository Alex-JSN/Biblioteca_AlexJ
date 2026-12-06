package com.example.biblioteca_alexj.datos.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Query;
import androidx.room.Upsert;

import com.example.biblioteca_alexj.datos.local.entidad.Usuario;

import java.util.List;

@Dao
public interface UsuarioDao
{
    @Upsert
    void guardar(Usuario usuario);

    @Upsert
    void guardarTodos(List<Usuario> usuarios);

    @Query("SELECT * FROM usuarios WHERE Eliminado = 0 ORDER BY Paterno, Nombre")
    LiveData<List<Usuario>> listar();

    @Query("SELECT * FROM usuarios WHERE ClaveUsuario = :clave")
    Usuario obtener(String clave);

    @Query("SELECT * FROM usuarios WHERE Correo = :correo AND Eliminado = 0")
    Usuario obtenerPorCorreo(String correo);

    @Query("SELECT * FROM usuarios WHERE ClaveUsuario = :clave")
    LiveData<Usuario> observar(String clave);

    // Al eliminar también se borra la contraseña pendiente: ya no hace falta enviarla
    @Query("UPDATE usuarios SET Eliminado = 1, SyncPendiente = 1, ContrasenaPendiente = NULL, ActualizadoEn = :ahora WHERE ClaveUsuario = :clave")
    void eliminar(String clave, String ahora);

    @Query("SELECT * FROM usuarios WHERE SyncPendiente = 1")
    List<Usuario> pendientes();

    // Cuando el servidor acepta al usuario, deja de estar pendiente y se borra la contraseña guardada
    @Query("UPDATE usuarios SET SyncPendiente = 0, ContrasenaPendiente = NULL WHERE ClaveUsuario = :clave")
    void marcarSincronizado(String clave);

    // Regla de negocio: no eliminar un usuario con libros sin devolver
    @Query("SELECT COUNT(*) FROM prestamos WHERE ClaveUsuario = :clave AND Devolucion IS NULL AND Eliminado = 0")
    int contarPrestamosActivos(String clave);

    // Para avisar de un correo repetido sin esperar al servidor
    @Query("SELECT COUNT(*) FROM usuarios WHERE Correo = :correo COLLATE NOCASE AND ClaveUsuario <> :clave")
    int contarCorreoDeOtro(String correo, String clave);
}