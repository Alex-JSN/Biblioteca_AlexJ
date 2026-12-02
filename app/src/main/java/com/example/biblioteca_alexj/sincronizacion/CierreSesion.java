package com.example.biblioteca_alexj.sincronizacion;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import com.bumptech.glide.Glide;
import com.example.biblioteca_alexj.datos.local.BaseDatos;
import com.example.biblioteca_alexj.ui.login.LoginActivity;
import com.example.biblioteca_alexj.util.HiloPrincipal;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.io.File;

public class CierreSesion
{
    // Borra TODO lo local: base de datos, portadas, PDF, caché de imágenes y sesión.
    // Debe llamarse fuera del hilo principal.
    public static void borrarDatosLocales(Context contexto)
    {
        Context app = contexto.getApplicationContext();

        BaseDatos.obtener(app).clearAllTables();
        borrarCarpeta(new File(app.getFilesDir(), "portadas"));
        borrarCarpeta(new File(app.getFilesDir(), "pdfs"));
        Glide.get(app).clearDiskCache();
        new SesionUsuario(app).cerrar();
    }

    private static void borrarCarpeta(File carpeta)
    {
        File[] archivos = carpeta.listFiles();
        if (archivos != null)
        {
            for (File archivo : archivos)
            {
                archivo.delete();
            }
        }
    }

    // Cuántos cambios hechos en el teléfono todavía no se han enviado al servidor
    public static int contarPendientes(BaseDatos bd)
    {
        return bd.editorialDao().pendientes().size()
                + bd.autorDao().pendientes().size()
                + bd.libroDao().pendientes().size()
                + bd.libroAutorDao().pendientes().size()
                + bd.prestamoDao().pendientes().size();
    }

    // Cierra la sesión; si hay cambios sin enviar, avisa primero
    public static void cerrarSesion(Activity actividad)
    {
        Context app = actividad.getApplicationContext();

        BaseDatos.EJECUTOR.execute(() -> {
            int pendientes = contarPendientes(BaseDatos.obtener(app));

            HiloPrincipal.ejecutar(() -> {
                if (actividad.isFinishing())
                {
                    return;
                }
                if (pendientes == 0)
                {
                    salir(actividad);
                    return;
                }
                new MaterialAlertDialogBuilder(actividad)
                        .setTitle("Cambios sin enviar")
                        .setMessage("Hay " + pendientes + " cambios que todavía no se han enviado "
                                + "al servidor. Si cierras sesión ahora, se perderán.")
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Cerrar sesión de todos modos",
                                (dialogo, cual) -> salir(actividad))
                        .show();
            });
        });
    }

    private static void salir(Activity actividad)
    {
        Context app = actividad.getApplicationContext();

        BaseDatos.EJECUTOR.execute(() -> {
            borrarDatosLocales(app);

            HiloPrincipal.ejecutar(() -> {
                Intent intent = new Intent(actividad, LoginActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                actividad.startActivity(intent);
            });
        });
    }
}