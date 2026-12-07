package com.example.biblioteca_alexj.sincronizacion;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import com.bumptech.glide.Glide;
import com.example.biblioteca_alexj.datos.local.BaseDatos;
import com.example.biblioteca_alexj.ui.catalogo.CatalogoAlmacenLocal;
import com.example.biblioteca_alexj.ui.login.LoginActivity;
import com.example.biblioteca_alexj.util.HiloPrincipal;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;

public class CierreSesion
{
    public static void borrarDatosLocales(Context contexto)
    {
        Context app = contexto.getApplicationContext();

        Sincronizacion.cancelarTodo(app);

        BaseDatos.obtener(app).clearAllTables();

        borrarCarpeta(new File(app.getFilesDir(), "portadas"));
        borrarCarpeta(new File(app.getFilesDir(), "pdfs"));

        synchronized (CatalogoAlmacenLocal.class)
        {
            new SesionUsuario(app).olvidarTodo();
            borrarCarpeta(new File(app.getCacheDir(), "catalogo"));
        }

        Glide.get(app).clearDiskCache();

        HiloPrincipal.ejecutar(() -> Glide.get(app).clearMemory());
    }

    private static void borrarCarpeta(File carpeta)
    {
        if (!carpeta.exists())
        {
            return;
        }

        File[] archivos = carpeta.listFiles();

        if (archivos != null)
        {
            for (File archivo : archivos)
            {
                if (archivo.isDirectory())
                {
                    borrarCarpeta(archivo);
                }
                else
                {
                    if (!archivo.delete())
                    {
                        Log.w("CierreSesion", "No se pudo eliminar un archivo local.");
                    }
                }
            }
        }

        if (!carpeta.delete() && carpeta.exists())
        {
            Log.w("CierreSesion", "No se pudo eliminar una carpeta local.");
        }
    }

    public static int contarPendientes(BaseDatos bd)
    {
        return bd.editorialDao().pendientes().size()
                + bd.autorDao().pendientes().size()
                + bd.usuarioDao().pendientes().size()
                + bd.libroDao().pendientes().size()
                + bd.libroAutorDao().pendientes().size()
                + bd.prestamoDao().pendientes().size();
    }

    public static void cerrarSesion(Activity actividad)
    {
        new SesionUsuario(actividad).desactivar();
        irAlLogin(actividad);
    }

    public static void olvidarDispositivo(Activity actividad)
    {
        Context app = actividad.getApplicationContext();

        BaseDatos.EJECUTOR.execute(() -> {
            int pendientes = contarPendientes(BaseDatos.obtener(app));

            HiloPrincipal.ejecutar(() -> {
                if (actividad.isFinishing() || actividad.isDestroyed())
                {
                    return;
                }

                String mensaje = pendientes == 0
                        ? "Se borrarán todos los datos de este teléfono. Para volver a entrar necesitarás conexión a internet."
                        : "Hay " + pendientes + " cambios que todavía no se han enviado al servidor y se perderán. Además, para volver a entrar necesitarás internet.";

                new MaterialAlertDialogBuilder(actividad)
                        .setTitle("Borrar datos de este teléfono")
                        .setMessage(mensaje)
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Borrar", (dialogo, cual) -> borrarYSalir(actividad))
                        .show();
            });
        });
    }

    private static void borrarYSalir(Activity actividad)
    {
        Context app = actividad.getApplicationContext();

        BaseDatos.EJECUTOR.execute(() -> {
            borrarDatosLocales(app);

            HiloPrincipal.ejecutar(() -> {
                if (!actividad.isDestroyed())
                {
                    irAlLogin(actividad);
                }
            });
        });
    }

    private static void irAlLogin(Activity actividad)
    {
        Intent intent = new Intent(actividad, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        actividad.startActivity(intent);
    }
}
