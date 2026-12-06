package com.example.biblioteca_alexj.sincronizacion;

import android.content.Context;
import android.graphics.BitmapFactory;

import com.example.biblioteca_alexj.datos.remoto.ClienteApi;
import com.example.biblioteca_alexj.datos.remoto.ErrorApi;
import com.example.biblioteca_alexj.datos.remoto.ServicioApi;
import com.example.biblioteca_alexj.util.ArchivoException;
import com.example.biblioteca_alexj.util.Archivos;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import okhttp3.ResponseBody;
import retrofit2.Response;

// Baja portadas y PDF del servidor.
//  - IOException: no hay conexión o se cortó la descarga (conviene reintentar)
//  - SesionVencidaException: hay que volver a iniciar sesión
//  - ArchivoException: el servidor negó el archivo o llegó algo inválido
public class Descargas
{
    public static void portada(Context contexto, String nombre) throws Exception
    {
        descargar(contexto, false, nombre, Archivos.portada(contexto, nombre));
    }

    // En el servidor el PDF se llama nombreServidor (UUID.pdf); en el teléfono se guarda como ISBN.pdf
    public static void pdf(Context contexto, String nombreServidor, String isbn) throws Exception
    {
        descargar(contexto, true, nombreServidor, Archivos.pdfDeLibro(contexto, isbn));
    }

    private static void descargar(Context contexto, boolean esPdf, String nombreServidor, File destino) throws Exception
    {
        if (destino.isFile())
        {
            return;   // ya está en el teléfono
        }

        ServicioApi api = ClienteApi.servicio(contexto);
        Response<ResponseBody> respuesta =
                (esPdf ? api.descargarPdf(nombreServidor) : api.descargarPortada(nombreServidor)).execute();

        if (respuesta.code() == 401)
        {
            throw new SesionVencidaException();
        }
        if (respuesta.code() >= 500)
        {
            throw new IOException("El servidor respondió " + respuesta.code());
        }
        if (!respuesta.isSuccessful() || respuesta.body() == null)
        {
            throw new ArchivoException(ErrorApi.mensaje(respuesta));   // p. ej. "Solo puedes leer este libro mientras..."
        }

        // Se descarga a un archivo temporal y solo al final se renombra: nunca queda un archivo a medias
        File temporal = new File(destino.getParentFile(), destino.getName() + ".tmp");
        try (ResponseBody cuerpo = respuesta.body();
             InputStream entrada = cuerpo.byteStream();
             FileOutputStream salida = new FileOutputStream(temporal))
        {
            byte[] buffer = new byte[8192];
            int leidos;
            while ((leidos = entrada.read(buffer)) != -1)
            {
                salida.write(buffer, 0, leidos);
            }
        }
        catch (IOException e)
        {
            temporal.delete();
            throw e;
        }

        if (!esContenidoValido(temporal, esPdf))
        {
            temporal.delete();
            throw new ArchivoException("El archivo recibido no es válido.");
        }
        if (!temporal.renameTo(destino))
        {
            temporal.delete();
            throw new ArchivoException("No se pudo guardar el archivo descargado.");
        }
    }

    // No se confía en el servidor ni en la red: se comprueba el contenido
    private static boolean esContenidoValido(File archivo, boolean esPdf)
    {
        if (archivo.length() == 0)
        {
            return false;
        }
        if (esPdf)
        {
            try (InputStream entrada = new FileInputStream(archivo))
            {
                byte[] cabecera = new byte[5];
                return entrada.read(cabecera) == 5 && new String(cabecera).equals("%PDF-");
            }
            catch (IOException e)
            {
                return false;
            }
        }
        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(archivo.getAbsolutePath(), opciones);
        return opciones.outWidth > 0 && opciones.outHeight > 0;
    }
}