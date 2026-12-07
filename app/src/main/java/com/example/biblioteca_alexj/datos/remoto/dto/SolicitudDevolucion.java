package com.example.biblioteca_alexj.datos.remoto.dto;

import com.google.gson.annotations.SerializedName;

public class SolicitudDevolucion
{
    @SerializedName("IdPrestamo")
    public final String idPrestamo;

    public SolicitudDevolucion(String idPrestamo)
    {
        this.idPrestamo = idPrestamo;
    }
}
