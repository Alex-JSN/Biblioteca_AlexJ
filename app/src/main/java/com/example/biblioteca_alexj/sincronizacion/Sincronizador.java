package com.example.biblioteca_alexj.sincronizacion;

import android.content.Context;
import android.text.TextUtils;
import android.util.Log;

import com.example.biblioteca_alexj.datos.local.BaseDatos;
import com.example.biblioteca_alexj.datos.local.entidad.Autor;
import com.example.biblioteca_alexj.datos.local.entidad.Editorial;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.datos.local.entidad.LibroAutor;
import com.example.biblioteca_alexj.datos.local.entidad.Prestamo;
import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.datos.remoto.ClienteApi;
import com.example.biblioteca_alexj.datos.remoto.ErrorApi;
import com.example.biblioteca_alexj.datos.remoto.ServicioApi;
import com.example.biblioteca_alexj.datos.remoto.dto.CuerpoPush;
import com.example.biblioteca_alexj.datos.remoto.dto.RespuestaPull;
import com.example.biblioteca_alexj.datos.remoto.dto.RespuestaPush;
import com.example.biblioteca_alexj.datos.remoto.dto.SolicitudDevolucion;
import com.example.biblioteca_alexj.datos.remoto.dto.UsuarioPush;
import com.example.biblioteca_alexj.util.AlmacenSeguro;
import com.example.biblioteca_alexj.util.Archivos;
import com.example.biblioteca_alexj.util.SesionUsuario;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.locks.ReentrantLock;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;
import retrofit2.Response;

public class Sincronizador
{
    private static final String TAG = "Sync";
    private static final String DESDE_INICIAL = "1970-01-01 00:00:01";
    private static final int MAX_POR_TABLA = 500;   // el servidor acepta hasta 500 por tabla y envío
    private static final String MENSAJE_SESION_VENCIDA =
            "Tu sesión en el servidor venció. Cierra sesión e inicia de nuevo con internet para seguir sincronizando.";

    // Evita que dos sincronizaciones corran a la vez
    private static final ReentrantLock CERROJO = new ReentrantLock();

    public static class ResultadoSync
    {
        public boolean reintentar;   // true si conviene volver a intentarlo más tarde
        public String mensaje;
    }

    // El servidor explicó por qué rechaza la petición (400, 403, 413...): reintentar igual no sirve
    private static class ErrorServidor extends Exception
    {
        ErrorServidor(String mensaje)
        {
            super(mensaje);
        }
    }

    // Se ejecuta SIEMPRE en segundo plano
    public static ResultadoSync ejecutar(Context contexto)
    {
        ResultadoSync resultado = new ResultadoSync();
        Context app = contexto.getApplicationContext();
        SesionUsuario sesion = new SesionUsuario(app);

        if (!sesion.haySesion())
        {
            resultado.mensaje = "No hay una sesión iniciada.";
            return resultado;
        }
        if (sesion.token() == null)
        {
            resultado.mensaje = MENSAJE_SESION_VENCIDA;
            registrar(sesion, resultado.mensaje);
            return resultado;
        }
        if (!CERROJO.tryLock())
        {
            resultado.mensaje = "Ya hay una sincronización en curso.";
            return resultado;
        }

        try
        {
            List<String> avisos = new ArrayList<>();
            BaseDatos bd = BaseDatos.obtener(app);
            ServicioApi api = ClienteApi.servicio(app);
            boolean admin = sesion.esAdministrador();

            if (admin)
            {
                subirArchivos(app, bd, api, sesion, avisos);   // 1) archivos primero
                enviarCambios(bd, api, avisos);                // 2) luego los datos
            }
            else
            {
                devolverComoAlumno(bd, api, avisos);           // el alumno solo envía devoluciones
            }
            recibirCambios(app, bd, api, sesion);              // 3) y se recibe lo nuevo

            if (!admin)
            {
                limpiarPdfsSinPrestamo(app, bd, sesion.claveUsuario());
            }

            resultado.mensaje = avisos.isEmpty()
                    ? "Sincronizado correctamente."
                    : "Sincronizado con avisos: " + TextUtils.join(" | ", avisos);

        }
        catch (SesionVencidaException e)
        {
            sesion.invalidarToken();
            resultado.mensaje = MENSAJE_SESION_VENCIDA;
        }
        catch (IOException e)
        {
            Log.w(TAG, "Sin conexión o servidor no disponible: " + e.getMessage());
            resultado.reintentar = true;
            resultado.mensaje = "No se pudo conectar con el servidor. Se reintentará cuando haya internet.";
        }
        catch (ErrorServidor e)
        {
            resultado.mensaje = "El servidor rechazó la sincronización: " + e.getMessage();
        }
        catch (Exception e)
        {
            Log.e(TAG, "Error inesperado al sincronizar", e);
            resultado.mensaje = "Ocurrió un error inesperado al sincronizar.";
        }
        finally
        {
            CERROJO.unlock();
        }

        registrar(sesion, resultado.mensaje);
        return resultado;
    }

