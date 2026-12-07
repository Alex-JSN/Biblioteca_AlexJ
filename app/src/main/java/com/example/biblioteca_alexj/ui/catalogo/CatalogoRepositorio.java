package com.example.biblioteca_alexj.ui.catalogo;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.biblioteca_alexj.datos.remoto.ClienteApi;
import com.example.biblioteca_alexj.datos.remoto.dto.LibroCatalogo;
import com.example.biblioteca_alexj.datos.remoto.dto.RespuestaCatalogo;
import com.example.biblioteca_alexj.util.SesionUsuario;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public final class CatalogoRepositorio
{
    private static final String TAG = "CatalogoRepositorio";
    private static final long MAX_JSON = 5L * 1024 * 1024;
    private static final long MAX_PORTADA = 2L * 1024 * 1024;

    private static final OkHttpClient HTTP = new OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .callTimeout(45, TimeUnit.SECONDS)
            .followRedirects(false)
            .followSslRedirects(false)
            .build();

    private final Context contexto;
    private final String clave;
    private final String token;
    private final CatalogoAlmacenLocal almacen;
    private final Handler principal = new Handler(Looper.getMainLooper());
    private final ExecutorService ejecutorDatos = Executors.newSingleThreadExecutor();
    private final ExecutorService ejecutorPortadas = Executors.newFixedThreadPool(2);
    private final Set<Call> peticiones = ConcurrentHashMap.newKeySet();
    private volatile boolean cerrado;

    public interface Escuchador
    {
        void alRecibirCatalogo(List<LibroCatalogo> libros, boolean actualizado);
        void alRecibirPortada(String nombre);
        void alError(String mensaje, boolean accesoDenegado);
    }

    public static final class LibroLocal extends LibroCatalogo
    {
        public final transient File archivoPortada;
        public final transient boolean estadoActualizado;

        public LibroLocal(LibroCatalogo origen, File archivoPortada, boolean estadoActualizado)
        {
            this.isbn = origen.isbn;
            this.titulo = origen.titulo;
            this.edicion = origen.edicion;
            this.editorial = origen.editorial;
            this.portada = origen.portada;
            this.estado = origen.estado;
            this.idSolicitud = origen.idSolicitud;
            this.fechaVencimiento = origen.fechaVencimiento;
            this.motivo = origen.motivo;
            this.archivoPortada = archivoPortada;
            this.estadoActualizado = estadoActualizado;
        }
    }

    public CatalogoRepositorio(Context contexto, String clave, String token)
    {
        this.contexto = contexto.getApplicationContext();
        this.clave = clave;
        this.token = token;
        this.almacen = new CatalogoAlmacenLocal(this.contexto, clave, token);
    }

    public void cargar(boolean leerLocal, Escuchador escuchador)
    {
        if (cerrado)
        {
            return;
        }

        ejecutorDatos.execute(() -> {
            if (!sesionValida())
            {
                return;
            }

            if (leerLocal)
            {
                List<LibroCatalogo> locales;
                synchronized (CatalogoAlmacenLocal.class)
                {
                    locales = almacen.leer();
                }

                if (locales != null)
                {
                    List<LibroCatalogo> resultado = prepararLibros(locales, false);
                    publicar(() -> escuchador.alRecibirCatalogo(resultado, false));
                }
            }

            Call llamada = null;

            try
            {
                Request solicitud = crearPeticion(ClienteApi.URL_BASE + "catalogo");
                llamada = registrar(solicitud);

                try (Response respuesta = llamada.execute())
                {
                    if (!sesionValida())
                    {
                        return;
                    }

                    if (respuesta.code() == 401 || respuesta.code() == 403)
                    {
                        synchronized (CatalogoAlmacenLocal.class)
                        {
                            almacen.borrarCatalogo();
                        }

                        publicar(() -> escuchador.alError("Tu sesión no es válida. Inicia sesión nuevamente.", true));
                        return;
                    }

                    ResponseBody cuerpo = respuesta.body();
                    if (!respuesta.isSuccessful() || cuerpo == null)
                    {
                        throw new IOException("HTTP " + respuesta.code());
                    }

                    byte[] datos = leerBytes(cuerpo.byteStream(), MAX_JSON);
                    RespuestaCatalogo catalogo = ClienteApi.gson().fromJson(
                            new String(datos, StandardCharsets.UTF_8),
                            RespuestaCatalogo.class
                    );

                    if (catalogo == null || catalogo.libros == null)
                    {
                        throw new IOException("Respuesta inválida del catálogo.");
                    }

                    List<LibroCatalogo> libros = validarLibros(catalogo.libros);

                    synchronized (CatalogoAlmacenLocal.class)
                    {
                        if (!sesionValida())
                        {
                            return;
                        }

                        try
                        {
                            almacen.guardar(libros);
                        }
                        catch (IOException error)
                        {
                            Log.w(TAG, "No se pudo guardar el catálogo local.", error);
                        }
                    }

                    List<LibroCatalogo> resultado = prepararLibros(libros, true);
                    publicar(() -> escuchador.alRecibirCatalogo(resultado, true));

                    descargarPortadas(resultado, escuchador);
                }
            }
            catch (Exception error)
            {
                if (!cerrado && sesionValida())
                {
                    Log.w(TAG, "No se pudo actualizar el catálogo.", error);
                    publicar(() -> escuchador.alError("No se pudo actualizar el catálogo. Comprueba tu conexión a Internet.", false));
                }
            }
            finally
            {
                if (llamada != null)
                {
                    peticiones.remove(llamada);
                }
            }
        });
    }

    private List<LibroCatalogo> validarLibros(List<LibroCatalogo> libros)
    {
        List<LibroCatalogo> resultado = new ArrayList<>();
        Set<String> identificadores = new HashSet<>();

        for (LibroCatalogo libro : libros)
        {
            if (libro == null ||
                    libro.isbn == null ||
                    libro.titulo == null ||
                    !identificadores.add(libro.isbn))
            {
                continue;
            }
            resultado.add(libro);
        }

        return resultado;
    }

    private List<LibroCatalogo> prepararLibros(List<LibroCatalogo> libros, boolean actualizado)
    {
        List<LibroCatalogo> resultado = new ArrayList<>();

        for (LibroCatalogo libro : validarLibros(libros))
        {
            File portada = null;
            if (almacen.existePortada(libro.portada))
            {
                portada = CatalogoAlmacenLocal.archivoPortada(contexto, libro.portada);
            }
            resultado.add(new LibroLocal(libro, portada, actualizado));
        }

        return resultado;
    }

    private void descargarPortadas(List<LibroCatalogo> libros, Escuchador escuchador)
    {
        Set<String> programadas = new HashSet<>();

        for (LibroCatalogo libro : libros)
        {
            if (cerrado)
            {
                return;
            }

            String nombre = libro.portada;
            if (!CatalogoAlmacenLocal.portadaValida(nombre) ||
                    !programadas.add(nombre) ||
                    almacen.existePortada(nombre))
            {
                continue;
            }

            ejecutorPortadas.execute(() -> descargarPortada(nombre, escuchador));
        }
    }

    private void descargarPortada(String nombre, Escuchador escuchador)
    {
        if (!sesionValida())
        {
            return;
        }

        if (almacen.existePortada(nombre))
        {
            publicar(() -> escuchador.alRecibirPortada(nombre));
            return;
        }

        Call llamada = null;

        try
        {
            Request solicitud = crearPeticion(ClienteApi.URL_BASE + "catalogo/portada/" + Uri.encode(nombre));
            llamada = registrar(solicitud);

            try (Response respuesta = llamada.execute())
            {
                ResponseBody cuerpo = respuesta.body();
                if (!respuesta.isSuccessful() || cuerpo == null)
                {
                    return;
                }

                byte[] datos = leerBytes(cuerpo.byteStream(), MAX_PORTADA);

                synchronized (CatalogoAlmacenLocal.class)
                {
                    if (!sesionValida())
                    {
                        return;
                    }

                    try (InputStream entrada = new ByteArrayInputStream(datos))
                    {
                        almacen.guardarPortada(nombre, entrada);
                    }
                }

                publicar(() -> escuchador.alRecibirPortada(nombre));
            }
        }
        catch (Exception error)
        {
            if (!cerrado)
            {
                Log.w(TAG, "No se pudo descargar una portada.", error);
            }
        }
        finally
        {
            if (llamada != null)
            {
                peticiones.remove(llamada);
            }
        }
    }

    private Request crearPeticion(String url)
    {
        return new Request.Builder()
                .url(url)
                .header("Authorization", "Bearer " + token)
                .get()
                .build();
    }

    private Call registrar(Request solicitud) throws IOException
    {
        Call llamada = HTTP.newCall(solicitud);
        peticiones.add(llamada);

        if (cerrado)
        {
            llamada.cancel();
            peticiones.remove(llamada);
            throw new IOException("Repositorio cerrado.");
        }

        return llamada;
    }

    private boolean sesionValida()
    {
        if (cerrado)
        {
            return false;
        }

        SesionUsuario sesion = new SesionUsuario(contexto);
        return sesion.haySesion() &&
                Objects.equals(clave, sesion.claveUsuario()) &&
                Objects.equals(token, sesion.token());
    }

    private void publicar(Runnable tarea)
    {
        if (!cerrado)
        {
            principal.post(() -> {
                if (!cerrado)
                {
                    tarea.run();
                }
            });
        }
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

    public void cerrar()
    {
        cerrado = true;
        for (Call llamada : peticiones)
        {
            llamada.cancel();
        }
        peticiones.clear();
        ejecutorDatos.shutdownNow();
        ejecutorPortadas.shutdownNow();
        principal.removeCallbacksAndMessages(null);
    }
}
