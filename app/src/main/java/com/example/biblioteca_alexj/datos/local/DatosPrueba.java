package com.example.biblioteca_alexj.datos.local;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.Log;

import com.example.biblioteca_alexj.datos.local.entidad.Autor;
import com.example.biblioteca_alexj.datos.local.entidad.Editorial;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.datos.local.entidad.LibroAutor;
import com.example.biblioteca_alexj.datos.local.entidad.Prestamo;
import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.util.Archivos;
import com.example.biblioteca_alexj.util.Fechas;

import java.io.FileOutputStream;
import java.io.IOException;
import java.util.UUID;

import android.graphics.pdf.PdfDocument;

import java.io.File;

// TEMPORAL: borrar esta clase cuando exista la API
public class DatosPrueba {

    private static final String ISBN_1 = "978-0-00-000001-1";
    private static final String ISBN_2 = "978-0-00-000002-1";
    private static final String ISBN_3 = "978-0-00-000003-1";

    // ---------------------------------------------------------------- usuarios
    public static void sembrar(BaseDatos bd) {
        if (bd.usuarioDao().obtenerPorCorreo("admin@prueba.com") == null) {
            bd.usuarioDao().guardar(crearUsuario(
                    "ADMIN0000001", "Admin", "Prueba", "admin@prueba.com", "administrador"));
        }
        if (bd.usuarioDao().obtenerPorCorreo("alumno@prueba.com") == null) {
            bd.usuarioDao().guardar(crearUsuario(
                    "A0000000001", "Alumno", "Prueba", "alumno@prueba.com", "alumno"));
        }
    }

    // ------------------------------------------------------------------ libros
    // Requiere que los usuarios ya existan (llamar después de sembrar(bd))
    public static void sembrarLibros(Context contexto, BaseDatos bd) {
        if (bd.libroDao().obtener(ISBN_1) != null) {
            return;   // ya sembrados
        }

        String idEditorial = UUID.randomUUID().toString();
        String idAutor1 = UUID.randomUUID().toString();
        String idAutor2 = UUID.randomUUID().toString();

        Editorial editorial = new Editorial();
        editorial.idEditorial = idEditorial;
        editorial.editorial = "Editorial de prueba";
        editorial.actualizadoEn = Fechas.ahoraUtc();
        bd.editorialDao().guardar(editorial);

        bd.autorDao().guardar(crearAutor(idAutor1, "Ana", "Pérez", "Luna"));
        bd.autorDao().guardar(crearAutor(idAutor2, "Luis", "Gómez", null));

        bd.libroDao().guardar(crearLibro(ISBN_1, "Programación en Java",
                "Primera edición", "prueba1.png", idEditorial));
        bd.libroDao().guardar(crearLibro(ISBN_2, "Bases de datos",
                null, "prueba2.png", idEditorial));
        bd.libroDao().guardar(crearLibro(ISBN_3, "Redes y seguridad",
                "Segunda edición", "prueba3.png", idEditorial));

        crearPortada(contexto, "prueba1.png", "J", Color.rgb(25, 118, 210));
        crearPortada(contexto, "prueba2.png", "B", Color.rgb(56, 142, 60));
        crearPortada(contexto, "prueba3.png", "R", Color.rgb(211, 47, 47));

        bd.libroAutorDao().guardar(crearRelacion(ISBN_1, idAutor1));
        bd.libroAutorDao().guardar(crearRelacion(ISBN_1, idAutor2));
        bd.libroAutorDao().guardar(crearRelacion(ISBN_2, idAutor2));
        bd.libroAutorDao().guardar(crearRelacion(ISBN_3, idAutor1));

        // El alumno de prueba tiene prestados los libros 1 y 2
        bd.prestamoDao().guardar(crearPrestamo("A0000000001", ISBN_1));
        bd.prestamoDao().guardar(crearPrestamo("A0000000001", ISBN_2));
    }

    // ---------------------------------------------------------------- ayudas
    private static Usuario crearUsuario(String clave, String nombre, String paterno,
                                        String correo, String tipo) {
        Usuario u = new Usuario();
        u.claveUsuario = clave;
        u.nombre = nombre;
        u.paterno = paterno;
        u.materno = null;
        u.correo = correo;
        u.tipoUsuario = tipo;
        u.actualizadoEn = Fechas.ahoraUtc();
        u.eliminado = 0;
        u.syncPendiente = 0;   // los datos de prueba no se subirán al servidor
        return u;
    }

    private static Autor crearAutor(String id, String nombre, String paterno, String materno) {
        Autor a = new Autor();
        a.idAutor = id;
        a.nombre = nombre;
        a.paterno = paterno;
        a.materno = materno;
        a.actualizadoEn = Fechas.ahoraUtc();
        return a;
    }

    private static Libro crearLibro(String isbn, String titulo, String edicion,
                                    String portada, String idEditorial) {
        Libro l = new Libro();
        l.isbn = isbn;
        l.titulo = titulo;
        l.edicion = edicion;
        l.portada = portada;
        l.pdf = "prueba.pdf";   // el archivo no existe todavía
        l.idEditorial = idEditorial;
        l.actualizadoEn = Fechas.ahoraUtc();
        return l;
    }

    private static LibroAutor crearRelacion(String isbn, String idAutor) {
        LibroAutor r = new LibroAutor();
        r.isbn = isbn;
        r.idAutor = idAutor;
        r.actualizadoEn = Fechas.ahoraUtc();
        return r;
    }

    private static Prestamo crearPrestamo(String claveUsuario, String isbn) {
        Prestamo p = new Prestamo();
        p.idPrestamo = UUID.randomUUID().toString();
        p.salida = Fechas.hoy();
        p.devolucion = null;
        p.actualizadoEn = Fechas.ahoraUtc();
        p.claveUsuario = claveUsuario;
        p.isbn = isbn;
        return p;
    }

    // Dibuja una portada de color con una letra y la guarda como PNG
    private static void crearPortada(Context contexto, String nombre, String letra, int color) {
        Bitmap bitmap = Bitmap.createBitmap(300, 420, Bitmap.Config.ARGB_8888);
        Canvas lienzo = new Canvas(bitmap);
        lienzo.drawColor(color);

        Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincel.setColor(Color.WHITE);
        pincel.setTextSize(160);
        pincel.setTextAlign(Paint.Align.CENTER);
        lienzo.drawText(letra, 150, 250, pincel);

        try (FileOutputStream salida = new FileOutputStream(Archivos.portada(contexto, nombre))) {
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, salida);
        } catch (IOException e) {
            Log.e("DatosPrueba", "No se pudo crear la portada " + nombre, e);
        }
    }

    // Genera un PDF de 3 páginas para probar el lector
    public static void sembrarPdf(Context contexto) {
        File archivo = Archivos.pdf(contexto, "prueba.pdf");
        if (archivo.exists()) {
            return;
        }

        PdfDocument documento = new PdfDocument();
        Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincel.setTextSize(28);

        for (int i = 1; i <= 3; i++) {
            PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(595, 842, i).create();
            PdfDocument.Page pagina = documento.startPage(info);
            pagina.getCanvas().drawText("PDF de prueba - página " + i, 60, 120, pincel);
            documento.finishPage(pagina);
        }

        try (FileOutputStream salida = new FileOutputStream(archivo)) {
            documento.writeTo(salida);
        } catch (IOException e) {
            Log.e("DatosPrueba", "No se pudo crear el PDF de prueba", e);
        } finally {
            documento.close();
        }
    }
}