package com.example.biblioteca_alexj.datos.repositorio;

import android.content.Context;
import android.util.Log;
import android.widget.Toast;

import com.example.biblioteca_alexj.datos.local.BaseDatos;
import com.example.biblioteca_alexj.sincronizacion.Sincronizacion;
import com.example.biblioteca_alexj.util.EstadoConexion;
import com.example.biblioteca_alexj.util.HiloPrincipal;

public abstract class RepositorioBase {

    protected interface Accion {
        void ejecutar() throws Exception;
    }

    protected final Context contexto;
    protected final BaseDatos bd;

    protected RepositorioBase(Context contexto) {
        this.contexto = contexto.getApplicationContext();
        this.bd = BaseDatos.obtener(this.contexto);
    }

    // Lo normal: guardar algo. Si no hay internet, se avisa que quedó pendiente.
    protected void ejecutar(Resultado resultado, Accion accion) {
        ejecutar(resultado, true, accion);
    }

    // avisarPendiente = false para acciones que no son "guardar datos" (por ejemplo, iniciar sesión)
    protected void ejecutar(Resultado resultado, boolean avisarPendiente, Accion accion) {
        BaseDatos.EJECUTOR.execute(() -> {
            String error = null;
            try {
                accion.ejecutar();
            } catch (ReglaException e) {
                error = e.getMessage();
            } catch (Exception e) {
                Log.e("Repositorio", "Error inesperado", e);
                error = "Ocurrió un error inesperado. Intenta de nuevo.";
            }
            final String mensaje = error;

            if (mensaje == null) {
                Sincronizacion.pedirSincronizacion(contexto);   // se guardó algo: a sincronizar
            }

            HiloPrincipal.ejecutar(() -> {
                if (mensaje == null && avisarPendiente && !EstadoConexion.hayInternet()) {
                    Toast.makeText(contexto,
                            "Guardado en el teléfono. Se enviará cuando vuelva el internet.",
                            Toast.LENGTH_LONG).show();
                }
                if (resultado != null) {
                    resultado.alTerminar(mensaje == null, mensaje);
                }
            });
        });
    }

    protected static String limpiar(String texto) {
        return texto == null ? "" : texto.trim();
    }

    protected static void exigir(boolean condicion, String mensaje) throws ReglaException {
        if (!condicion) {
            throw new ReglaException(mensaje);
        }
    }
}