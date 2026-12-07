package com.example.biblioteca_alexj.ui.catalogo;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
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
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.load.model.LazyHeaders;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.remoto.ClienteApi;
import com.example.biblioteca_alexj.datos.remoto.dto.LibroCatalogo;
import com.example.biblioteca_alexj.util.SesionUsuario;

import java.io.File;
import java.util.Objects;

public class CatalogoAdaptador extends ListAdapter<LibroCatalogo, CatalogoAdaptador.Fila>
{
    private static final int ANCHO_MINIATURA = 240;
    private static final int ALTO_MINIATURA = 320;
    private static final int ANCHO_DETALLE = 420;
    private static final int ALTO_DETALLE = 570;

    private Boolean administrador;
    private final Escuchador escuchador;

    public interface Escuchador
    {
        void alSeleccionar(LibroCatalogo libro);
    }

    private static final DiffUtil.ItemCallback<LibroCatalogo> DIFERENCIAS =
            new DiffUtil.ItemCallback<LibroCatalogo>()
            {
                @Override
                public boolean areItemsTheSame(@NonNull LibroCatalogo a, @NonNull LibroCatalogo b)
                {
                    return Objects.equals(a.isbn, b.isbn);
                }

                @Override
                public boolean areContentsTheSame(@NonNull LibroCatalogo a, @NonNull LibroCatalogo b)
                {
                    return Objects.equals(a.titulo, b.titulo) &&
                            Objects.equals(a.edicion, b.edicion) &&
                            Objects.equals(a.editorial, b.editorial) &&
                            Objects.equals(a.portada, b.portada) &&
                            Objects.equals(a.estado, b.estado) &&
                            Objects.equals(a.idSolicitud, b.idSolicitud) &&
                            Objects.equals(a.motivo, b.motivo) &&
                            Objects.equals(a.fechaVencimiento, b.fechaVencimiento) &&
                            Objects.equals(obtenerArchivo(a), obtenerArchivo(b)) &&
                            estadoActualizado(a) == estadoActualizado(b);
                }
            };

    public CatalogoAdaptador(Escuchador escuchador)
    {
        super(DIFERENCIAS);
        this.escuchador = escuchador;
        setStateRestorationPolicy(RecyclerView.Adapter.StateRestorationPolicy.PREVENT_WHEN_EMPTY);
    }

    @NonNull
    @Override
    public Fila onCreateViewHolder(@NonNull ViewGroup padre, int tipo)
    {
        if (administrador == null)
        {
            administrador = new SesionUsuario(padre.getContext()).esAdministrador();
        }

        View vista = LayoutInflater.from(padre.getContext())
                .inflate(R.layout.item_libro_catalogo, padre, false);
        return new Fila(vista);
    }

    @Override
    public void onBindViewHolder(@NonNull Fila fila, int posicion)
    {
        LibroCatalogo libro = getItem(posicion);

        fila.tvTitulo.setText(libro.titulo);
        fila.tvIsbn.setText("ISBN: " + libro.isbn);

        boolean tieneEdicion = libro.edicion != null && !libro.edicion.trim().isEmpty();
        fila.tvEdicion.setVisibility(tieneEdicion ? View.VISIBLE : View.GONE);
        fila.tvEdicion.setText(tieneEdicion ? libro.edicion : "");

        mostrarEstado(fila, libro);

        cargarImagenLocal(
                fila.ivPortada,
                obtenerArchivo(libro),
                ANCHO_MINIATURA,
                ALTO_MINIATURA
        );

        fila.itemView.setOnClickListener(v -> {
            int posicionActual = fila.getBindingAdapterPosition();
            if (posicionActual != RecyclerView.NO_POSITION)
            {
                escuchador.alSeleccionar(getItem(posicionActual));
            }
        });
    }

    private static File obtenerArchivo(LibroCatalogo libro)
    {
        if (libro instanceof CatalogoRepositorio.LibroLocal)
        {
            return ((CatalogoRepositorio.LibroLocal) libro).archivoPortada;
        }
        return null;
    }

    private static boolean estadoActualizado(LibroCatalogo libro)
    {
        return libro instanceof CatalogoRepositorio.LibroLocal &&
                ((CatalogoRepositorio.LibroLocal) libro).estadoActualizado;
    }

    private void mostrarEstado(Fila fila, LibroCatalogo libro)
    {
        Context contexto = fila.itemView.getContext();

        if (Boolean.TRUE.equals(administrador))
        {
            fila.contenedorEstado.setVisibility(View.GONE);
            fila.tvVencimiento.setVisibility(View.GONE);
            return;
        }

        fila.contenedorEstado.setVisibility(View.VISIBLE);

        boolean actualizado = estadoActualizado(libro);
        int color = colorEstado(contexto, actualizado ? libro.estado : "");
        String descripcion = libro.estadoVisible();

        fila.tvEstado.setText(actualizado ? descripcion : "Último estado: " + descripcion);
        fila.tvEstado.setTextColor(color);

        GradientDrawable indicador = new GradientDrawable();
        indicador.setShape(GradientDrawable.OVAL);
        indicador.setColor(color);
        fila.indicadorEstado.setBackground(indicador);

        boolean mostrarVencimiento = libro.tienePrestamoVigente() &&
                libro.fechaVencimiento != null &&
                !libro.fechaVencimiento.isEmpty();

        fila.tvVencimiento.setVisibility(mostrarVencimiento ? View.VISIBLE : View.GONE);
        fila.tvVencimiento.setText(
                mostrarVencimiento
                        ? "Vence: " + fechaVisible(libro.fechaVencimiento)
                        : ""
        );
    }

