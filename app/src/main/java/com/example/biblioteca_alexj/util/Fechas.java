package com.example.biblioteca_alexj.util;

import java.text.SimpleDateFormat;
import java.util.Calendar;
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

    // Suma días a una fecha "YYYY-MM-DD"
    public static String sumarDias(String iso, int dias)
    {
        try
        {
            SimpleDateFormat formato = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
            Calendar calendario = Calendar.getInstance();
            calendario.setTime(formato.parse(iso));
            calendario.add(Calendar.DAY_OF_MONTH, dias);
            return formato.format(calendario.getTime());
        }
        catch (Exception e)
        {
            return iso;
        }
    }

    // Vencido: hoy es posterior al día en que vence (Salida + días)
    public static boolean vencido(String salida, int dias)
    {
        return hoy().compareTo(sumarDias(salida, dias)) > 0;
    }
}