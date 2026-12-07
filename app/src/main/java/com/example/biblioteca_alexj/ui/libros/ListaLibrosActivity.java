package com.example.biblioteca_alexj.ui.libros;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.datos.repositorio.LibroRepositorio;
import com.example.biblioteca_alexj.util.ControladorBusqueda;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class ListaLibrosActivity extends AppCompatActivity
        implements LibroAdaptador.Escuchador
{
    private SesionUsuario sesion;
    private LibroRepositorio repositorio;
    private LibroAdaptador adaptador;
    private TextView tvVacio;
    private ControladorBusqueda<Libro> controladorBusqueda;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        sesion = new SesionUsuario(this);

        if (!sesion.haySesion())
        {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_lista_libros);

        repositorio = new LibroRepositorio(this);
        adaptador = new LibroAdaptador(this);
        tvVacio = findViewById(R.id.tvVacio);

        configurarEncabezado();
        configurarListado();
        configurarBotonNuevo();
        configurarBusqueda();
    }

    private void configurarEncabezado()
    {
        TextView tvTitulo = findViewById(R.id.tvTitulo);
        TextView tvSubtitulo = findViewById(R.id.tvSubtitulo);

        if (sesion.esAdministrador())
        {
            tvTitulo.setText("Libros");
            tvSubtitulo.setText("Administra los libros del catálogo");
        }
        else
        {
            tvTitulo.setText("Mis libros");
            tvSubtitulo.setText("Consulta los libros de tus préstamos");
        }
    }

    private void configurarListado()
    {
        RecyclerView rv = findViewById(R.id.rvLibros);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adaptador);
    }

    private void configurarBotonNuevo()
    {
        View fab = findViewById(R.id.fabNuevo);

        if (sesion.esAdministrador())
        {
            fab.setVisibility(View.VISIBLE);
            fab.setOnClickListener(v ->
                    startActivity(new Intent(this, FormularioLibroActivity.class))
            );
        }
        else
        {
            fab.setVisibility(View.GONE);
        }
    }

    private void configurarBusqueda()
    {
        TextInputLayout tilBuscar = findViewById(R.id.tilBuscar);
        TextInputEditText etBuscar = findViewById(R.id.etBuscar);

        tilBuscar.setHint("Buscar por título");
        tilBuscar.setStartIconDrawable(R.drawable.ic_buscar);

        controladorBusqueda = new ControladorBusqueda<>(
                this,
                etBuscar,
                texto -> sesion.esAdministrador()
                        ? repositorio.buscar(texto)
                        : repositorio.buscarDeUsuario(sesion.claveUsuario(), texto),
                (lista, texto) -> {
                    adaptador.submitList(lista);

                    if (lista.isEmpty())
                    {
                        tvVacio.setText(
                                texto.isEmpty()
                                        ? "No hay libros disponibles"
                                        : "No se encontraron libros"
                        );
                        tvVacio.setVisibility(View.VISIBLE);
                    }
                    else
                    {
                        tvVacio.setVisibility(View.GONE);
                    }
                }
        );
    }

    @Override
    public void alAbrir(Libro libro)
    {
        Intent intent = new Intent(this, DetalleLibroActivity.class);
        intent.putExtra(DetalleLibroActivity.EXTRA_ISBN, libro.isbn);
        startActivity(intent);
    }
}
