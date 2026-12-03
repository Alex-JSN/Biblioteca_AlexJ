package com.example.biblioteca_alexj.ui.libros;

import android.graphics.pdf.PdfRenderer;
import android.os.Bundle;
import android.os.ParcelFileDescriptor;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.BaseDatos;
import com.example.biblioteca_alexj.datos.repositorio.LibroRepositorio;
import com.example.biblioteca_alexj.util.Archivos;
import com.example.biblioteca_alexj.util.HiloPrincipal;
import com.example.biblioteca_alexj.util.SesionUsuario;

import java.io.File;
import java.io.IOException;

public class LectorPdfActivity extends AppCompatActivity
{
    public static final String EXTRA_ISBN = "isbn";
    private RecyclerView rv;
    private ProgressBar progreso;
    private TextView tvPagina;
    private PaginaPdfAdaptador adaptador;
    private LibroRepositorio repositorio;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        SesionUsuario sesion = new SesionUsuario(this);
        String isbn = getIntent().getStringExtra(EXTRA_ISBN);
        if (!sesion.haySesion() || isbn == null)
        {
            finish();
            return;
        }

        setContentView(R.layout.activity_lector_pdf);

        TextView tvTitulo = findViewById(R.id.tvTitulo);
        tvPagina = findViewById(R.id.tvPagina);
        progreso = findViewById(R.id.progreso);
        rv = findViewById(R.id.rvPaginas);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recycler, int dx, int dy) {
                actualizarPagina();
            }
        });

        repositorio = new LibroRepositorio(this);
        repositorio.observar(isbn).observe(this, libro -> {
            if (libro != null)
            {
                tvTitulo.setText(libro.titulo);
            }
        });

        // Primero se comprueba el permiso; solo entonces se abre el archivo
        repositorio.autorizarLectura(sesion.claveUsuario(), sesion.esAdministrador(), isbn,
                (nombrePdf, error) -> {
                    if (error != null)
                    {
                        avisarYCerrar(error);
                    }
                    else
                    {
                        abrir(nombrePdf);
                    }
                });
    }

    private void abrir(String nombrePdf)
    {
        File archivo = Archivos.pdf(this, nombrePdf);
        if (archivo.exists())
        {
            abrirArchivo(archivo);
            return;
        }

        // El PDF todavía no está en el teléfono: se descarga ahora
        Toast.makeText(this, "Descargando el libro...", Toast.LENGTH_SHORT).show();
        repositorio.descargarPdf(nombrePdf, (nombre, error) -> {
            if (error != null)
            {
                avisarYCerrar(error);
            }
            else
            {
                abrirArchivo(archivo);
            }
        });
    }

    private void abrirArchivo(File archivo)
    {
        int ancho = getResources().getDisplayMetrics().widthPixels;

        // Abrir el PDF lee el archivo: se hace en segundo plano
        BaseDatos.EJECUTOR.execute(() -> {
            ParcelFileDescriptor descriptor = null;
            PdfRenderer renderer = null;
            try
            {
                descriptor = ParcelFileDescriptor.open(archivo, ParcelFileDescriptor.MODE_READ_ONLY);
                renderer = new PdfRenderer(descriptor);   // falla con PDF protegidos con contraseña
            }
            catch (Exception e)
            {
                Log.e("LectorPdf", "No se pudo abrir el PDF", e);
                cerrarSilencioso(descriptor);
                HiloPrincipal.ejecutar(() -> avisarYCerrar("No se pudo abrir el PDF."));
                return;
            }

            final ParcelFileDescriptor descriptorFinal = descriptor;
            final PdfRenderer rendererFinal = renderer;
            HiloPrincipal.ejecutar(() -> {
                if (isDestroyed())
                {
                    rendererFinal.close();
                    cerrarSilencioso(descriptorFinal);
                    return;
                }
                adaptador = new PaginaPdfAdaptador(rendererFinal, descriptorFinal, ancho);
                rv.setAdapter(adaptador);
                progreso.setVisibility(View.GONE);
                actualizarPagina();
            });
        });
    }

    private void actualizarPagina()
    {
        if (adaptador == null)
        {
            return;
        }
        LinearLayoutManager manager = (LinearLayoutManager) rv.getLayoutManager();
        int primera = manager == null ? -1 : manager.findFirstVisibleItemPosition();
        if (primera >= 0)
        {
            tvPagina.setText("Página " + (primera + 1) + " de " + adaptador.getItemCount());
        }
    }

    private void avisarYCerrar(String mensaje)
    {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
        finish();
    }

    private static void cerrarSilencioso(ParcelFileDescriptor descriptor)
    {
        if (descriptor != null)
        {
            try
            {
                descriptor.close();
            }
            catch (IOException ignorado)
            {
                // no hay nada más que hacer
            }
        }
    }

    @Override
    protected void onDestroy()
    {
        super.onDestroy();
        if (adaptador != null)
        {
            adaptador.cerrar();
        }
    }
}