    /* ======================================================================
       Fase 1: subir los archivos que se crearon en este teléfono
       ====================================================================== */

    private static void subirArchivos(Context app, BaseDatos bd, ServicioApi api, SesionUsuario sesion, List<String> avisos) throws Exception
    {
        for (Libro libro : bd.libroDao().pendientes())
        {
            if (libro.eliminado == 1)
            {
                continue;
            }
            subirSiHaceFalta(app, api, sesion, false, libro.portada,
                    Archivos.portada(app, libro.portada), avisos);
            subirSiHaceFalta(app, api, sesion, true, libro.pdf,
                    archivoPdfParaSubir(app, libro), avisos);
        }
    }

    // El PDF se guarda en el teléfono como ISBN.pdf, pero en el servidor se llama como libro.pdf (UUID)
    private static File archivoPdfParaSubir(Context app, Libro libro)
    {
        File porIsbn = Archivos.pdfDeLibro(app, libro.isbn);
        if (porIsbn.isFile() && libro.pdf.equals(libro.pdfLocal))
        {
            return porIsbn;
        }
        return Archivos.pdf(app, libro.pdf);   // copia con el nombre antiguo, si todavía existe
    }

    private static void subirSiHaceFalta(Context app, ServicioApi api, SesionUsuario sesion, boolean esPdf, String nombre, File archivo, List<String> avisos) throws Exception
    {
        if (nombre == null || sesion.archivoSubido(nombre))
        {
            return;
        }
        if (!archivo.isFile())
        {
            return;   // no está en este teléfono: ya vino del servidor, no hay nada que subir
        }

        RequestBody parteNombre = RequestBody.create(nombre, MediaType.parse("text/plain; charset=utf-8"));
        RequestBody contenido = RequestBody.create(archivo,
                MediaType.parse(esPdf ? "application/pdf" : "image/jpeg"));
        MultipartBody.Part parteArchivo = MultipartBody.Part.createFormData("archivo", nombre, contenido);

        Response<ResponseBody> respuesta = (esPdf
                ? api.subirPdf(parteNombre, parteArchivo)
                : api.subirPortada(parteNombre, parteArchivo)).execute();

        if (respuesta.code() == 401)
        {
            throw new SesionVencidaException();
        }
        if (respuesta.code() >= 500)
        {
            throw new IOException("El servidor respondió " + respuesta.code());
        }
        if (respuesta.isSuccessful())
        {
            sesion.marcarArchivoSubido(nombre);   // 200 o 201: ya está en el servidor
            if (respuesta.body() != null)
            {
                respuesta.body().close();
            }
        }
        else
        {
            // Un archivo inválido no debe frenar todo lo demás: se avisa y se sigue
            String motivo = ErrorApi.mensaje(respuesta);
            Log.w(TAG, "No se pudo subir " + nombre + ": " + motivo);
            avisos.add((esPdf ? "PDF" : "portada") + ": " + motivo);
        }
    }

