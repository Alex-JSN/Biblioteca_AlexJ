package com.example.biblioteca_alexj.ui.libros;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.util.Archivos;
import com.example.biblioteca_alexj.util.Pendiente;

import java.util.Objects;

public class LibroAdaptador extends ListAdapter<Libro, LibroAdaptador.Fila>
{
    public interface Escuchador
    {
        void alAbrir(Libro libro);
    }

    private static final DiffUtil.ItemCallback<Libro> DIFERENCIAS =
            new DiffUtil.ItemCallback<Libro>()
            {
                @Override
                public boolean areItemsTheSame(@NonNull Libro a, @NonNull Libro b)
                {
                    return a.isbn.equals(b.isbn);
                }

                @Override
                public boolean areContentsTheSame(@NonNull Libro a, @NonNull Libro b)
                {
                    return a.titulo.equals(b.titulo)
                            && Objects.equals(a.edicion, b.edicion)
                            && a.portada.equals(b.portada)
                            && a.pdf.equals(b.pdf)
                            && a.actualizadoEn.equals(b.actualizadoEn)
                            && a.syncPendiente == b.syncPendiente;
                }
            };

    private final Escuchador escuchador;

    public LibroAdaptador(Escuchador escuchador)
    {
        super(DIFERENCIAS);
        this.escuchador = escuchador;
    }

    @NonNull
    @Override
    public Fila onCreateViewHolder(@NonNull ViewGroup padre, int tipo)
    {
        View vista = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_libro, padre, false);
        return new Fila(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull Fila fila, int posicion)
    {
        Libro libro = getItem(posicion);
        Context contexto = fila.itemView.getContext();

        fila.tvTitulo.setText(libro.titulo);
        fila.tvIsbn.setText("ISBN: " + libro.isbn);
        Pendiente.marcar(fila.tvIsbn, libro.syncPendiente == 1);
        if (libro.edicion == null)
        {
            fila.tvEdicion.setVisibility(View.GONE);
        }
        else
        {
            fila.tvEdicion.setVisibility(View.VISIBLE);
            fila.tvEdicion.setText(libro.edicion);
        }

        Glide.with(contexto)
                .load(Archivos.portada(contexto, libro.portada))
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_gallery)
                .into(fila.ivPortada);

        fila.itemView.setOnClickListener(v -> escuchador.alAbrir(libro));
    }

    static class Fila extends RecyclerView.ViewHolder
    {
        final ImageView ivPortada;
        final TextView tvTitulo;
        final TextView tvIsbn;
        final TextView tvEdicion;

        Fila(@NonNull View vista)
        {
            super(vista);
            ivPortada = vista.findViewById(R.id.ivPortada);
            tvTitulo = vista.findViewById(R.id.tvTitulo);
            tvIsbn = vista.findViewById(R.id.tvIsbn);
            tvEdicion = vista.findViewById(R.id.tvEdicion);
        }
    }
}