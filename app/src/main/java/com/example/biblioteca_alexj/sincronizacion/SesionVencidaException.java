package com.example.biblioteca_alexj.sincronizacion;

public class SesionVencidaException extends Exception
{
    public SesionVencidaException()
    {
        super("La sesión venció");
    }
}