    /* ======================================================================
       Fase 2: enviar los cambios hechos en este teléfono
       ====================================================================== */

    private static void enviarCambios(BaseDatos bd, ServicioApi api, List<String> avisos) throws Exception
    {
        CuerpoPush cuerpo = new CuerpoPush();
        cuerpo.editoriales = primeros(bd.editorialDao().pendientes());
        cuerpo.autores = primeros(bd.autorDao().pendientes());
        cuerpo.libros = primeros(bd.libroDao().pendientes());
        cuerpo.librosAutores = primeros(bd.libroAutorDao().pendientes());
        cuerpo.prestamos = primeros(bd.prestamoDao().pendientes());

        // Los usuarios llevan su contraseña inicial (descifrada solo para enviarla por HTTPS)
        for (Usuario usuario : primeros(bd.usuarioDao().pendientes()))
        {
            String contrasena = usuario.contrasenaPendiente == null
                    ? null : AlmacenSeguro.descifrar(usuario.contrasenaPendiente);
            cuerpo.usuarios.add(new UsuarioPush(usuario, contrasena));
        }

        int total = cuerpo.editoriales.size() + cuerpo.autores.size() + cuerpo.libros.size()
                + cuerpo.librosAutores.size() + cuerpo.prestamos.size() + cuerpo.usuarios.size();
        if (total == 0)
        {
            return;
        }

        RespuestaPush respuesta = exigirExito(api.push(cuerpo).execute());

        // Lo que el servidor aceptó deja de estar pendiente
        for (String id : aceptados(respuesta, "editoriales"))
        {
            bd.editorialDao().marcarSincronizada(id);
        }
        for (String id : aceptados(respuesta, "autores"))
        {
            bd.autorDao().marcarSincronizado(id);
        }
        for (String id : aceptados(respuesta, "usuarios"))
        {
            bd.usuarioDao().marcarSincronizado(id);   // también borra la contraseña pendiente
        }
        for (String id : aceptados(respuesta, "libros"))
        {
            bd.libroDao().marcarSincronizado(id);
        }
        for (String id : aceptados(respuesta, "libros_autores"))
        {
            int corte = id.indexOf('|');           // el servidor lo identifica como "ISBN|IdAutor"
            if (corte > 0) {
                bd.libroAutorDao().marcarSincronizado(id.substring(0, corte), id.substring(corte + 1));
            }
        }
        for (String id : aceptados(respuesta, "prestamos"))
        {
            bd.prestamoDao().marcarSincronizado(id);
        }

        // Lo rechazado SIGUE pendiente: se reintenta en la próxima sincronización
        if (respuesta.rechazados != null && !respuesta.rechazados.isEmpty())
        {
            for (int i = 0; i < respuesta.rechazados.size(); i++)
            {
                RespuestaPush.Rechazo rechazo = respuesta.rechazados.get(i);
                Log.w(TAG, "Rechazado " + rechazo.tabla + " " + rechazo.id + ": " + rechazo.error);
                if (i < 3)
                {
                    avisos.add(rechazo.tabla + ": " + rechazo.error);
                }
            }
            if (respuesta.rechazados.size() > 3)
            {
                avisos.add("y " + (respuesta.rechazados.size() - 3) + " más");
            }
        }
    }

