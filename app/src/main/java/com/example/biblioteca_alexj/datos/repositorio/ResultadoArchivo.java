package com.example.biblioteca_alexj.datos.repositorio;

public interface ResultadoArchivo
{
    // Si salió bien, error es null y nombreArchivo trae el archivo guardado
    void alTerminar(String nombreArchivo, String error);
}