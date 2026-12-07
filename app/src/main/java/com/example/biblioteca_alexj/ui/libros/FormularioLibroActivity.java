package com.example.biblioteca_alexj.ui.libros;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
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
import com.google.android.material.textfield.TextInputLayout;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class FormularioLibroActivity extends AppCompatActivity
{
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
    private String portadaNombre;
    private String pdfNombre;
    private String portadaOriginal;
    private String pdfOriginal;
    private String portadaImportada;
    private String pdfImportado;
    private boolean libroCargado;
    private boolean autoresCargados;
    private boolean guardado;

    private final ActivityResultLauncher<String> selectorPortada =
            registerForActivityResult(
                    new ActivityResultContracts.GetContent(),
                    uri -> {
                        if (uri != null)
                        {
                            importarPortada(uri);
                        }
                    });

    private final ActivityResultLauncher<String> selectorPdf =
            registerForActivityResult(
                    new ActivityResultContracts.GetContent(),
                    uri -> {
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
        {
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

        TextInputLayout tilEditorial = findViewById(R.id.tilEditorial);
        TextInputLayout tilAutores = findViewById(R.id.tilAutores);

        tilEditorial.setEndIconOnClickListener(v -> elegirEditorial());
        tilAutores.setEndIconOnClickListener(v -> elegirAutores());

        findViewById(R.id.btnPortada).setOnClickListener(v -> selectorPortada.launch("image/*"));
        findViewById(R.id.btnPdf).setOnClickListener(v -> selectorPdf.launch("application/pdf"));
        findViewById(R.id.btnCancelar).setOnClickListener(v -> finish());
        btnGuardar.setOnClickListener(v -> guardar());

        new EditorialRepositorio(this).listar().observe(this, lista -> {
            editoriales = lista == null ? new ArrayList<>() : lista;
            mostrarEditorial();
        });

        new AutorRepositorio(this).listar().observe(this, lista -> {
            autoresDisponibles = lista == null ? new ArrayList<>() : lista;
            mostrarAutores();
        });

        mostrarPortada();
        mostrarPdf();

        if (!esNuevo)
        {
            cargarLibro();
        }
    }

    private void cargarLibro()
    {
        etIsbn.setEnabled(false);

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
            if (autoresCargados || autores == null)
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

    private void elegirEditorial()
    {
        if (editoriales.isEmpty())
        {
            mostrarError("Primero registra una editorial.");
            return;
        }

        List<OpcionSelector> opciones = new ArrayList<>();
        for (Editorial editorial : editoriales)
        {
            opciones.add(new OpcionSelector(editorial.idEditorial, editorial.editorial));
        }

        Set<String> seleccionActual = new LinkedHashSet<>();
        if (idEditorialSeleccionada != null)
        {
            seleccionActual.add(idEditorialSeleccionada);
        }

        mostrarSelectorBusqueda(
                "Seleccionar editorial",
                "Buscar editorial",
                opciones,
                seleccionActual,
                false,
                seleccion -> {
                    if (!seleccion.isEmpty())
                    {
                        idEditorialSeleccionada = seleccion.iterator().next();
                        mostrarEditorial();
                    }
                }
        );
    }

    private void elegirAutores()
    {
        if (autoresDisponibles.isEmpty())
        {
            mostrarError("No hay autores registrados todavía.");
            return;
        }

        List<OpcionSelector> opciones = new ArrayList<>();
        for (Autor autor : autoresDisponibles)
        {
            opciones.add(new OpcionSelector(autor.idAutor, nombreCompleto(autor)));
        }

        mostrarSelectorBusqueda(
                "Seleccionar autores",
                "Buscar por nombre o apellido",
                opciones,
                idsAutoresSeleccionados,
                true,
                seleccion -> {
                    idsAutoresSeleccionados.clear();
                    idsAutoresSeleccionados.addAll(seleccion);
                    mostrarAutores();
                }
        );
    }

    private void mostrarSelectorBusqueda(String titulo, String pistaBusqueda, List<OpcionSelector> opciones, Set<String> seleccionActual, boolean multiple, AlSeleccionar alSeleccionar)
    {
        View vista = getLayoutInflater().inflate(R.layout.dialog_selector_busqueda, null);

        TextInputLayout tilBusqueda = vista.findViewById(R.id.tilBusqueda);
        TextInputEditText etBusqueda = vista.findViewById(R.id.etBusqueda);
        ListView lvResultados = vista.findViewById(R.id.lvResultados);
        TextView tvResultados = vista.findViewById(R.id.tvResultados);
        TextView tvSinResultados = vista.findViewById(R.id.tvSinResultados);
        TextView tvSeleccionados = vista.findViewById(R.id.tvSeleccionados);

        tilBusqueda.setHint(pistaBusqueda);

        Set<String> seleccionTemporal = new LinkedHashSet<>(seleccionActual);
        List<OpcionSelector> opcionesFiltradas = new ArrayList<>();
        List<String> nombresFiltrados = new ArrayList<>();

        int disenoElemento = multiple
                ? android.R.layout.simple_list_item_multiple_choice
                : android.R.layout.simple_list_item_single_choice;

        ArrayAdapter<String> adaptador = new ArrayAdapter<>(this, disenoElemento, nombresFiltrados);
        lvResultados.setAdapter(adaptador);

        lvResultados.setChoiceMode(multiple ? ListView.CHOICE_MODE_MULTIPLE : ListView.CHOICE_MODE_SINGLE);
        tvSeleccionados.setVisibility(multiple ? View.VISIBLE : View.GONE);

        Runnable actualizarContador = () -> {
            if (multiple)
            {
                int cantidad = seleccionTemporal.size();
                String mensaje = cantidad == 1 ? "1 autor seleccionado" : cantidad + " autores seleccionados";
                tvSeleccionados.setText(mensaje);
            }
        };

        Runnable actualizarMarcas = () -> {
            lvResultados.clearChoices();
            for (int i = 0; i < opcionesFiltradas.size(); i++)
            {
                OpcionSelector opcion = opcionesFiltradas.get(i);
                lvResultados.setItemChecked(i, seleccionTemporal.contains(opcion.id));
            }
            lvResultados.requestLayout();
            actualizarContador.run();
        };

        Runnable aplicarFiltro = () -> {
            String consulta = normalizar(texto(etBusqueda));

            opcionesFiltradas.clear();
            nombresFiltrados.clear();

            for (OpcionSelector opcion : opciones)
            {
                if (coincideBusqueda(opcion.nombre, consulta))
                {
                    opcionesFiltradas.add(opcion);
                    nombresFiltrados.add(opcion.nombre);
                }
            }

            lvResultados.clearChoices();
            adaptador.notifyDataSetChanged();
            actualizarMarcas.run();
            lvResultados.setSelection(0);

            int cantidad = opcionesFiltradas.size();
            String mensaje = cantidad == 1 ? "1 resultado" : cantidad + " resultados";
            tvResultados.setText(mensaje);

            boolean sinResultados = opcionesFiltradas.isEmpty();
            tvSinResultados.setVisibility(sinResultados ? View.VISIBLE : View.GONE);
            lvResultados.setVisibility(sinResultados ? View.GONE : View.VISIBLE);
        };

        MaterialAlertDialogBuilder constructorDialogo = new MaterialAlertDialogBuilder(this)
                .setTitle(titulo)
                .setView(vista)
                .setNegativeButton("Cancelar", null);

        if (multiple)
        {
            constructorDialogo.setPositiveButton("Aceptar", (d, cual) ->
                    alSeleccionar.seleccionar(new LinkedHashSet<>(seleccionTemporal))
            );
        }

        AlertDialog dialogo = constructorDialogo.create();

        lvResultados.setOnItemClickListener((parent, itemView, posicion, id) -> {
            if (posicion < 0 || posicion >= opcionesFiltradas.size())
            {
                return;
            }

            OpcionSelector opcion = opcionesFiltradas.get(posicion);

            if (multiple)
            {
                if (seleccionTemporal.contains(opcion.id))
                {
                    seleccionTemporal.remove(opcion.id);
                }
                else
                {
                    seleccionTemporal.add(opcion.id);
                }
                actualizarMarcas.run();
            }
            else
            {
                seleccionTemporal.clear();
                seleccionTemporal.add(opcion.id);
                alSeleccionar.seleccionar(new LinkedHashSet<>(seleccionTemporal));
                dialogo.dismiss();
            }
        });

        etBusqueda.addTextChangedListener(new TextWatcher()
        {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after)
            {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count)
            {
                aplicarFiltro.run();
            }

            @Override
            public void afterTextChanged(Editable s)
            {
            }
        });

        aplicarFiltro.run();
        dialogo.show();

        if (dialogo.getWindow() != null)
        {
            dialogo.getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                            | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            );
        }
    }

    private static class OpcionSelector
    {
        private final String id;
        private final String nombre;

        private OpcionSelector(String id, String nombre)
        {
            this.id = id;
            this.nombre = nombre;
        }
    }

    private interface AlSeleccionar
    {
        void seleccionar(Set<String> seleccion);
    }

    private static String normalizar(String valor)
    {
        if (valor == null)
        {
            return "";
        }

        return Normalizer.normalize(valor, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replaceAll("['’‘`]", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim();
    }

    private static boolean coincideBusqueda(String nombre, String consulta)
    {
        if (consulta.isEmpty())
        {
            return true;
        }

        String nombreNormalizado = normalizar(nombre);
        String[] palabras = consulta.split("\\s+");

        for (String palabra : palabras)
        {
            if (!nombreNormalizado.contains(palabra))
            {
                return false;
            }
        }
        return true;
    }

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
            borrarPortadaImportada();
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

    private void guardar()
    {
        tvError.setVisibility(View.GONE);
        String isbn = esNuevo ? texto(etIsbn) : isbnOriginal;
        btnGuardar.setEnabled(false);

        repositorio.guardar(
                esNuevo,
                isbn,
                texto(etTitulo),
                texto(etEdicion),
                portadaNombre,
                pdfNombre,
                idEditorialSeleccionada,
                new ArrayList<>(idsAutoresSeleccionados),
                (exito, mensaje) -> {
                    if (!exito)
                    {
                        btnGuardar.setEnabled(true);
                        mostrarError(mensaje);
                        return;
                    }

                    guardado = true;

                    if (portadaOriginal != null && !portadaOriginal.equals(portadaNombre))
                    {
                        Archivos.portada(this, portadaOriginal).delete();
                    }

                    if (pdfOriginal != null && !pdfOriginal.equals(pdfNombre))
                    {
                        Archivos.pdf(this, pdfOriginal).delete();
                    }

                    finish();
                }
        );
    }

    @Override
    protected void onDestroy()
    {
        super.onDestroy();
        if (isFinishing() && !guardado)
        {
            borrarPortadaImportada();
            borrarPdfImportado();
        }
    }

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
