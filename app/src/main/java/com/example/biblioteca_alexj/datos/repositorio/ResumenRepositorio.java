package com.example.biblioteca_alexj.datos.repositorio;

import android.content.Context;

import androidx.lifecycle.LiveData;

public class ResumenRepositorio extends RepositorioBase {

    public ResumenRepositorio(Context contexto) {
        super(contexto);
    }

    public LiveData<Integer> contarLibros() {
        return bd.resumenDao().contarLibros();
    }

    public LiveData<Integer> contarAutores() {
        return bd.resumenDao().contarAutores();
    }

    public LiveData<Integer> contarEditoriales() {
        return bd.resumenDao().contarEditoriales();
    }

    public LiveData<Integer> contarUsuarios() {
        return bd.resumenDao().contarUsuarios();
    }

    public LiveData<Integer> contarPrestamosSinDevolver() {
        return bd.resumenDao().contarPrestamosSinDevolver();
    }
}