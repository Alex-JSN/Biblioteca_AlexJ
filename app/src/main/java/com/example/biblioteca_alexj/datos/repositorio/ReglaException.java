package com.example.biblioteca_alexj.datos.repositorio;

public class ReglaException extends RuntimeException
{
    public ReglaException(String mensaje)
    {
        super(mensaje);
    }

    public ReglaException(String mensaje, Throwable causa)
    {
        super(mensaje, causa);
    }
}