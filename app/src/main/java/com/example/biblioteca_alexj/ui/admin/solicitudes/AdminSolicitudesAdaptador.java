
package com.example.biblioteca_alexj.ui.admin.solicitudes;

import android.content.res.Configuration;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.remoto.dto.SolicitudPrestamo;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Objects;
import java.util.TimeZone;

public class AdminSolicitudesAdaptador extends
        ListAdapter<SolicitudPrestamo,
                AdminSolicitudesAdaptador.Fila>
{
    public interface Escuchador
    {
        void alAprobar(SolicitudPrestamo solicitud);

        void alRechazar(SolicitudPrestamo solicitud);
    }

    private final Escuchador escuchador;

    private boolean ocupado;

    private static final DiffUtil.ItemCallback<SolicitudPrestamo>
            DIFERENCIAS =
            new DiffUtil.ItemCallback<SolicitudPrestamo>()
            {
                @Override
                public boolean areItemsTheSame(
                        @NonNull SolicitudPrestamo a,
                        @NonNull SolicitudPrestamo b)
                {
                    return Objects.equals(
                            a.idSolicitud,
                            b.idSolicitud
                    );
                }

                @Override
                public boolean areContentsTheSame(
                        @NonNull SolicitudPrestamo a,
                        @NonNull SolicitudPrestamo b)
                {
                    return Objects.equals(a.estado, b.estado) &&
                            Objects.equals(a.titulo, b.titulo) &&
                            Objects.equals(a.isbn, b.isbn) &&
                            Objects.equals(a.nombreUsuario, b.nombreUsuario) &&
                            Objects.equals(a.claveUsuario, b.claveUsuario) &&
                            Objects.equals(a.fechaSolicitud, b.fechaSolicitud) &&
                            Objects.equals(a.fechaResolucion, b.fechaResolucion) &&
                            Objects.equals(a.motivo, b.motivo);
                }
            };

    public AdminSolicitudesAdaptador(
            Escuchador escuchador)
    {
        super(DIFERENCIAS);

        this.escuchador = escuchador;
    }

    @NonNull
    @Override
    public Fila onCreateViewHolder(
            @NonNull ViewGroup padre,
            int tipo)
    {
        return new Fila(
                LayoutInflater.from(padre.getContext())
                        .inflate(
                                R.layout.item_solicitud_admin,
                                padre,
                                false
                        )
        );
    }

    @Override
    public void onBindViewHolder(
            @NonNull Fila fila,
            int posicion)
    {
        SolicitudPrestamo solicitud =
                getItem(posicion);

        fila.titulo.setText(solicitud.titulo);

        fila.usuario.setText(
                solicitud.nombreUsuario
        );

        fila.clave.setText(
                "Clave: " + solicitud.claveUsuario
        );

        fila.isbn.setText(
                "ISBN: " + solicitud.isbn
        );

        String fechas =
                "Solicitado: " +
                        fechaVisible(solicitud.fechaSolicitud);

        if (solicitud.fechaResolucion != null)
        {
            fechas += "\nResuelto: " +
                    fechaVisible(solicitud.fechaResolucion);
        }

        fila.fecha.setText(fechas);

        fila.estado.setText(
                solicitud.estadoVisible()
        );

        fila.estado.setTextColor(
                colorEstado(fila.itemView, solicitud.estado)
        );

        boolean tieneMotivo =
                solicitud.motivo != null &&
                        !solicitud.motivo.trim().isEmpty();

        fila.motivo.setVisibility(
                tieneMotivo ? View.VISIBLE : View.GONE
        );

        fila.motivo.setText(
                tieneMotivo
                        ? "Motivo: " + solicitud.motivo
                        : ""
        );

        fila.acciones.setVisibility(
                solicitud.puedeAprobarse()
                        ? View.VISIBLE
                        : View.GONE
        );

        fila.aprobar.setText(
                solicitud.estaProcesando()
                        ? "Reintentar"
                        : "Aprobar"
        );

        fila.rechazar.setVisibility(
                solicitud.estaPendiente()
                        ? View.VISIBLE
                        : View.GONE
        );

        fila.aprobar.setEnabled(!ocupado);

        fila.rechazar.setEnabled(!ocupado);

        fila.aprobar.setOnClickListener(v -> {

            int p = fila.getBindingAdapterPosition();

            if (!ocupado &&
                    p != RecyclerView.NO_POSITION)
            {
                escuchador.alAprobar(getItem(p));
            }
        });

        fila.rechazar.setOnClickListener(v -> {

            int p = fila.getBindingAdapterPosition();

            if (!ocupado &&
                    p != RecyclerView.NO_POSITION)
            {
                escuchador.alRechazar(getItem(p));
            }
        });
    }

    public void establecerOcupado(boolean ocupado)
    {
        this.ocupado = ocupado;

        notifyItemRangeChanged(
                0,
                getItemCount()
        );
    }

    public static int colorEstado(
            View vista,
            String estado)
    {
        boolean oscuro =
                (vista.getResources()
                        .getConfiguration()
                        .uiMode &
                        Configuration.UI_MODE_NIGHT_MASK)
                        == Configuration.UI_MODE_NIGHT_YES;

        if ("pendiente".equals(estado) ||
                "procesando".equals(estado))
        {
            return Color.parseColor(
                    oscuro ? "#FCD687" : "#946200"
            );
        }

        if ("aprobada".equals(estado))
        {
            return Color.parseColor(
                    oscuro ? "#86EFAC" : "#237A48"
            );
        }

        if ("rechazada".equals(estado))
        {
            return Color.parseColor(
                    oscuro ? "#FFB4AB" : "#B3261E"
            );
        }

        return Color.parseColor(
                oscuro ? "#C7C2CC" : "#66616B"
        );
    }

    private String fechaVisible(String fecha)
    {
        if (fecha == null || fecha.isEmpty())
        {
            return "";
        }

        try
        {
            SimpleDateFormat entrada =
                    new SimpleDateFormat(
                            "yyyy-MM-dd HH:mm:ss",
                            Locale.ROOT
                    );

            entrada.setTimeZone(
                    TimeZone.getTimeZone("UTC")
            );

            Date instante = entrada.parse(
                    fecha.length() >= 19
                            ? fecha.substring(0, 19)
                            : fecha
            );

            SimpleDateFormat salida =
                    new SimpleDateFormat(
                            "dd/MM/yyyy HH:mm",
                            Locale.getDefault()
                    );

            return instante == null
                    ? fecha
                    : salida.format(instante);
        }
        catch (Exception e)
        {
            return fecha;
        }
    }

    static class Fila extends RecyclerView.ViewHolder
    {
        final TextView titulo;
        final TextView usuario;
        final TextView clave;
        final TextView isbn;
        final TextView fecha;
        final TextView estado;
        final TextView motivo;

        final View acciones;

        final MaterialButton aprobar;
        final MaterialButton rechazar;

        Fila(@NonNull View vista)
        {
            super(vista);

            titulo = vista.findViewById(
                    R.id.tvTituloSolicitud
            );

            usuario = vista.findViewById(
                    R.id.tvUsuarioSolicitud
            );

            clave = vista.findViewById(
                    R.id.tvClaveSolicitud
            );

            isbn = vista.findViewById(
                    R.id.tvIsbnSolicitud
            );

            fecha = vista.findViewById(
                    R.id.tvFechaSolicitud
            );

            estado = vista.findViewById(
                    R.id.tvEstadoSolicitud
            );

            motivo = vista.findViewById(
                    R.id.tvMotivoSolicitud
            );

            acciones = vista.findViewById(
                    R.id.accionesSolicitud
            );

            aprobar = vista.findViewById(
                    R.id.btnAprobarSolicitud
            );

            rechazar = vista.findViewById(
                    R.id.btnRechazarSolicitud
            );
        }
    }
}
