package com.example.biblioteca_alexj.datos.repositorio;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.util.Fechas;

import java.util.List;

public class UsuarioRepositorio extends RepositorioBase
{
    public UsuarioRepositorio(Context contexto)
    {
        super(contexto);
    }

    public LiveData<List<Usuario>> listar()
    {
        return bd.usuarioDao().listar();
    }

    public void eliminar(String claveUsuario, Resultado resultado)
    {
        ejecutar(resultado, () -> {
            exigir(bd.usuarioDao().contarPrestamosActivos(claveUsuario) == 0,
                    "No se puede eliminar: el usuario tiene libros sin devolver.");
            bd.usuarioDao().eliminar(claveUsuario, Fechas.ahoraUtc());
        });
    }

    public LiveData<Usuario> observar(String claveUsuario)
    {
        return bd.usuarioDao().observar(claveUsuario);
    }
}