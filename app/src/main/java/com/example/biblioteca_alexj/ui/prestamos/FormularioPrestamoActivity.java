package com.example.biblioteca_alexj.ui.prestamos;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.datos.repositorio.LibroRepositorio;
import com.example.biblioteca_alexj.datos.repositorio.PrestamoRepositorio;
import com.example.biblioteca_alexj.datos.repositorio.UsuarioRepositorio;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

public class FormularioPrestamoActivity extends AppCompatActivity
{
    private PrestamoRepositorio repositorio;
    private TextInputEditText etUsuario;
    private TextInputEditText etLibro;
    private TextView tvError;
    private Button btnGuardar;
    private List<Usuario> usuarios = new ArrayList<>();
    private List<Libro> libros = new ArrayList<>();
    private String claveSeleccionada;
    private String isbnSeleccionado;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        if (!new SesionUsuario(this).esAdministrador())
        {   // protección: solo administradores
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_formulario_prestamo);

        repositorio = new PrestamoRepositorio(this);
        etUsuario = findViewById(R.id.etUsuario);
        etLibro = findViewById(R.id.etLibro);
        tvError = findViewById(R.id.tvError);
        btnGuardar = findViewById(R.id.btnGuardar);

        etUsuario.setOnClickListener(v -> elegirUsuario());
        etLibro.setOnClickListener(v -> elegirLibro());
        findViewById(R.id.btnCancelar).setOnClickListener(v -> finish());
        btnGuardar.setOnClickListener(v -> guardar());

        new UsuarioRepositorio(this).listar().observe(this, lista -> usuarios = lista);
        new LibroRepositorio(this).listar().observe(this, lista -> libros = lista);
    }

    private void elegirUsuario()
    {
        if (usuarios.isEmpty())
        {
            mostrarError("No hay usuarios registrados.");
            return;
        }

        String[] nombres = new String[usuarios.size()];
        int actual = -1;
        for (int i = 0; i < usuarios.size(); i++)
        {
            Usuario usuario = usuarios.get(i);
            nombres[i] = usuario.nombre + " " + usuario.paterno + " (" + usuario.claveUsuario + ")";
            if (usuario.claveUsuario.equals(claveSeleccionada))
            {
                actual = i;
            }
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Usuario")
                .setSingleChoiceItems(nombres, actual, (dialogo, posicion) -> {
                    claveSeleccionada = usuarios.get(posicion).claveUsuario;
                    etUsuario.setText(nombres[posicion]);
                    dialogo.dismiss();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void elegirLibro()
    {
        if (libros.isEmpty())
        {
            mostrarError("No hay libros registrados.");
            return;
        }

        String[] titulos = new String[libros.size()];
        int actual = -1;
        for (int i = 0; i < libros.size(); i++)
        {
            Libro libro = libros.get(i);
            titulos[i] = libro.titulo + " (" + libro.isbn + ")";
            if (libro.isbn.equals(isbnSeleccionado))
            {
                actual = i;
            }
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Libro")
                .setSingleChoiceItems(titulos, actual, (dialogo, posicion) -> {
                    isbnSeleccionado = libros.get(posicion).isbn;
                    etLibro.setText(titulos[posicion]);
                    dialogo.dismiss();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void guardar()
    {
        tvError.setVisibility(View.GONE);

        if (claveSeleccionada == null)
        {
            mostrarError("Elige un usuario.");
            return;
        }
        if (isbnSeleccionado == null)
        {
            mostrarError("Elige un libro.");
            return;
        }

        btnGuardar.setEnabled(false);   // evita registrar dos veces con un doble toque

        repositorio.prestar(claveSeleccionada, isbnSeleccionado, (exito, mensaje) -> {
            if (exito)
            {
                finish();
            }
            else
            {
                btnGuardar.setEnabled(true);
                mostrarError(mensaje);
            }
        });
    }

    private void mostrarError(String mensaje)
    {
        tvError.setText(mensaje);
        tvError.setVisibility(View.VISIBLE);
    }
}