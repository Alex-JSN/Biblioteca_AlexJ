package com.example.biblioteca_alexj.ui.editoriales;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.entidad.Editorial;
import com.example.biblioteca_alexj.util.Pendiente;

public class EditorialAdaptador extends ListAdapter<Editorial, EditorialAdaptador.Fila>
{
    public interface Escuchador
    {
        void alEditar(Editorial editorial);
        void alEliminar(Editorial editorial);
    }

    private static final DiffUtil.ItemCallback<Editorial> DIFERENCIAS = new DiffUtil.ItemCallback<Editorial>()
    {
        @Override
        public boolean areItemsTheSame(@NonNull Editorial a, @NonNull Editorial b)
        {
            return a.idEditorial.equals(b.idEditorial);
        }

        @Override
        public boolean areContentsTheSame(@NonNull Editorial a, @NonNull Editorial b)
        {
            return a.editorial.equals(b.editorial)
                    && a.actualizadoEn.equals(b.actualizadoEn)
                    && a.syncPendiente == b.syncPendiente;
        }
    };

    private final Escuchador escuchador;

    public EditorialAdaptador(Escuchador escuchador)
    {
        super(DIFERENCIAS);
        this.escuchador = escuchador;
    }

    @NonNull
    @Override
    public Fila onCreateViewHolder(@NonNull ViewGroup padre, int tipo)
    {
        View vista = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_editorial, padre, false);
        return new Fila(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull Fila fila, int posicion)
    {
        Editorial editorial = getItem(posicion);
        fila.tvNombre.setText(editorial.editorial);
        Pendiente.marcar(fila.tvNombre, editorial.syncPendiente == 1);
        fila.btnEditar.setOnClickListener(v -> escuchador.alEditar(editorial));
        fila.btnEliminar.setOnClickListener(v -> escuchador.alEliminar(editorial));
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