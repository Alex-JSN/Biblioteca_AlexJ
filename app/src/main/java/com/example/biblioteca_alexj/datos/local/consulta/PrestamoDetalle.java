package com.example.biblioteca_alexj.datos.local.consulta;

// Resultado de una consulta con JOIN: no es una tabla
public class PrestamoDetalle {
    public String idPrestamo;
    public String salida;
    public String devolucion;     // null si no se ha devuelto
    public String claveUsuario;
    public String nombreUsuario;
    public String isbn;
    public String titulo;
}