    private static void cargarImagenLocal(ImageView imagen, File archivo, int ancho, int alto)
    {
        if (!contextoValido(imagen))
        {
            return;
        }

        if (archivo == null)
        {
            limpiarPortada(imagen);
            imagen.setImageResource(android.R.drawable.ic_menu_gallery);
            return;
        }

        Glide.with(imagen)
                .load(archivo)
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                .skipMemoryCache(false)
                .override(ancho, alto)
                .fitCenter()
                .dontAnimate()
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_gallery)
                .into(imagen);
    }

    public static void cargarPortada(ImageView imagen, String portada)
    {
        if (!contextoValido(imagen))
        {
            return;
        }

        File archivo = CatalogoAlmacenLocal.archivoPortada(imagen.getContext(), portada);

        if (archivo != null && archivo.isFile() && archivo.length() > 0)
        {
            cargarImagenLocal(imagen, archivo, ANCHO_DETALLE, ALTO_DETALLE);
            return;
        }

        SesionUsuario sesion = new SesionUsuario(imagen.getContext());
        String token = sesion.token();

        if (!sesion.haySesion() ||
                token == null ||
                token.isEmpty() ||
                !CatalogoAlmacenLocal.portadaValida(portada))
        {
            cargarImagenLocal(imagen, null, ANCHO_DETALLE, ALTO_DETALLE);
            return;
        }

        GlideUrl url = new GlideUrl(
                ClienteApi.URL_BASE + "catalogo/portada/" + Uri.encode(portada),
                new LazyHeaders.Builder()
                        .addHeader("Authorization", "Bearer " + token)
                        .build()
        );

        Glide.with(imagen)
                .load(url)
                .diskCacheStrategy(DiskCacheStrategy.NONE)
                .skipMemoryCache(true)
                .override(ANCHO_DETALLE, ALTO_DETALLE)
                .fitCenter()
                .dontAnimate()
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_gallery)
                .into(imagen);
    }

    private static int colorEstado(Context contexto, String estado)
    {
        boolean oscuro = (contexto.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;

        switch (estado == null ? "" : estado)
        {
            case "vigente":
                return Color.parseColor(oscuro ? "#86EFAC" : "#237A48");
            case "pendiente":
            case "procesando":
                return Color.parseColor(oscuro ? "#FCD687" : "#946200");
            case "rechazada":
                return Color.parseColor(oscuro ? "#FFB4AB" : "#B3261E");
            case "disponible":
                return colorTema(
                        contexto,
                        androidx.appcompat.R.attr.colorPrimary,
                        oscuro ? Color.WHITE : Color.DKGRAY
                );
            default:
                return colorTema(
                        contexto,
                        com.google.android.material.R.attr.colorOnSurfaceVariant,
                        oscuro ? Color.LTGRAY : Color.GRAY
                );
        }
    }

    private static int colorTema(Context contexto, int atributo, int alternativo)
    {
        android.content.res.TypedArray colores = contexto.obtainStyledAttributes(new int[]{atributo});
        try
        {
            return colores.getColor(0, alternativo);
        }
        finally
        {
            colores.recycle();
        }
    }

    private static String fechaVisible(String fecha)
    {
        if (fecha == null)
        {
            return "";
        }

        if (fecha.matches("\\d{4}-\\d{2}-\\d{2}"))
        {
            return fecha.substring(8, 10) + "/" + fecha.substring(5, 7) + "/" + fecha.substring(0, 4);
        }

        return fecha;
    }

    private static boolean contextoValido(ImageView imagen)
    {
        if (imagen == null)
        {
            return false;
        }

        Context contexto = imagen.getContext();

        while (contexto instanceof ContextWrapper)
        {
            if (contexto instanceof Activity)
            {
                Activity actividad = (Activity) contexto;
                return !actividad.isDestroyed() && !actividad.isFinishing();
            }

            Context base = ((ContextWrapper) contexto).getBaseContext();
            if (base == null || base == contexto)
            {
                break;
            }
            contexto = base;
        }

        return true;
    }

    public static void limpiarPortada(ImageView imagen)
    {
        if (imagen == null)
        {
            return;
        }

        Glide.with(imagen.getContext().getApplicationContext()).clear(imagen);
    }

    @Override
    public void onViewRecycled(@NonNull Fila fila)
    {
        limpiarPortada(fila.ivPortada);
        fila.itemView.setOnClickListener(null);
        super.onViewRecycled(fila);
    }

    static class Fila extends RecyclerView.ViewHolder
    {
        final ImageView ivPortada;
        final TextView tvTitulo;
        final TextView tvIsbn;
        final TextView tvEdicion;
        final TextView tvEstado;
        final TextView tvVencimiento;
        final View indicadorEstado;
        final View contenedorEstado;

        Fila(@NonNull View vista)
        {
            super(vista);
            ivPortada = vista.findViewById(R.id.ivPortada);
            tvTitulo = vista.findViewById(R.id.tvTitulo);
            tvIsbn = vista.findViewById(R.id.tvIsbn);
            tvEdicion = vista.findViewById(R.id.tvEdicion);
            tvEstado = vista.findViewById(R.id.tvEstadoLibro);
            tvVencimiento = vista.findViewById(R.id.tvVencimientoLibro);
            indicadorEstado = vista.findViewById(R.id.indicadorEstadoLibro);
            contenedorEstado = vista.findViewById(R.id.contenedorEstadoLibro);
        }
    }
}
