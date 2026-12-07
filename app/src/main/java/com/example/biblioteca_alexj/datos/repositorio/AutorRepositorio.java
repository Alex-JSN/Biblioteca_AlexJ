package com.example.biblioteca_alexj.datos.repositorio;

import android.content.Context;

import androidx.lifecycle.LiveData;

import com.example.biblioteca_alexj.datos.local.entidad.Autor;
import com.example.biblioteca_alexj.util.Fechas;

import java.util.List;
import java.util.UUID;

public class AutorRepositorio extends RepositorioBase
{
    public AutorRepositorio(Context contexto)
    {
        super(contexto);
    }

    public LiveData<List<Autor>> listar()
    {
        return bd.autorDao().listar();
    }

    public LiveData<List<Autor>> buscar(String texto)
    {
        String consulta = limpiar(texto);

        return consulta.isEmpty()
                ? listar()
                : bd.autorDao().buscar(consulta);
    }

    public void guardar(
            String id,
            String nombre,
            String paterno,
            String materno,
            Resultado resultado)
    {
        ejecutar(resultado, () -> {

            String nombreLimpio = limpiar(nombre);
            String paternoLimpio = limpiar(paterno);
            String maternoLimpio = limpiar(materno);

            exigir(!nombreLimpio.isEmpty() && nombreLimpio.length() <= 50,
                    "El nombre es obligatorio (máximo 50 caracteres).");

            exigir(!paternoLimpio.isEmpty() && paternoLimpio.length() <= 50,
                    "El apellido paterno es obligatorio (máximo 50 caracteres).");

            exigir(maternoLimpio.length() <= 50,
                    "El apellido materno no puede pasar de 50 caracteres.");

            Autor autor;

            if (id == null)
            {
                autor = new Autor();
                autor.idAutor = UUID.randomUUID().toString();
            }
            else
            {
                autor = bd.autorDao().obtener(id);
                exigir(autor != null, "El autor no existe.");
            }

            autor.nombre = nombreLimpio;
            autor.paterno = paternoLimpio;

            autor.materno = maternoLimpio.isEmpty()
                    ? null
                    : maternoLimpio;

            autor.actualizadoEn = Fechas.ahoraUtc();
            autor.eliminado = 0;
            autor.syncPendiente = 1;

            bd.autorDao().guardar(autor);
        });
    }

    public void eliminar(String id, Resultado resultado)
    {
        ejecutar(resultado, () -> {

            exigir(bd.autorDao().contarLibrosActivos(id) == 0,
                    "No se puede eliminar: el autor tiene libros activos.");

            bd.autorDao().eliminar(id, Fechas.ahoraUtc());
        });
    }
}