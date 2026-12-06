package com.example.biblioteca_alexj.ui.autores;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.entidad.Autor;
import com.example.biblioteca_alexj.util.Pendiente;

import java.util.Objects;

public class AutorAdaptador extends ListAdapter<Autor, AutorAdaptador.Fila>
{
    public interface Escuchador
    {
        void alEditar(Autor autor);
        void alEliminar(Autor autor);
    }

    private static final DiffUtil.ItemCallback<Autor> DIFERENCIAS =
            new DiffUtil.ItemCallback<Autor>()
            {
                @Override
                public boolean areItemsTheSame(@NonNull Autor a, @NonNull Autor b)
                {
                    return a.idAutor.equals(b.idAutor);
                }

                @Override
                public boolean areContentsTheSame(@NonNull Autor a, @NonNull Autor b)
                {
                    return a.nombre.equals(b.nombre)
                            && a.paterno.equals(b.paterno)
                            && Objects.equals(a.materno, b.materno)
                            && a.actualizadoEn.equals(b.actualizadoEn)
                            && a.syncPendiente == b.syncPendiente;
                }
            };

    private final Escuchador escuchador;

    public AutorAdaptador(Escuchador escuchador)
    {
        super(DIFERENCIAS);
        this.escuchador = escuchador;
    }

    @NonNull
    @Override
    public Fila onCreateViewHolder(@NonNull ViewGroup padre, int tipo)
    {
        View vista = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_autor, padre, false);
        return new Fila(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull Fila fila, int posicion)
    {
        Autor autor = getItem(posicion);
        String materno = autor.materno == null ? "" : " " + autor.materno;
        fila.tvNombre.setText(autor.nombre + " " + autor.paterno + materno);
        Pendiente.marcar(fila.tvNombre, autor.syncPendiente == 1);
        fila.btnEditar.setOnClickListener(v -> escuchador.alEditar(autor));
        fila.btnEliminar.setOnClickListener(v -> escuchador.alEliminar(autor));
    }

    static class Fila extends RecyclerView.ViewHolder
    {
        final TextView tvNombre;
        final View btnEditar;
        final View btnEliminar;

        Fila(@NonNull View vista)
        {
            super(vista);
            tvNombre = vista.findViewById(R.id.tvNombre);
            btnEditar = vista.findViewById(R.id.btnEditar);
            btnEliminar = vista.findViewById(R.id.btnEliminar);
        }
    }
}