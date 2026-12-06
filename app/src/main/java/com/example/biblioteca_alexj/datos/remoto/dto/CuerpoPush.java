package com.example.biblioteca_alexj.datos.remoto.dto;

import com.example.biblioteca_alexj.datos.local.entidad.Autor;
import com.example.biblioteca_alexj.datos.local.entidad.Editorial;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.datos.local.entidad.LibroAutor;
import com.example.biblioteca_alexj.datos.local.entidad.Prestamo;
import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

public class CuerpoPush
{
    public List<Editorial> editoriales = new ArrayList<>();
    public List<Autor> autores = new ArrayList<>();
    public List<UsuarioPush> usuarios = new ArrayList<>();
    public List<Libro> libros = new ArrayList<>();

    @SerializedName("libros_autores")
    public List<LibroAutor> librosAutores = new ArrayList<>();

    public List<Prestamo> prestamos = new ArrayList<>();
}