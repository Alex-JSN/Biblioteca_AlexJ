package com.example.biblioteca_alexj.datos.repositorio;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.biblioteca_alexj.util.SesionUsuario;

public class ResumenRepositorio extends RepositorioBase
{
    private final SesionUsuario sesion;

    public ResumenRepositorio(Context contexto)
    {
        super(contexto);
        sesion = new SesionUsuario(
                contexto.getApplicationContext()
        );
    }

    public LiveData<Integer> contarLibros()
    {
        return bd.resumenDao().contarLibros();
    }

    public LiveData<Integer> contarAutores()
    {
        return bd.resumenDao().contarAutores();
    }

    public LiveData<Integer> contarEditoriales()
    {
        return bd.resumenDao().contarEditoriales();
    }

    public LiveData<Integer> contarUsuarios()
    {
        return bd.resumenDao().contarUsuarios();
    }

    public LiveData<Integer> contarPrestamosSinDevolver()
    {
        return bd.resumenDao().contarPrestamosSinDevolver();
    }

    public LiveData<Integer> contarLibrosDeUsuario(String clave)
    {
        return bd.resumenDao().contarLibrosDeUsuario(
                clave,
                sesion.diasPrestamo()
        );
    }

    public LiveData<Integer> contarPrestamosDeUsuario(String clave)
    {
        return bd.resumenDao().contarPrestamosDeUsuario(
                clave,
                sesion.diasPrestamo()
        );
    }
}
