package com.example.biblioteca_alexj.datos.repositorio;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.biblioteca_alexj.datos.local.consulta.PrestamoDetalle;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.datos.local.entidad.Prestamo;
import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.util.Fechas;
import com.example.biblioteca_alexj.util.SesionUsuario;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public class PrestamoRepositorio extends RepositorioBase
{
    private final Context contexto;

    public PrestamoRepositorio(Context contexto)
    {
        super(contexto);
        this.contexto = contexto.getApplicationContext();
    }

    public LiveData<List<Prestamo>> listar()
    {
        return bd.prestamoDao().listar();
    }

    public LiveData<List<Prestamo>> listarPorUsuario(String claveUsuario)
    {
        return bd.prestamoDao().listarPorUsuario(claveUsuario);
    }

    public LiveData<List<PrestamoDetalle>> listarDetalle()
    {
        return bd.prestamoDao().listarDetalle();
    }

    public LiveData<List<PrestamoDetalle>> listarDetallePorUsuario(String claveUsuario)
    {
        return bd.prestamoDao().listarDetallePorUsuario(claveUsuario);
    }

    public LiveData<List<PrestamoDetalle>> buscar(String texto)
    {
        String consulta = limpiar(texto);
        if (consulta.isEmpty())
        {
            return listarDetalle();
        }
        return bd.prestamoDao().buscarDetalle(consulta);
    }

    public LiveData<List<PrestamoDetalle>> buscarDeUsuario(String claveUsuario, String texto)
    {
        String consulta = limpiar(texto);
        if (consulta.isEmpty())
        {
            return listarDetallePorUsuario(claveUsuario);
        }
        return bd.prestamoDao().buscarDetallePorUsuario(claveUsuario, consulta);
    }

    public LiveData<Prestamo> observar(String idPrestamo)
    {
        return bd.prestamoDao().observar(idPrestamo);
    }

    public void prestar(String claveUsuario, String isbn, Resultado resultado)
    {
        guardar(null, claveUsuario, isbn, Fechas.hoy(), null, resultado);
    }

    public void guardar(String idPrestamo, String claveUsuario, String isbn, String salida, String devolucion, Resultado resultado)
    {
        ejecutar(resultado, () -> {
            SesionUsuario sesion = new SesionUsuario(contexto);
            exigir(sesion.haySesion() && sesion.esAdministrador(), "Operación exclusiva del administrador.");

            bd.runInTransaction(() -> {
                exigir(claveUsuario != null && !claveUsuario.trim().isEmpty(), "Selecciona un usuario.");
                Usuario usuario = bd.usuarioDao().obtener(claveUsuario);
                exigir(usuario != null && usuario.eliminado == 0, "El usuario no existe.");

                exigir(isbn != null && !isbn.trim().isEmpty(), "Selecciona un libro.");
                Libro libro = bd.libroDao().obtener(isbn);
                exigir(libro != null && libro.eliminado == 0, "El libro no existe.");

                String hoy = Fechas.hoy();
                exigir(fechaValida(salida), "La fecha de salida no es válida.");
                exigir(salida.compareTo(hoy) <= 0, "La fecha de salida no puede ser futura.");

                if (devolucion != null)
                {
                    exigir(fechaValida(devolucion), "La fecha de devolución no es válida.");
                    exigir(devolucion.compareTo(salida) >= 0, "La devolución no puede ser anterior a la salida.");
                    exigir(devolucion.compareTo(hoy) <= 0, "La devolución no puede ser futura.");
                }

                Prestamo prestamo;
                if (idPrestamo == null)
                {
                    prestamo = new Prestamo();
                    prestamo.idPrestamo = UUID.randomUUID().toString();
                }
                else
                {
                    prestamo = bd.prestamoDao().obtener(idPrestamo);
                    exigir(prestamo != null && prestamo.eliminado == 0, "El préstamo no existe.");
                }

                if (devolucion == null)
                {
                    int activos = bd.prestamoDao().contarActivosExcepto(claveUsuario, isbn, prestamo.idPrestamo);
                    exigir(activos == 0, "El usuario ya tiene este libro sin devolver.");
                }

                prestamo.claveUsuario = claveUsuario;
                prestamo.isbn = isbn;
                prestamo.salida = salida;
                prestamo.devolucion = devolucion;
                prestamo.actualizadoEn = Fechas.ahoraUtc();
                prestamo.eliminado = 0;
                prestamo.syncPendiente = 1;

                bd.prestamoDao().guardar(prestamo);
            });
        });
    }

    public void devolver(String idPrestamo, Resultado resultado)
    {
        ejecutar(resultado, () -> {
            SesionUsuario sesion = new SesionUsuario(contexto);
            exigir(sesion.haySesion(), "Debes iniciar sesión.");

            bd.runInTransaction(() -> {
                Prestamo prestamo = bd.prestamoDao().obtener(idPrestamo);
                exigir(prestamo != null && prestamo.eliminado == 0, "El préstamo no existe.");

                exigir(sesion.esAdministrador() || Objects.equals(sesion.claveUsuario(), prestamo.claveUsuario),
                        "No tienes permiso para devolver este préstamo.");
                exigir(prestamo.devolucion == null, "Este préstamo ya fue devuelto.");

                String hoy = Fechas.hoy();
                exigir(hoy.compareTo(prestamo.salida) >= 0, "La devolución no puede ser anterior a la salida.");

                bd.prestamoDao().registrarDevolucion(idPrestamo, hoy, Fechas.ahoraUtc());
            });
        });
    }

    public void eliminar(String idPrestamo, Resultado resultado)
    {
        ejecutar(resultado, () -> {
            SesionUsuario sesion = new SesionUsuario(contexto);
            exigir(sesion.haySesion() && sesion.esAdministrador(), "Operación exclusiva del administrador.");
            bd.prestamoDao().eliminar(idPrestamo, Fechas.ahoraUtc());
        });
    }

    private static boolean fechaValida(String fecha)
    {
        if (fecha == null || !fecha.matches("\\d{4}-\\d{2}-\\d{2}"))
        {
            return false;
        }

        SimpleDateFormat formato = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        formato.setLenient(false);
        ParsePosition posicion = new ParsePosition(0);
        Date resultado = formato.parse(fecha, posicion);
        return resultado != null && posicion.getIndex() == fecha.length();
    }
}
