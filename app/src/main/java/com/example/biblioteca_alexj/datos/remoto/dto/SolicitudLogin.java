package com.example.biblioteca_alexj.datos.remoto.dto;

public class SolicitudLogin
{
    public final String correo;
    public final String contrasena;

    public SolicitudLogin(String correo, String contrasena)
    {
        this.correo = correo;
        this.contrasena = contrasena;
    }
}