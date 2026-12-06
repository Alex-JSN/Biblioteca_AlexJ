package com.example.biblioteca_alexj.datos.remoto.dto;

import com.google.gson.annotations.SerializedName;

// Lo único que envía un alumno para devolver un libro: el identificador del préstamo.
// La fecha de devolución la pone el servidor.
public class SolicitudDevolucion
{
    @SerializedName("IdPrestamo")
    public final String idPrestamo;

    public SolicitudDevolucion(String idPrestamo)
    {
        this.idPrestamo = idPrestamo;
    }
}