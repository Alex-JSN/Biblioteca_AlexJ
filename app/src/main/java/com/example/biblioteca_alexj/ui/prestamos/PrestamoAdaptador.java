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
import com.example.biblioteca_alexj.util.Pendiente;
import com.example.biblioteca_alexj.util.SesionUsuario;

import java.util.Objects;

public class PrestamoAdaptador extends ListAdapter<PrestamoDetalle, PrestamoAdaptador.Fila>
{
    public interface Escuchador
    {
        void alDevolver(PrestamoDetalle prestamo);
        void alEliminar(PrestamoDetalle prestamo);
        void alEditar(PrestamoDetalle prestamo);
    }

    private static final DiffUtil.ItemCallback<PrestamoDetalle> DIFERENCIAS =
            new DiffUtil.ItemCallback<PrestamoDetalle>()
            {
                @Override
                public boolean areItemsTheSame(@NonNull PrestamoDetalle a, @NonNull PrestamoDetalle b)
                {
                    return Objects.equals(a.idPrestamo, b.idPrestamo);
                }

                @Override
                public boolean areContentsTheSame(@NonNull PrestamoDetalle a, @NonNull PrestamoDetalle b)
                {
                    return Objects.equals(a.titulo, b.titulo)
                            && Objects.equals(a.isbn, b.isbn)
                            && Objects.equals(a.claveUsuario, b.claveUsuario)
                            && Objects.equals(a.nombreUsuario, b.nombreUsuario)
                            && Objects.equals(a.salida, b.salida)
                            && Objects.equals(a.devolucion, b.devolucion)
                            && a.syncPendiente == b.syncPendiente;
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
        int dias = new SesionUsuario(fila.itemView.getContext()).diasPrestamo();

        boolean pendiente = prestamo.devolucion == null;
        boolean vencido = pendiente && prestamo.salida != null && Fechas.vencido(prestamo.salida, dias);

        fila.tvTitulo.setText(prestamo.titulo);
        fila.tvFechas.setText(
                "Salida: " + Fechas.mostrar(prestamo.salida)
                        + (pendiente ? "\nVence: " + Fechas.mostrar(Fechas.sumarDias(prestamo.salida, dias)) : "")
        );

        if (!pendiente)
        {
            fila.tvEstado.setText("Devuelto el " + Fechas.mostrar(prestamo.devolucion));
            fila.tvEstado.setTextColor(0xFF2E7D32);
        }
        else if (vencido)
        {
            fila.tvEstado.setText("Vencido: se devolverá al sincronizar");
            fila.tvEstado.setTextColor(0xFFC62828);
        }
        else
        {
            fila.tvEstado.setText("Sin devolver");
            fila.tvEstado.setTextColor(0xFFE65100);
        }

        Pendiente.marcar(fila.tvEstado, prestamo.syncPendiente == 1);

        fila.tvUsuario.setVisibility(modoAdmin ? View.VISIBLE : View.GONE);
        fila.tvUsuario.setText("Usuario: " + prestamo.nombreUsuario + "\nMatrícula: " + prestamo.claveUsuario);

        fila.acciones.setVisibility(modoAdmin || pendiente ? View.VISIBLE : View.GONE);
        fila.btnDevolver.setVisibility(pendiente ? View.VISIBLE : View.GONE);
        fila.btnEditar.setVisibility(modoAdmin ? View.VISIBLE : View.GONE);
        fila.btnEliminar.setVisibility(modoAdmin ? View.VISIBLE : View.GONE);

        fila.btnDevolver.setOnClickListener(v -> escuchador.alDevolver(prestamo));
        fila.btnEditar.setOnClickListener(v -> escuchador.alEditar(prestamo));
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
        final View btnEditar;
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
            btnEditar = vista.findViewById(R.id.btnEditar);
            btnEliminar = vista.findViewById(R.id.btnEliminar);
        }
    }
}