package com.example.biblioteca_alexj.datos.repositorio;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.biblioteca_alexj.datos.local.entidad.Editorial;
import com.example.biblioteca_alexj.util.Fechas;

import java.util.List;
import java.util.UUID;

public class EditorialRepositorio extends RepositorioBase
{
    public EditorialRepositorio(Context contexto)
    {
        super(contexto);
    }

    public LiveData<List<Editorial>> listar()
    {
        return bd.editorialDao().listar();
    }

    public LiveData<List<Editorial>> buscar(String texto)
    {
        String consulta = limpiar(texto);

        return consulta.isEmpty()
                ? listar()
                : bd.editorialDao().buscar(consulta);
    }

    public void guardar(
            String id,
            String nombre,
            Resultado resultado)
    {
        ejecutar(resultado, () -> {

            String nombreLimpio = limpiar(nombre);

            exigir(!nombreLimpio.isEmpty(),
                    "El nombre de la editorial es obligatorio.");

            exigir(nombreLimpio.length() <= 100,
                    "El nombre no puede pasar de 100 caracteres.");

            Editorial editorial;

            if (id == null)
            {
                editorial = new Editorial();
                editorial.idEditorial = UUID.randomUUID().toString();
            }
            else
            {
                editorial = bd.editorialDao().obtener(id);
                exigir(editorial != null, "La editorial no existe.");
            }

            editorial.editorial = nombreLimpio;
            editorial.actualizadoEn = Fechas.ahoraUtc();
            editorial.eliminado = 0;
            editorial.syncPendiente = 1;

            bd.editorialDao().guardar(editorial);
        });
    }

    public void eliminar(String id, Resultado resultado)
    {
        ejecutar(resultado, () -> {

            exigir(bd.editorialDao().contarLibrosActivos(id) == 0,
                    "No se puede eliminar: la editorial tiene libros activos.");

            bd.editorialDao().eliminar(id, Fechas.ahoraUtc());
        });
    }
}