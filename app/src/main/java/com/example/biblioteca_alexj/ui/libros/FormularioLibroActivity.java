package com.example.biblioteca_alexj.ui.libros;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.entidad.Autor;
import com.example.biblioteca_alexj.datos.local.entidad.Editorial;
import com.example.biblioteca_alexj.datos.repositorio.AutorRepositorio;
import com.example.biblioteca_alexj.datos.repositorio.EditorialRepositorio;
import com.example.biblioteca_alexj.datos.repositorio.LibroRepositorio;
import com.example.biblioteca_alexj.util.Archivos;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class FormularioLibroActivity extends AppCompatActivity
{
    // Sin este dato el formulario crea un libro nuevo; con él, edita ese libro
    public static final String EXTRA_ISBN = "isbn";
    private LibroRepositorio repositorio;
    private TextInputEditText etIsbn;
    private TextInputEditText etTitulo;
    private TextInputEditText etEdicion;
    private TextInputEditText etEditorial;
    private TextInputEditText etAutores;
    private ImageView ivPortada;
    private TextView tvPdf;
    private TextView tvError;
    private Button btnGuardar;

    private boolean esNuevo;
    private String isbnOriginal;

    private List<Editorial> editoriales = new ArrayList<>();
    private List<Autor> autoresDisponibles = new ArrayList<>();
    private String idEditorialSeleccionada;
    private final Set<String> idsAutoresSeleccionados = new LinkedHashSet<>();

    private String portadaNombre;       // la que se guardará
    private String pdfNombre;           // el que se guardará
    private String portadaOriginal;     // la que tenía el libro al abrir (solo edición)
    private String pdfOriginal;
    private String portadaImportada;    // la que se copió en esta sesión
    private String pdfImportado;

    private boolean libroCargado;
    private boolean autoresCargados;
    private boolean guardado;

    private final ActivityResultLauncher<String> selectorPortada =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null)
                {
                    importarPortada(uri);
                }
            });

    private final ActivityResultLauncher<String> selectorPdf =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null)
                {
                    importarPdf(uri);
                }
            });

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

        setContentView(R.layout.activity_formulario_libro);

        repositorio = new LibroRepositorio(this);
        isbnOriginal = getIntent().getStringExtra(EXTRA_ISBN);
        esNuevo = (isbnOriginal == null);

        etIsbn = findViewById(R.id.etIsbn);
        etTitulo = findViewById(R.id.etTitulo);
        etEdicion = findViewById(R.id.etEdicion);
        etEditorial = findViewById(R.id.etEditorial);
        etAutores = findViewById(R.id.etAutores);
        ivPortada = findViewById(R.id.ivPortada);
        tvPdf = findViewById(R.id.tvPdf);
        tvError = findViewById(R.id.tvError);
        btnGuardar = findViewById(R.id.btnGuardar);

        TextView tvTitulo = findViewById(R.id.tvTitulo);
        tvTitulo.setText(esNuevo ? "Nuevo libro" : "Editar libro");

        etEditorial.setOnClickListener(v -> elegirEditorial());
        etAutores.setOnClickListener(v -> elegirAutores());

        ((com.google.android.material.textfield.TextInputLayout) findViewById(R.id.tilEditorial))
                .setEndIconOnClickListener(v -> elegirEditorial());
        ((com.google.android.material.textfield.TextInputLayout) findViewById(R.id.tilAutores))
                .setEndIconOnClickListener(v -> elegirAutores());

        findViewById(R.id.btnPortada).setOnClickListener(v -> selectorPortada.launch("image/*"));
        findViewById(R.id.btnPdf).setOnClickListener(v -> selectorPdf.launch("application/pdf"));
        findViewById(R.id.btnCancelar).setOnClickListener(v -> finish());
        btnGuardar.setOnClickListener(v -> guardar());

        new EditorialRepositorio(this).listar().observe(this, lista -> {
            editoriales = lista;
            mostrarEditorial();
        });
        new AutorRepositorio(this).listar().observe(this, lista -> {
            autoresDisponibles = lista;
            mostrarAutores();
        });

        mostrarPortada();
        mostrarPdf();

        if (!esNuevo)
        {
            cargarLibro();
        }
    }

    // ------------------------------------------------------------ edición
    private void cargarLibro()
    {
        etIsbn.setEnabled(false);   // el ISBN es la llave del libro: no se cambia

        repositorio.observar(isbnOriginal).observe(this, libro -> {
            if (libroCargado)
            {
                return;
            }
            if (libro == null)
            {
                finish();
                return;
            }
            libroCargado = true;

            etIsbn.setText(libro.isbn);
            etTitulo.setText(libro.titulo);
            etEdicion.setText(libro.edicion);

            portadaOriginal = libro.portada;
            pdfOriginal = libro.pdf;
            portadaNombre = libro.portada;
            pdfNombre = libro.pdf;
            idEditorialSeleccionada = libro.idEditorial;

            mostrarEditorial();
            mostrarPortada();
            mostrarPdf();
        });

        repositorio.autoresDeLibro(isbnOriginal).observe(this, autores -> {
            if (autoresCargados)
            {
                return;
            }
            autoresCargados = true;
            for (Autor autor : autores)
            {
                idsAutoresSeleccionados.add(autor.idAutor);
            }
            mostrarAutores();
        });
    }

    // ------------------------------------------------------ selección de datos
    private void elegirEditorial()
    {
        if (editoriales.isEmpty())
        {
            mostrarError("Primero registra una editorial.");
            return;
        }

        String[] nombres = new String[editoriales.size()];
        int actual = -1;
        for (int i = 0; i < editoriales.size(); i++)
        {
            nombres[i] = editoriales.get(i).editorial;
            if (editoriales.get(i).idEditorial.equals(idEditorialSeleccionada))
            {
                actual = i;
            }
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Editorial")
                .setSingleChoiceItems(nombres, actual, (dialogo, posicion) -> {
                    idEditorialSeleccionada = editoriales.get(posicion).idEditorial;
                    mostrarEditorial();
                    dialogo.dismiss();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void elegirAutores()
    {
        if (autoresDisponibles.isEmpty())
        {
            mostrarError("No hay autores registrados todavía.");
            return;
        }

        String[] nombres = new String[autoresDisponibles.size()];
        boolean[] marcados = new boolean[autoresDisponibles.size()];
        for (int i = 0; i < autoresDisponibles.size(); i++)
        {
            Autor autor = autoresDisponibles.get(i);
            nombres[i] = nombreCompleto(autor);
            marcados[i] = idsAutoresSeleccionados.contains(autor.idAutor);
        }

        // Se trabaja sobre una copia: si cancelan, la selección original no cambia
        Set<String> temporal = new LinkedHashSet<>(idsAutoresSeleccionados);

        new MaterialAlertDialogBuilder(this)
                .setTitle("Autores")
                .setMultiChoiceItems(nombres, marcados, (dialogo, posicion, marcado) -> {
                    String id = autoresDisponibles.get(posicion).idAutor;
                    if (marcado)
                    {
                        temporal.add(id);
                    }
                    else
                    {
                        temporal.remove(id);
                    }
                })
                .setPositiveButton("Aceptar", (dialogo, cual) -> {
                    idsAutoresSeleccionados.clear();
                    idsAutoresSeleccionados.addAll(temporal);
                    mostrarAutores();
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ----------------------------------------------------------- archivos
    private void importarPortada(Uri uri)
    {
        btnGuardar.setEnabled(false);
        repositorio.importarPortada(uri, (nombre, error) -> {
            btnGuardar.setEnabled(true);
            if (error != null)
            {
                mostrarError(error);
                return;
            }
            tvError.setVisibility(View.GONE);
            borrarPortadaImportada();           // si había otra copiada antes, se descarta
            portadaImportada = nombre;
            portadaNombre = nombre;
            mostrarPortada();
        });
    }

    private void importarPdf(Uri uri)
    {
        btnGuardar.setEnabled(false);
        repositorio.importarPdf(uri, (nombre, error) -> {
            btnGuardar.setEnabled(true);
            if (error != null)
            {
                mostrarError(error);
                return;
            }
            tvError.setVisibility(View.GONE);
            borrarPdfImportado();
            pdfImportado = nombre;
            pdfNombre = nombre;
            mostrarPdf();
        });
    }

    private void borrarPortadaImportada()
    {
        if (portadaImportada != null)
        {
            Archivos.portada(this, portadaImportada).delete();
            portadaImportada = null;
        }
    }

    private void borrarPdfImportado()
    {
        if (pdfImportado != null)
        {
            Archivos.pdf(this, pdfImportado).delete();
            pdfImportado = null;
        }
    }

    // ----------------------------------------------------------- guardar
    private void guardar()
    {
        tvError.setVisibility(View.GONE);
        String isbn = esNuevo ? texto(etIsbn) : isbnOriginal;

        btnGuardar.setEnabled(false);   // evita guardar dos veces con un doble toque
        repositorio.guardar(esNuevo, isbn, texto(etTitulo), texto(etEdicion),
                portadaNombre, pdfNombre, idEditorialSeleccionada,
                new ArrayList<>(idsAutoresSeleccionados),
                (exito, mensaje) -> {
                    if (!exito)
                    {
                        btnGuardar.setEnabled(true);
                        mostrarError(mensaje);
                        return;
                    }
                    guardado = true;

                    // Si se reemplazó un archivo del libro, el anterior ya no se necesita
                    if (portadaOriginal != null && !portadaOriginal.equals(portadaNombre))
                    {
                        Archivos.portada(this, portadaOriginal).delete();
                    }
                    if (pdfOriginal != null && !pdfOriginal.equals(pdfNombre))
                    {
                        Archivos.pdf(this, pdfOriginal).delete();
                    }
                    finish();
                });
    }

    @Override
    protected void onDestroy()
    {
        super.onDestroy();
        // Si salieron sin guardar, los archivos copiados en esta sesión se descartan
        if (isFinishing() && !guardado)
        {
            borrarPortadaImportada();
            borrarPdfImportado();
        }
    }

    // ------------------------------------------------------ pintar datos
    private void mostrarEditorial()
    {
        for (Editorial editorial : editoriales)
        {
            if (editorial.idEditorial.equals(idEditorialSeleccionada))
            {
                etEditorial.setText(editorial.editorial);
                return;
            }
        }
        etEditorial.setText("");
    }

    private void mostrarAutores()
    {
        StringBuilder texto = new StringBuilder();
        for (Autor autor : autoresDisponibles)
        {
            if (idsAutoresSeleccionados.contains(autor.idAutor))
            {
                if (texto.length() > 0)
                {
                    texto.append(", ");
                }
                texto.append(nombreCompleto(autor));
            }
        }
        etAutores.setText(texto.toString());
    }

    private void mostrarPortada()
    {
        if (portadaNombre == null)
        {
            ivPortada.setImageResource(android.R.drawable.ic_menu_gallery);
            return;
        }
        Glide.with(this)
                .load(Archivos.portada(this, portadaNombre))
                .placeholder(android.R.drawable.ic_menu_gallery)
                .error(android.R.drawable.ic_menu_gallery)
                .into(ivPortada);
    }

    private void mostrarPdf()
    {
        if (pdfNombre == null)
        {
            tvPdf.setText("Ningún PDF seleccionado");
        }
        else if (esNuevo || !pdfNombre.equals(pdfOriginal))
        {
            tvPdf.setText("PDF seleccionado (se guardará con el ISBN como nombre)");
        }
        else
        {
            tvPdf.setText("PDF: " + Archivos.nombrePdfLocal(isbnOriginal));
        }
    }

    private void mostrarError(String mensaje)
    {
        tvError.setText(mensaje);
        tvError.setVisibility(View.VISIBLE);
    }

    private static String nombreCompleto(Autor autor)
    {
        String materno = autor.materno == null ? "" : " " + autor.materno;
        return autor.nombre + " " + autor.paterno + materno;
    }

    private static String texto(TextInputEditText campo)
    {
        return campo.getText() == null ? "" : campo.getText().toString();
    }
}