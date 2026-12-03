package com.example.biblioteca_alexj.ui.libros;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.LiveData;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.datos.repositorio.LibroRepositorio;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.textfield.TextInputEditText;

import java.util.List;

public class ListaLibrosActivity extends AppCompatActivity implements LibroAdaptador.Escuchador
{
    private SesionUsuario sesion;
    private LibroRepositorio repositorio;
    private LibroAdaptador adaptador;
    private TextView tvVacio;
    private LiveData<List<Libro>> fuente;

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

        TextView tvTitulo = findViewById(R.id.tvTitulo);
        tvTitulo.setText(sesion.esAdministrador() ? "Libros" : "Mis libros");

        RecyclerView rv = findViewById(R.id.rvLibros);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adaptador);

        if (sesion.esAdministrador())
        {
            View fab = findViewById(R.id.fabNuevo);
            fab.setVisibility(View.VISIBLE);
            fab.setOnClickListener(v ->
                    startActivity(new Intent(this, FormularioLibroActivity.class)));
        }

        TextInputEditText etBuscar = findViewById(R.id.etBuscar);
        etBuscar.addTextChangedListener(new TextWatcher()
        {
            @Override
            public void beforeTextChanged(CharSequence s, int inicio, int cuenta, int despues) { }

            @Override
            public void onTextChanged(CharSequence s, int inicio, int antes, int cuenta)
            {
                cargar(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        cargar("");
    }

    // Cambia la fuente de datos según el texto buscado y el rol
    private void cargar(String texto)
    {
        if (fuente != null)
        {
            fuente.removeObservers(this);
        }

        fuente = sesion.esAdministrador()
                ? repositorio.buscar(texto)
                : repositorio.buscarDeUsuario(sesion.claveUsuario(), texto);

        fuente.observe(this, lista -> {
            adaptador.submitList(lista);
            tvVacio.setVisibility(lista.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    @Override
    public void alAbrir(Libro libro)
    {
        Intent intent = new Intent(this, DetalleLibroActivity.class);
        intent.putExtra(DetalleLibroActivity.EXTRA_ISBN, libro.isbn);
        startActivity(intent);
    }
}