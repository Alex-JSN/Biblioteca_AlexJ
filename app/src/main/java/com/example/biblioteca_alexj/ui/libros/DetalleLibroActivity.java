package com.example.biblioteca_alexj.ui.libros;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.entidad.Autor;
import com.example.biblioteca_alexj.datos.repositorio.LibroRepositorio;
import com.example.biblioteca_alexj.util.Archivos;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class DetalleLibroActivity extends AppCompatActivity
{
    public static final String EXTRA_ISBN = "isbn";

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

        setContentView(R.layout.activity_detalle_libro);

        ImageView ivPortada = findViewById(R.id.ivPortada);
        TextView tvTitulo = findViewById(R.id.tvTitulo);
        TextView tvAutores = findViewById(R.id.tvAutores);
        TextView tvEditorial = findViewById(R.id.tvEditorial);
        TextView tvEdicion = findViewById(R.id.tvEdicion);
        TextView tvIsbn = findViewById(R.id.tvIsbn);
        TextView tvPdf = findViewById(R.id.tvPdf);

        LibroRepositorio repositorio = new LibroRepositorio(this);

        // Si el libro se elimina (o no existe), la pantalla se cierra sola
        repositorio.observar(isbn).observe(this, libro -> {
            if (libro == null)
            {
                finish();
                return;
            }
            tvTitulo.setText(libro.titulo);
            tvIsbn.setText("ISBN: " + libro.isbn);
            tvEdicion.setText(libro.edicion == null
                    ? "Edición: no indicada" : "Edición: " + libro.edicion);
            tvPdf.setText("PDF: " + Archivos.nombrePdfLocal(libro.isbn));

            Glide.with(this)
                    .load(Archivos.portada(this, libro.portada))
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .error(android.R.drawable.ic_menu_gallery)
                    .into(ivPortada);
        });

        repositorio.nombreEditorial(isbn).observe(this, nombre ->
                tvEditorial.setText("Editorial: " + (nombre == null ? "sin editorial" : nombre)));

        repositorio.autoresDeLibro(isbn).observe(this, autores -> {
            if (autores.isEmpty())
            {
                tvAutores.setText("Autores: sin autores registrados");
                return;
            }
            StringBuilder texto = new StringBuilder("Autores: ");
            for (int i = 0; i < autores.size(); i++)
            {
                Autor autor = autores.get(i);
                if (i > 0)
                {
                    texto.append(", ");
                }
                texto.append(autor.nombre).append(" ").append(autor.paterno);
                if (autor.materno != null)
                {
                    texto.append(" ").append(autor.materno);
                }
            }
            tvAutores.setText(texto.toString());
        });

        findViewById(R.id.btnAbrirPdf).setOnClickListener(v -> {
            Intent intent = new Intent(this, LectorPdfActivity.class);
            intent.putExtra(LectorPdfActivity.EXTRA_ISBN, isbn);
            startActivity(intent);
        });

        // Eliminar: solo para el administrador
        if (sesion.esAdministrador())
        {
            View btnEditar = findViewById(R.id.btnEditar);
            btnEditar.setVisibility(View.VISIBLE);
            btnEditar.setOnClickListener(v -> {
                Intent intent = new Intent(this, FormularioLibroActivity.class);
                intent.putExtra(FormularioLibroActivity.EXTRA_ISBN, isbn);
                startActivity(intent);
            });

            View btnEliminar = findViewById(R.id.btnEliminar);
            btnEliminar.setVisibility(android.view.View.VISIBLE);
            btnEliminar.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                    .setTitle("Eliminar libro")
                    .setMessage("¿Eliminar este libro?")
                    .setNegativeButton("Cancelar", null)
                    .setPositiveButton("Eliminar", (dialogo, cual) ->
                            repositorio.eliminar(isbn, (exito, mensaje) -> {
                                if (!exito) {
                                    Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
                                }
                            }))
                    .show());
        }
    }
}