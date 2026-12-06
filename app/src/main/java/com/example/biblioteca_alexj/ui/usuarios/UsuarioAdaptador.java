package com.example.biblioteca_alexj.ui.usuarios;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.util.Pendiente;

import java.util.Objects;

public class UsuarioAdaptador extends ListAdapter<Usuario, UsuarioAdaptador.Fila>
{
    public interface Escuchador
    {
        void alEditar(Usuario usuario);
        void alEliminar(Usuario usuario);
    }

    private static final DiffUtil.ItemCallback<Usuario> DIFERENCIAS =
            new DiffUtil.ItemCallback<Usuario>() {
                @Override
                public boolean areItemsTheSame(@NonNull Usuario a, @NonNull Usuario b)
                {
                    return a.claveUsuario.equals(b.claveUsuario);
                }

                @Override
                public boolean areContentsTheSame(@NonNull Usuario a, @NonNull Usuario b)
                {
                    return a.nombre.equals(b.nombre) && a.paterno.equals(b.paterno)
                            && Objects.equals(a.materno, b.materno)
                            && a.correo.equals(b.correo)
                            && a.tipoUsuario.equals(b.tipoUsuario)
                            && Objects.equals(a.telefono, b.telefono)
                            && a.actualizadoEn.equals(b.actualizadoEn)
                            && a.syncPendiente == b.syncPendiente;
                }
            };

    private final String claveActual;   // el administrador que está usando la app
    private final Escuchador escuchador;

    public UsuarioAdaptador(String claveActual, Escuchador escuchador)
    {
        super(DIFERENCIAS);
        this.claveActual = claveActual;
        this.escuchador = escuchador;
    }

    @NonNull
    @Override
    public Fila onCreateViewHolder(@NonNull ViewGroup padre, int tipo)
    {
        View vista = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_usuario, padre, false);
        return new Fila(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull Fila fila, int posicion)
    {
        Usuario usuario = getItem(posicion);

        String materno = usuario.materno == null ? "" : " " + usuario.materno;
        fila.tvNombre.setText(usuario.nombre + " " + usuario.paterno + materno);
        fila.tvDatos.setText(usuario.claveUsuario + " · "
                + ("administrador".equals(usuario.tipoUsuario) ? "Administrador" : "Alumno"));
        Pendiente.marcar(fila.tvDatos, usuario.syncPendiente == 1);
        fila.tvCorreo.setText(usuario.correo);

        if (usuario.telefono == null)
        {
            fila.tvTelefono.setVisibility(View.GONE);
        }
        else
        {
            fila.tvTelefono.setVisibility(View.VISIBLE);
            fila.tvTelefono.setText("Tel. " + usuario.telefono);
        }

        // Nadie puede eliminar su propia cuenta
        fila.btnEliminar.setVisibility(
                usuario.claveUsuario.equals(claveActual) ? View.GONE : View.VISIBLE);

        fila.btnEditar.setOnClickListener(v -> escuchador.alEditar(usuario));
        fila.btnEliminar.setOnClickListener(v -> escuchador.alEliminar(usuario));
    }

    static class Fila extends RecyclerView.ViewHolder
    {
        final TextView tvNombre;
        final TextView tvDatos;
        final TextView tvCorreo;
        final TextView tvTelefono;
        final View btnEditar;
        final View btnEliminar;

        Fila(@NonNull View vista)
        {
            super(vista);
            tvNombre = vista.findViewById(R.id.tvNombre);
            tvDatos = vista.findViewById(R.id.tvDatos);
            tvCorreo = vista.findViewById(R.id.tvCorreo);
            tvTelefono = vista.findViewById(R.id.tvTelefono);
            btnEditar = vista.findViewById(R.id.btnEditar);
            btnEliminar = vista.findViewById(R.id.btnEliminar);
        }
    }
}