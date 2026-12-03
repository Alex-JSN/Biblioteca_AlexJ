package com.example.biblioteca_alexj.datos.repositorio;

import android.net.Uri;
import android.util.Log;

import com.example.biblioteca_alexj.datos.local.BaseDatos;
import com.example.biblioteca_alexj.util.ArchivoException;
import com.example.biblioteca_alexj.util.Archivos;
import com.example.biblioteca_alexj.util.HiloPrincipal;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.biblioteca_alexj.datos.local.entidad.Autor;
import com.example.biblioteca_alexj.datos.local.entidad.Editorial;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.datos.local.entidad.LibroAutor;
import com.example.biblioteca_alexj.util.Fechas;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.example.biblioteca_alexj.sincronizacion.Descargas;
import com.example.biblioteca_alexj.sincronizacion.SesionVencidaException;

public class LibroRepositorio extends RepositorioBase
{
    public LibroRepositorio(Context contexto)
    {
        super(contexto);
    }

    public LiveData<List<Libro>> listar()
    {
        return bd.libroDao().listar();
    }

    public LiveData<List<Libro>> buscar(String texto)
    {
        return bd.libroDao().buscar(limpiar(texto));
    }

    public LiveData<List<Libro>> buscarDeUsuario(String claveUsuario, String texto)
    {
        return bd.libroDao().buscarDeUsuario(claveUsuario, limpiar(texto));
    }

    public LiveData<Libro> observar(String isbn)
    {
        return bd.libroDao().observar(isbn);
    }

    public LiveData<String> nombreEditorial(String isbn)
    {
        return bd.libroDao().observarNombreEditorial(isbn);
    }

    public LiveData<List<Autor>> autoresDeLibro(String isbn)
    {
        return bd.libroAutorDao().autoresDeLibro(isbn);
    }

    // esNuevo = true registra un libro; false edita uno existente
    public void guardar(boolean esNuevo, String isbn, String titulo, String edicion, String portada, String pdf, String idEditorial, List<String> idsAutores, Resultado resultado)
    {
        ejecutar(resultado, () -> {
            String isbnLimpio = limpiar(isbn);
            String tituloLimpio = limpiar(titulo);
            String edicionLimpia = limpiar(edicion);
            String portadaLimpia = limpiar(portada);
            String pdfLimpio = limpiar(pdf);

            exigir(!isbnLimpio.isEmpty() && isbnLimpio.length() <= 17,
                    "El ISBN es obligatorio (máximo 17 caracteres).");
            exigir(!tituloLimpio.isEmpty() && tituloLimpio.length() <= 200,
                    "El título es obligatorio (máximo 200 caracteres).");
            exigir(edicionLimpia.length() <= 45,
                    "La edición no puede pasar de 45 caracteres.");
            exigir(!portadaLimpia.isEmpty(), "La portada es obligatoria.");
            exigir(!pdfLimpio.isEmpty(), "El PDF es obligatorio.");

            Editorial editorial = (idEditorial == null) ? null : bd.editorialDao().obtener(idEditorial);
            exigir(editorial != null && editorial.eliminado == 0,
                    "Selecciona una editorial válida.");

            List<String> autores = (idsAutores == null) ? new ArrayList<>() : idsAutores;
            for (String idAutor : autores)
            {
                Autor autor = bd.autorDao().obtener(idAutor);
                exigir(autor != null && autor.eliminado == 0,
                        "Uno de los autores seleccionados no existe.");
            }

            Libro existente = bd.libroDao().obtener(isbnLimpio);
            if (esNuevo)
            {
                exigir(existente == null || existente.eliminado == 1,
                        "Ya existe un libro con ese ISBN.");
            }
            else
            {
                exigir(existente != null && existente.eliminado == 0,
                        "El libro no existe.");
            }

            // Si el ISBN pertenecía a un libro eliminado, se reutiliza su fila
            Libro libro = (existente != null) ? existente : new Libro();

            // Si cambió el PDF, la copia descargada ya no sirve
            if (!pdfLimpio.equals(libro.pdf))
            {
                libro.pdfLocal = null;
            }

            libro.isbn = isbnLimpio;
            libro.titulo = tituloLimpio;
            libro.edicion = edicionLimpia.isEmpty() ? null : edicionLimpia;
            libro.portada = portadaLimpia;
            libro.pdf = pdfLimpio;
            libro.idEditorial = idEditorial;
            libro.actualizadoEn = Fechas.ahoraUtc();
            libro.eliminado = 0;
            libro.syncPendiente = 1;

            // Libro y autores se guardan juntos: o se guarda todo o nada
            bd.runInTransaction(() -> {
                bd.libroDao().guardar(libro);
                sincronizarAutores(isbnLimpio, autores);
            });
        });
    }

