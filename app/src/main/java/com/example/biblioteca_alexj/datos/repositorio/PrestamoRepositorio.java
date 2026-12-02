package com.example.biblioteca_alexj.datos.repositorio;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.biblioteca_alexj.datos.local.consulta.PrestamoDetalle;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.datos.local.entidad.Prestamo;
import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.util.Fechas;

import java.util.List;
import java.util.UUID;

public class PrestamoRepositorio extends RepositorioBase
{

    public PrestamoRepositorio(Context contexto)
    {
        super(contexto);
    }

    public LiveData<List<Prestamo>> listar()
    {
        return bd.prestamoDao().listar();
    }

    public LiveData<List<PrestamoDetalle>> listarDetalle()
    {
        return bd.prestamoDao().listarDetalle();
    }

    public LiveData<List<PrestamoDetalle>> listarDetallePorUsuario(String claveUsuario)
    {
        return bd.prestamoDao().listarDetallePorUsuario(claveUsuario);
    }

    public void prestar(String claveUsuario, String isbn, Resultado resultado)
    {
        ejecutar(resultado, () -> {
            exigir(claveUsuario != null, "Selecciona un usuario.");
            exigir(isbn != null, "Selecciona un libro.");

            Usuario usuario = bd.usuarioDao().obtener(claveUsuario);
            exigir(usuario != null && usuario.eliminado == 0, "El usuario no existe.");

            Libro libro = bd.libroDao().obtener(isbn);
            exigir(libro != null && libro.eliminado == 0, "El libro no existe.");

            exigir(bd.prestamoDao().contarActivosDeUsuarioYLibro(claveUsuario, isbn) == 0,
                    "Este usuario ya tiene este libro sin devolver.");

            Prestamo prestamo = new Prestamo();
            prestamo.idPrestamo = UUID.randomUUID().toString();
            prestamo.salida = Fechas.hoy();
            prestamo.devolucion = null;
            prestamo.actualizadoEn = Fechas.ahoraUtc();
            prestamo.eliminado = 0;
            prestamo.syncPendiente = 1;
            prestamo.claveUsuario = claveUsuario;
            prestamo.isbn = isbn;
            bd.prestamoDao().guardar(prestamo);
        });
    }

    public void devolver(String idPrestamo, Resultado resultado)
    {
        ejecutar(resultado, () -> {
            Prestamo prestamo = bd.prestamoDao().obtener(idPrestamo);
            exigir(prestamo != null && prestamo.eliminado == 0, "El préstamo no existe.");
            exigir(prestamo.devolucion == null, "Este préstamo ya fue devuelto.");

            String hoy = Fechas.hoy();
            exigir(hoy.compareTo(prestamo.salida) >= 0,
                    "La devolución no puede ser anterior a la fecha de salida.");

            bd.prestamoDao().registrarDevolucion(idPrestamo, hoy, Fechas.ahoraUtc());
        });
    }

    public void eliminar(String idPrestamo, Resultado resultado)
    {
        ejecutar(resultado, () -> bd.prestamoDao().eliminar(idPrestamo, Fechas.ahoraUtc()));
    }
}