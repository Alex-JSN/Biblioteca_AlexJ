package com.example.biblioteca_alexj.ui.catalogo;

import android.content.Context;
import android.graphics.BitmapFactory;
import android.util.AtomicFile;

import com.example.biblioteca_alexj.datos.remoto.ClienteApi;
import com.example.biblioteca_alexj.datos.remoto.dto.LibroCatalogo;
import com.example.biblioteca_alexj.datos.remoto.dto.RespuestaCatalogo;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

public final class CatalogoAlmacenLocal
{
    private static final long MAX_JSON = 5L * 1024 * 1024;
    private static final long MAX_PORTADA = 2L * 1024 * 1024;
    private static final Pattern PATRON_PORTADA =
            Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.jpg$");

    private final Context contexto;
    private final File directorioSesion;

    public CatalogoAlmacenLocal(Context contexto, String clave, String token)
    {
        this.contexto = contexto.getApplicationContext();
        directorioSesion = new File(
                new File(this.contexto.getCacheDir(), "catalogo/sesiones"),
                firma(clave + "\n" + token)
        );
    }

    public static boolean portadaValida(String nombre)
    {
        return nombre != null && PATRON_PORTADA.matcher(nombre).matches();
    }

    public static File archivoPortada(Context contexto, String nombre)
    {
        if (!portadaValida(nombre))
        {
            return null;
        }

        return new File(
                new File(contexto.getCacheDir(), "catalogo/portadas"),
                nombre
        );
    }

    public boolean existePortada(String nombre)
    {
        File archivo = archivoPortada(contexto, nombre);
        return archivo != null && archivo.isFile() && archivo.length() > 0;
    }

    public List<LibroCatalogo> leer()
    {
        AtomicFile archivo = new AtomicFile(new File(directorioSesion, "libros.json"));

        try (InputStream entrada = archivo.openRead())
        {
            byte[] datos = leerBytes(entrada, MAX_JSON);
            RespuestaCatalogo respuesta = ClienteApi.gson().fromJson(
                    new String(datos, StandardCharsets.UTF_8),
                    RespuestaCatalogo.class
            );

            if (respuesta == null || respuesta.libros == null)
            {
                return null;
            }

            return new ArrayList<>(respuesta.libros);
        }
        catch (Exception error)
        {
            return null;
        }
    }

    public void guardar(List<LibroCatalogo> libros) throws IOException
    {
        crearDirectorio(directorioSesion);

        RespuestaCatalogo respuesta = new RespuestaCatalogo();
        respuesta.total = libros.size();
        respuesta.libros = libros;

        byte[] datos = ClienteApi.gson()
                .toJson(respuesta)
                .getBytes(StandardCharsets.UTF_8);

        if (datos.length > MAX_JSON)
        {
            throw new IOException("El catálogo supera el límite local.");
        }

        AtomicFile archivo = new AtomicFile(new File(directorioSesion, "libros.json"));
        FileOutputStream salida = null;

        try
        {
            salida = archivo.startWrite();
            salida.write(datos);
            archivo.finishWrite(salida);
        }
        catch (IOException | RuntimeException error)
        {
            if (salida != null)
            {
                archivo.failWrite(salida);
            }
            throw error;
        }
    }

    public synchronized void guardarPortada(String nombre, InputStream entrada) throws IOException
    {
        File destino = archivoPortada(contexto, nombre);
        if (destino == null)
        {
            throw new IOException("Nombre de portada incorrecto.");
        }

        if (existePortada(nombre))
        {
            return;
        }

        byte[] datos = leerBytes(entrada, MAX_PORTADA);

        if (datos.length < 3 || (datos[0] & 0xFF) != 0xFF || (datos[1] & 0xFF) != 0xD8)
        {
            throw new IOException("El archivo no es un JPEG válido.");
        }

        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(datos, 0, datos.length, opciones);

        if (opciones.outWidth <= 0 ||
                opciones.outHeight <= 0 ||
                opciones.outWidth > 4096 ||
                opciones.outHeight > 4096)
        {
            throw new IOException("Dimensiones de portada inválidas.");
        }

        crearDirectorio(destino.getParentFile());

        AtomicFile archivo = new AtomicFile(destino);
        FileOutputStream salida = null;

        try
        {
            salida = archivo.startWrite();
            salida.write(datos);
            archivo.finishWrite(salida);
        }
        catch (IOException | RuntimeException error)
        {
            if (salida != null)
            {
                archivo.failWrite(salida);
            }
            throw error;
        }
    }

    public void borrarCatalogo()
    {
        new AtomicFile(new File(directorioSesion, "libros.json")).delete();
    }

    private static byte[] leerBytes(InputStream entrada, long maximo) throws IOException
    {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long total = 0;
        int leidos;

        while ((leidos = entrada.read(buffer)) != -1)
        {
            total += leidos;
            if (total > maximo)
            {
                throw new IOException("Archivo demasiado grande.");
            }
            salida.write(buffer, 0, leidos);
        }

        return salida.toByteArray();
    }

    private static void crearDirectorio(File directorio) throws IOException
    {
        if (directorio == null || (!directorio.isDirectory() && !directorio.mkdirs() && !directorio.isDirectory()))
        {
            throw new IOException("No se pudo crear el directorio.");
        }
    }

    private static String firma(String contenido)
    {
        try
        {
            byte[] bytes = MessageDigest.getInstance("SHA-256")
                    .digest(contenido.getBytes(StandardCharsets.UTF_8));
            StringBuilder resultado = new StringBuilder();
            char[] hex = "0123456789abcdef".toCharArray();

            for (byte valor : bytes)
            {
                int numero = valor & 0xFF;
                resultado.append(hex[numero >>> 4]);
                resultado.append(hex[numero & 0x0F]);
            }

            return resultado.toString();
        }
        catch (Exception error)
        {
            throw new IllegalStateException(error);
        }
    }
}
