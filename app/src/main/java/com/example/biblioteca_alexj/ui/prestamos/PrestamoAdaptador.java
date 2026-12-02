package com.example.biblioteca_alexj.ui.prestamos;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.consulta.PrestamoDetalle;
import com.example.biblioteca_alexj.util.Fechas;

import java.util.Objects;

public class PrestamoAdaptador extends ListAdapter<PrestamoDetalle, PrestamoAdaptador.Fila>
{
    public interface Escuchador
    {
        void alDevolver(PrestamoDetalle prestamo);
        void alEliminar(PrestamoDetalle prestamo);
    }

    private static final DiffUtil.ItemCallback<PrestamoDetalle> DIFERENCIAS =
            new DiffUtil.ItemCallback<PrestamoDetalle>()
            {
                @Override
                public boolean areItemsTheSame(@NonNull PrestamoDetalle a, @NonNull PrestamoDetalle b)
                {
                    return a.idPrestamo.equals(b.idPrestamo);
                }

                @Override
                public boolean areContentsTheSame(@NonNull PrestamoDetalle a, @NonNull PrestamoDetalle b)
                {
                    return Objects.equals(a.titulo, b.titulo)
                            && Objects.equals(a.nombreUsuario, b.nombreUsuario)
                            && Objects.equals(a.salida, b.salida)
                            && Objects.equals(a.devolucion, b.devolucion);
                }
            };

    private final boolean modoAdmin;
    private final Escuchador escuchador;

    public PrestamoAdaptador(boolean modoAdmin, Escuchador escuchador)
    {
        super(DIFERENCIAS);
        this.modoAdmin = modoAdmin;
        this.escuchador = escuchador;
    }

    @NonNull
    @Override
    public Fila onCreateViewHolder(@NonNull ViewGroup padre, int tipo)
    {
        View vista = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_prestamo, padre, false);
        return new Fila(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull Fila fila, int posicion)
    {
        PrestamoDetalle prestamo = getItem(posicion);

        fila.tvTitulo.setText(prestamo.titulo);
        fila.tvFechas.setText("Salida: " + Fechas.mostrar(prestamo.salida));
        boolean pendiente = prestamo.devolucion == null;
        fila.tvEstado.setText(pendiente
                ? "Sin devolver"
                : "Devuelto el " + Fechas.mostrar(prestamo.devolucion));
        fila.tvEstado.setTextColor(pendiente ? 0xFFE65100 : 0xFF2E7D32);   // naranja / verde

        // Solo el administrador ve el usuario y los botones
        fila.tvUsuario.setVisibility(modoAdmin ? View.VISIBLE : View.GONE);
        fila.tvUsuario.setText("Usuario: " + prestamo.nombreUsuario
                + " (" + prestamo.claveUsuario + ")");

        fila.acciones.setVisibility(modoAdmin ? View.VISIBLE : View.GONE);
        fila.btnDevolver.setVisibility(prestamo.devolucion == null ? View.VISIBLE : View.GONE);
        fila.btnDevolver.setOnClickListener(v -> escuchador.alDevolver(prestamo));
        fila.btnEliminar.setOnClickListener(v -> escuchador.alEliminar(prestamo));
    }

    static class Fila extends RecyclerView.ViewHolder
    {
        final TextView tvTitulo;
        final TextView tvUsuario;
        final TextView tvFechas;
        final TextView tvEstado;
        final View acciones;
        final View btnDevolver;
        final View btnEliminar;

        Fila(@NonNull View vista)
        {
            super(vista);
            tvTitulo = vista.findViewById(R.id.tvTitulo);
            tvUsuario = vista.findViewById(R.id.tvUsuario);
            tvFechas = vista.findViewById(R.id.tvFechas);
            tvEstado = vista.findViewById(R.id.tvEstado);
            acciones = vista.findViewById(R.id.acciones);
            btnDevolver = vista.findViewById(R.id.btnDevolver);
            btnEliminar = vista.findViewById(R.id.btnEliminar);
        }
    }
}