    // El alumno no puede usar /sync/push: sus devoluciones van por una ruta propia
    private static void devolverComoAlumno(BaseDatos bd, ServicioApi api, List<String> avisos) throws Exception
    {
        for (Prestamo prestamo : bd.prestamoDao().pendientes())
        {
            if (prestamo.eliminado == 1 || prestamo.devolucion == null)
            {
                continue;
            }

            Response<ResponseBody> respuesta =
                    api.devolverPrestamo(new SolicitudDevolucion(prestamo.idPrestamo)).execute();

            if (respuesta.code() == 401)
            {
                throw new SesionVencidaException();
            }
            if (respuesta.code() >= 500)
            {
                throw new IOException("El servidor respondió " + respuesta.code());
            }

            if (!respuesta.isSuccessful())
            {
                String motivo = ErrorApi.mensaje(respuesta);
                Log.w(TAG, "Devolución rechazada " + prestamo.idPrestamo + ": " + motivo);
                avisos.add("devolución: " + motivo);
            }
            else if (respuesta.body() != null)
            {
                respuesta.body().close();
            }

            // Aceptada o rechazada de forma definitiva: deja de estar pendiente.
            // El pull que sigue trae la versión del servidor, que es la que manda.
            bd.prestamoDao().marcarSincronizado(prestamo.idPrestamo);
        }
    }

    /* ======================================================================
       Fase 3: recibir lo que cambió en el servidor
       ====================================================================== */

    private static void recibirCambios(Context app, BaseDatos bd, ServicioApi api, SesionUsuario sesion) throws Exception
    {
        String desde = sesion.desdeSync() != null ? sesion.desdeSync() : DESDE_INICIAL;
        RespuestaPull pull = exigirExito(api.pull(desde).execute());

        // El límite de días del préstamo lo manda el servidor
        if (pull.diasPrestamo != null && pull.diasPrestamo > 0)
        {
            sesion.guardarDiasPrestamo(pull.diasPrestamo);
        }

        // Las portadas se bajan ANTES de guardar los libros: así ya existen cuando aparecen en la lista
        bajarPortadas(app, vacio(pull.libros));

        // Todo se guarda en una sola transacción: o entra completo o no entra nada
        bd.runInTransaction(() -> aplicar(bd, pull));

        // La marca de tiempo solo avanza si todo salió bien. Se restan 5 segundos de margen:
        // recibir un registro dos veces no daña nada (se guarda con Upsert).
        sesion.guardarDesdeSync(restarSegundos(pull.servidorAhora, 5));

        // Portadas que no se pudieron bajar en una sincronización anterior
        bajarPortadas(app, bd.libroDao().todos());
    }

    // Guarda lo recibido. El orden respeta las llaves foráneas.
    private static void aplicar(BaseDatos bd, RespuestaPull pull)
    {
        for (Editorial nueva : vacio(pull.editoriales))
        {
            Editorial local = bd.editorialDao().obtener(nueva.idEditorial);
            if (local != null && local.syncPendiente == 1)
            {
                continue;   // hay un cambio local que aún no se envió: no se pisa
            }
            nueva.syncPendiente = 0;
            bd.editorialDao().guardar(nueva);
        }
        for (Autor nueva : vacio(pull.autores))
        {
            Autor local = bd.autorDao().obtener(nueva.idAutor);
            if (local != null && local.syncPendiente == 1)
            {
                continue;
            }
            nueva.syncPendiente = 0;
            bd.autorDao().guardar(nueva);
        }
        for (Usuario nuevo : vacio(pull.usuarios))
        {
            Usuario local = bd.usuarioDao().obtener(nuevo.claveUsuario);
            if (local != null && local.syncPendiente == 1)
            {
                continue;
            }
            nuevo.syncPendiente = 0;
            bd.usuarioDao().guardar(nuevo);
        }
        for (Libro nuevo : vacio(pull.libros))
        {
            Libro local = bd.libroDao().obtener(nuevo.isbn);
            if (local != null && local.syncPendiente == 1)
            {
                continue;
            }
            nuevo.syncPendiente = 0;
            nuevo.pdfLocal = (local == null) ? null : local.pdfLocal;   // dato solo local: se conserva
            bd.libroDao().guardar(nuevo);
        }
        for (LibroAutor nueva : vacio(pull.librosAutores))
        {
            LibroAutor local = bd.libroAutorDao().obtener(nueva.isbn, nueva.idAutor);
            if (local != null && local.syncPendiente == 1)
            {
                continue;
            }
            nueva.syncPendiente = 0;
            bd.libroAutorDao().guardar(nueva);
        }
        for (Prestamo nuevo : vacio(pull.prestamos))
        {
            Prestamo local = bd.prestamoDao().obtener(nuevo.idPrestamo);
            if (local != null && local.syncPendiente == 1)
            {
                continue;
            }
            nuevo.syncPendiente = 0;
            bd.prestamoDao().guardar(nuevo);
        }
    }

