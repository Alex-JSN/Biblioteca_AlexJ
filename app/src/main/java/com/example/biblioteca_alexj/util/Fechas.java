package com.example.biblioteca_alexj.util;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class Fechas
{
    // Fecha y hora actual en UTC, formato igual al de MySQL
    public static String ahoraUtc()
    {
        SimpleDateFormat formato = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US);
        formato.setTimeZone(TimeZone.getTimeZone("UTC"));
        return formato.format(new Date());
    }

    // Solo la fecha, para Salida y Devolucion
    public static String hoy()
    {
        SimpleDateFormat formato = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        return formato.format(new Date());
    }

    public static String mostrar(String iso)
    {
        if (iso == null || iso.length() != 10)
        {
            return iso;
        }
        return iso.substring(8, 10) + "/" + iso.substring(5, 7) + "/" + iso.substring(0, 4);
    }
}