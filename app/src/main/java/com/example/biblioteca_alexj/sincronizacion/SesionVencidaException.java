package com.example.biblioteca_alexj.sincronizacion;

// El servidor dijo que el token ya no sirve (venció o fue alterado)
public class SesionVencidaException extends Exception
{
    public SesionVencidaException()
    {
        super("La sesión venció");
    }
}