    public void eliminar(String isbn, Resultado resultado)
    {
        ejecutar(resultado, () -> {
            exigir(bd.libroDao().contarPrestamosActivos(isbn) == 0,
                    "No se puede eliminar: el libro tiene préstamos sin devolver.");
            bd.libroDao().eliminar(isbn, Fechas.ahoraUtc());
        });
    }

    // Deja en la base exactamente los autores seleccionados
    private void sincronizarAutores(String isbn, List<String> idsSeleccionados)
    {
        String ahora = Fechas.ahoraUtc();
        Set<String> seleccion = new HashSet<>(idsSeleccionados);
        Set<String> yaExisten = new HashSet<>();

        for (LibroAutor relacion : bd.libroAutorDao().relacionesDeLibro(isbn))
        {
            yaExisten.add(relacion.idAutor);
            boolean debeEstar = seleccion.contains(relacion.idAutor);

            if (debeEstar && relacion.eliminado == 1)
            {
                // Estaba quitado y se vuelve a agregar
                relacion.eliminado = 0;
                relacion.actualizadoEn = ahora;
                relacion.syncPendiente = 1;
                bd.libroAutorDao().guardar(relacion);
            }
            else if (!debeEstar && relacion.eliminado == 0)
            {
                bd.libroAutorDao().quitar(isbn, relacion.idAutor, ahora);
            }
        }

        for (String idAutor : seleccion)
        {
            if (!yaExisten.contains(idAutor))
            {
                LibroAutor nueva = new LibroAutor();
                nueva.isbn = isbn;
                nueva.idAutor = idAutor;
                nueva.actualizadoEn = ahora;
                nueva.eliminado = 0;
                nueva.syncPendiente = 1;
                bd.libroAutorDao().guardar(nueva);
            }
        }
    }

    public void importarPortada(Uri uri, ResultadoArchivo resultado)
    {
        importar(resultado, () -> Archivos.importarPortada(contexto, uri));
    }

    public void importarPdf(Uri uri, ResultadoArchivo resultado)
    {
        importar(resultado, () -> Archivos.importarPdf(contexto, uri));
    }

    private interface Importacion
    {
        String ejecutar() throws Exception;
    }

    // Copiar archivos es trabajo pesado: va en segundo plano
    // Copiar archivos o validar permisos: va en segundo plano
    private void importar(ResultadoArchivo resultado, Importacion importacion)
    {
        BaseDatos.EJECUTOR.execute(() -> {
            String nombre = null;
            String error = null;
            try
            {
                nombre = importacion.ejecutar();
            }
            catch (ReglaException | ArchivoException e)
            {
                error = e.getMessage();
            }
            catch (Exception e)
            {
                Log.e("Repositorio", "No se pudo completar la operación", e);
                error = "No se pudo leer el archivo.";
            }
            final String nombreFinal = nombre;
            final String errorFinal = error;
            HiloPrincipal.ejecutar(() -> resultado.alTerminar(nombreFinal, errorFinal));
        });
    }

    // Si puede leer, devuelve el nombre del archivo PDF del libro
    public void autorizarLectura(String claveUsuario, boolean esAdministrador,
                                 String isbn, ResultadoArchivo resultado)
    {
        importar(resultado, () -> {
            Libro libro = bd.libroDao().obtener(isbn);
            exigir(libro != null && libro.eliminado == 0, "El libro no existe.");

            if (!esAdministrador)
            {
                exigir(claveUsuario != null
                                && bd.prestamoDao().contarActivosDeUsuarioYLibro(claveUsuario, isbn) > 0,
                        "Solo puedes leer este libro mientras tengas el préstamo sin devolver.");
            }
            return libro.pdf;
        });
    }

    // Baja el PDF del servidor si todavía no está en el teléfono
    public void descargarPdf(String nombre, ResultadoArchivo resultado) {
        importar(resultado, () -> {
            try
            {
                Descargas.pdf(contexto, nombre);
            }
            catch (java.io.IOException e)
            {
                throw new ArchivoException(
                        "No se pudo descargar el PDF. Revisa tu conexión a internet.");
            }
            catch (SesionVencidaException e)
            {
                throw new ArchivoException(
                        "Tu sesión en el servidor venció. Cierra sesión e inicia de nuevo con internet.");
            }
            return nombre;
        });
    }
}