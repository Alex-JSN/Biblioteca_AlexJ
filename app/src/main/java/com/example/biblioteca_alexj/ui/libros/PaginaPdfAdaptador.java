package com.example.biblioteca_alexj.ui.libros;

import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.pdf.PdfRenderer;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class PaginaPdfAdaptador extends RecyclerView.Adapter<PaginaPdfAdaptador.Fila>
{
    private final PdfRenderer renderer;
    private final ParcelFileDescriptor descriptor;
    private final int anchoPx;
    private final int total;

    // Un solo hilo: PdfRenderer solo admite una página abierta a la vez
    private final ExecutorService hilo = Executors.newSingleThreadExecutor();
    private final Handler principal = new Handler(Looper.getMainLooper());
    private volatile boolean cerrado = false;

    public PaginaPdfAdaptador(PdfRenderer renderer, ParcelFileDescriptor descriptor, int anchoPx)
    {
        this.renderer = renderer;
        this.descriptor = descriptor;
        this.anchoPx = anchoPx;
        this.total = renderer.getPageCount();
    }

    @Override
    public int getItemCount()
    {
        return total;
    }

    @NonNull
    @Override
    public Fila onCreateViewHolder(@NonNull ViewGroup padre, int tipo)
    {
        ImageView imagen = new ImageView(padre.getContext());
        RecyclerView.LayoutParams parametros = new RecyclerView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        parametros.setMargins(0, 0, 0, 8);
        imagen.setLayoutParams(parametros);
        imagen.setAdjustViewBounds(true);
        imagen.setBackgroundColor(Color.WHITE);
        return new Fila(imagen);
    }

    @Override
    public void onBindViewHolder(@NonNull Fila fila, int posicion)
    {
        fila.imagen.setImageDrawable(null);
        fila.imagen.setMinimumHeight((int) (anchoPx * 1.414f));   // alto aproximado (A4) mientras carga
        fila.posicionPedida = posicion;

        hilo.execute(() -> {
            if (cerrado)
            {
                return;
            }
            Bitmap bitmap = dibujar(posicion);
            if (bitmap == null)
            {
                return;
            }
            principal.post(() -> {
                // Si la fila ya se reutilizó para otra página, el resultado se descarta
                if (!cerrado && fila.posicionPedida == posicion)
                {
                    fila.imagen.setMinimumHeight(0);
                    fila.imagen.setImageBitmap(bitmap);
                }
            });
        });
    }

    @Override
    public void onViewRecycled(@NonNull Fila fila)
    {
        fila.posicionPedida = -1;
        fila.imagen.setImageDrawable(null);
    }

    private Bitmap dibujar(int posicion)
    {
        try (PdfRenderer.Page pagina = renderer.openPage(posicion))
        {
            int alto = Math.max(1, Math.round(anchoPx * pagina.getHeight() / (float) pagina.getWidth()));
            Bitmap bitmap = Bitmap.createBitmap(anchoPx, alto, Bitmap.Config.ARGB_8888);
            bitmap.eraseColor(Color.WHITE);
            pagina.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
            return bitmap;
        }
        catch (Exception e)
        {
            Log.e("LectorPdf", "No se pudo dibujar la página " + posicion, e);
            return null;
        }
    }

    // El cierre también va por el hilo de dibujado, para no cerrar a mitad de una página
    public void cerrar()
    {
        cerrado = true;
        hilo.execute(() -> {
            try
            {
                renderer.close();
                descriptor.close();
            }
            catch (IOException e)
            {
                Log.e("LectorPdf", "Error al cerrar el PDF", e);
            }
        });
        hilo.shutdown();
    }

    static class Fila extends RecyclerView.ViewHolder
    {
        final ImageView imagen;
        int posicionPedida = -1;

        Fila(@NonNull ImageView imagen)
        {
            super(imagen);
            this.imagen = imagen;
        }
    }
}