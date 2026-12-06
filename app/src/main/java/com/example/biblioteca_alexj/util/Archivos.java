package com.example.biblioteca_alexj.util;

import android.content.ContentResolver;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

public class Archivos
{
    public static final long MAX_PDF_BYTES = 50L * 1024 * 1024;   // 50 MB
    private static final int MAX_LADO_PORTADA = 1024;             // píxeles

    public static File portada(Context contexto, String nombre)
    {
        return archivo(contexto, "portadas", nombre);
    }

    // Archivo con el nombre que tiene en el servidor (UUID.pdf). También se usa como
    // nombre temporal mientras el administrador todavía no guarda el libro.
    public static File pdf(Context contexto, String nombre)
    {
        return archivo(contexto, "pdfs", nombre);
    }

    // Nombre del PDF dentro del teléfono: el ISBN del libro, sin caracteres que Android no acepte
    public static String nombrePdfLocal(String isbn)
    {
        String limpio = (isbn == null) ? "" : isbn.trim().replaceAll("[^A-Za-z0-9._-]", "_");
        while (limpio.startsWith("."))
        {
            limpio = "_" + limpio.substring(1);
        }
        if (limpio.isEmpty())
        {
            limpio = "libro";
        }
        return limpio + ".pdf";
    }

    // El PDF del libro tal como se guarda en el teléfono: ISBN.pdf
    public static File pdfDeLibro(Context contexto, String isbn)
    {
        return pdf(contexto, nombrePdfLocal(isbn));
    }

    // Convierte un PDF guardado con su nombre del servidor (UUID.pdf) en ISBN.pdf.
    // Devuelve false si no existe ese archivo o no se pudo mover.
    public static boolean adoptarPdf(Context contexto, String nombreServidor, String isbn)
    {
        File origen = pdf(contexto, nombreServidor);
        File destino = pdfDeLibro(contexto, isbn);

        if (!origen.isFile())
        {
            return false;
        }
        if (origen.getAbsolutePath().equals(destino.getAbsolutePath()))
        {
            return true;
        }

        destino.delete();   // si había una copia anterior, se reemplaza
        if (origen.renameTo(destino))
        {
            return true;
        }

        // Plan B: copiar y borrar el original
        try (InputStream entrada = new FileInputStream(origen);
             OutputStream salida = new FileOutputStream(destino))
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
            destino.delete();
            return false;
        }
        origen.delete();
        return true;
    }

    private static File archivo(Context contexto, String carpeta, String nombre)
    {
        File directorio = new File(contexto.getFilesDir(), carpeta);
        if (!directorio.exists())
        {
            directorio.mkdirs();
        }
        // getName() descarta cualquier ruta ("../../x" queda en "x"): evita escapar de la carpeta
        return new File(directorio, new File(nombre).getName());
    }

    // Copia la imagen elegida a la carpeta de la app, reducida y como JPEG.
    // Devuelve el nombre del archivo creado (UUID.jpg).
    public static String importarPortada(Context contexto, Uri uri) throws ArchivoException, IOException
    {
        ContentResolver resolver = contexto.getContentResolver();

        // 1) Leer solo las dimensiones: comprueba que sea una imagen de verdad
        BitmapFactory.Options opciones = new BitmapFactory.Options();
        opciones.inJustDecodeBounds = true;
        try (InputStream entrada = resolver.openInputStream(uri))
        {
            if (entrada == null)
            {
                throw new ArchivoException("No se pudo abrir la imagen.");
            }
            BitmapFactory.decodeStream(entrada, null, opciones);
        }
        if (opciones.outWidth <= 0 || opciones.outHeight <= 0)
        {
            throw new ArchivoException("El archivo no es una imagen válida.");
        }

        // 2) Decodificar reducida para no gastar memoria con fotos enormes
        int lado = Math.max(opciones.outWidth, opciones.outHeight);
        int muestreo = 1;
        while (lado / muestreo > MAX_LADO_PORTADA)
        {
            muestreo *= 2;
        }
        opciones.inJustDecodeBounds = false;
        opciones.inSampleSize = muestreo;

        Bitmap bitmap;
        try (InputStream entrada = resolver.openInputStream(uri))
        {
            bitmap = (entrada == null) ? null : BitmapFactory.decodeStream(entrada, null, opciones);
        }
        if (bitmap == null)
        {
            throw new ArchivoException("El archivo no es una imagen válida.");
        }

        // 3) Guardar con un nombre generado por la app
        String nombre = UUID.randomUUID() + ".jpg";
        try (FileOutputStream salida = new FileOutputStream(portada(contexto, nombre)))
        {
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, salida);
        }
        finally
        {
            bitmap.recycle();
        }
        return nombre;
    }

    // Copia el PDF elegido a la carpeta de la app con un nombre temporal (UUID.pdf).
    // Al guardar el libro, ese archivo pasa a llamarse ISBN.pdf.
    public static String importarPdf(Context contexto, Uri uri) throws ArchivoException, IOException
    {
        String nombre = UUID.randomUUID() + ".pdf";
        File destino = pdf(contexto, nombre);
        boolean completo = false;

        try (InputStream entrada = contexto.getContentResolver().openInputStream(uri); FileOutputStream salida = new FileOutputStream(destino))
        {

            if (entrada == null)
            {
                throw new ArchivoException("No se pudo abrir el PDF.");
            }

            byte[] buffer = new byte[8192];
            long total = 0;
            boolean primerBloque = true;
            int leidos;

            while ((leidos = entrada.read(buffer)) != -1) {
                if (primerBloque)
                {
                    primerBloque = false;
                    // Un PDF real empieza con "%PDF-"
                    if (leidos < 5 || buffer[0] != '%' || buffer[1] != 'P' || buffer[2] != 'D' || buffer[3] != 'F' || buffer[4] != '-')
                    {
                        throw new ArchivoException("El archivo no es un PDF válido.");
                    }
                }
                total += leidos;
                if (total > MAX_PDF_BYTES)
                {
                    throw new ArchivoException("El PDF supera el límite de 50 MB.");
                }
                salida.write(buffer, 0, leidos);
            }

            if (total == 0)
            {
                throw new ArchivoException("El archivo está vacío.");
            }
            completo = true;
        }
        finally
        {
            if (!completo)
            {
                destino.delete();   // no dejar archivos a medias
            }
        }
        return nombre;
    }
}