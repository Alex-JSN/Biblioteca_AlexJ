package com.example.biblioteca_alexj.datos.repositorio;

import android.content.Context;
import android.util.Log;

import com.example.biblioteca_alexj.datos.local.BaseDatos;
import com.example.biblioteca_alexj.sincronizacion.Sincronizacion;
import com.example.biblioteca_alexj.util.HiloPrincipal;

public abstract class RepositorioBase
{
    protected interface Accion
    {
        void ejecutar() throws Exception;
    }

    protected final Context contexto;
    protected final BaseDatos bd;

    protected RepositorioBase(Context contexto)
    {
        this.contexto = contexto.getApplicationContext();
        this.bd = BaseDatos.obtener(this.contexto);
    }
    // Corre la acción en segundo plano y avisa el resultado en el hilo principal
    protected void ejecutar(Resultado resultado, Accion accion)
    {
        BaseDatos.EJECUTOR.execute(() -> {
            String error = null;
            try
            {
                accion.ejecutar();
            }
            catch (ReglaException e)
            {
                error = e.getMessage();
            }
            catch (Exception e)
            {
                Log.e("Repositorio", "Error inesperado", e);
                error = "Ocurrió un error inesperado. Intenta de nuevo.";
            }
            final String mensaje = error;
            if (mensaje == null)
            {
                Sincronizacion.pedirSincronizacion(contexto);   // se guardó algo: a sincronizar
            }
            HiloPrincipal.ejecutar(() -> {
                if (resultado != null)
                {
                    resultado.alTerminar(mensaje == null, mensaje);
                }
            });
        });
    }

    protected static String limpiar(String texto)
    {
        return texto == null ? "" : texto.trim();
    }

    protected static void exigir(boolean condicion, String mensaje) throws ReglaException
    {
        if (!condicion)
        {
            throw new ReglaException(mensaje);
        }
    }
}