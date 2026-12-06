package com.example.biblioteca_alexj.datos.remoto.dto;

import com.example.biblioteca_alexj.datos.local.entidad.Autor;
import com.example.biblioteca_alexj.datos.local.entidad.Editorial;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.datos.local.entidad.LibroAutor;
import com.example.biblioteca_alexj.datos.local.entidad.Prestamo;
import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.google.gson.annotations.SerializedName;

import java.util.List;

public class RespuestaPull
{
    @SerializedName("servidor_ahora")
    public String servidorAhora;

    @SerializedName("dias_prestamo")
    public Integer diasPrestamo;

    public List<Editorial> editoriales;
    public List<Autor> autores;
    public List<Usuario> usuarios;
    public List<Libro> libros;

    @SerializedName("libros_autores")
    public List<LibroAutor> librosAutores;

    public List<Prestamo> prestamos;
}