    private static void bajarPortadas(Context app, List<Libro> libros) throws Exception
    {
        int intentos = 0;
        for (Libro libro : libros)
        {
            if (libro.eliminado == 1 || Archivos.portada(app, libro.portada).isFile())
            {
                continue;
            }
            if (intentos++ >= 40)
            {
                break;   // lo que falte se baja en la próxima sincronización
            }
            try
            {
                Descargas.portada(app, libro.portada);
            }
            catch (SesionVencidaException | IOException e)
            {
                throw e;   // sin sesión o sin red no tiene caso seguir
            }
            catch (Exception e)
            {
                Log.w(TAG, "No se pudo bajar la portada " + libro.portada + ": " + e.getMessage());
            }
        }
    }

    // Un alumno solo conserva el PDF de los libros que tiene prestados sin devolver
    private static void limpiarPdfsSinPrestamo(Context app, BaseDatos bd, String claveUsuario)
    {
        for (Libro libro : bd.libroDao().todos())
        {
            if (bd.prestamoDao().contarActivosDeUsuarioYLibro(claveUsuario, libro.isbn) > 0)
            {
                continue;   // todavía lo tiene prestado
            }

            File porIsbn = Archivos.pdfDeLibro(app, libro.isbn);
            if (porIsbn.isFile())
            {
                porIsbn.delete();
            }
            File antiguo = Archivos.pdf(app, libro.pdf);   // copia con el nombre antiguo (UUID)
            if (antiguo.isFile())
            {
                antiguo.delete();
            }
            if (libro.pdfLocal != null)
            {
                bd.libroDao().guardarRutaPdf(libro.isbn, null);
            }
        }
    }

    /* ======================================================================
       Ayudas
       ====================================================================== */

    private static <T> T exigirExito(Response<T> respuesta) throws Exception
    {
        if (respuesta.code() == 401)
        {
            throw new SesionVencidaException();
        }
        if (respuesta.code() >= 500)
        {
            throw new IOException("El servidor respondió " + respuesta.code());
        }
        if (!respuesta.isSuccessful())
        {
            throw new ErrorServidor(ErrorApi.mensaje(respuesta));
        }
        if (respuesta.body() == null)
        {
            throw new IOException("Respuesta vacía del servidor.");
        }
        return respuesta.body();
    }

    private static <T> List<T> primeros(List<T> lista)
    {
        return lista.size() > MAX_POR_TABLA ? new ArrayList<>(lista.subList(0, MAX_POR_TABLA)) : lista;
    }

    private static <T> List<T> vacio(List<T> lista)
    {
        return lista == null ? Collections.<T>emptyList() : lista;
    }

    private static List<String> aceptados(RespuestaPush respuesta, String tabla)
    {
        if (respuesta.aceptados == null || respuesta.aceptados.get(tabla) == null)
        {
            return Collections.emptyList();
        }
        return respuesta.aceptados.get(tabla);
    }

    private static String restarSegundos(String marca, int segundos)
    {
        try
        {
            SimpleDateFormat formato = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US);
            formato.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date fecha = formato.parse(marca);
            return formato.format(new Date(fecha.getTime() - segundos * 1000L));
        }
        catch (Exception e)
        {
            return DESDE_INICIAL;   // ante la duda, la próxima vez se pide todo
        }
    }

    // Guarda el resultado con la hora local para mostrarlo en pantalla
    private static void registrar(SesionUsuario sesion, String mensaje)
    {
        String hora = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(new Date());
        sesion.guardarResultadoSync(hora + " — " + mensaje);
    }
}