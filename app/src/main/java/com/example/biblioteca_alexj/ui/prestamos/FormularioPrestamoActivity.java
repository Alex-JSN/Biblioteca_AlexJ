package com.example.biblioteca_alexj.ui.prestamos;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.datos.repositorio.LibroRepositorio;
import com.example.biblioteca_alexj.datos.repositorio.PrestamoRepositorio;
import com.example.biblioteca_alexj.datos.repositorio.UsuarioRepositorio;
import com.example.biblioteca_alexj.ui.libros.LibroAdaptador;
import com.example.biblioteca_alexj.util.Fechas;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class FormularioPrestamoActivity extends AppCompatActivity
{
    public static final String EXTRA_ID_PRESTAMO = "idPrestamo";
    private static final int ALTURA_SELECTOR_DP = 420;

    private PrestamoRepositorio repositorio;
    private TextInputEditText etUsuario;
    private TextInputEditText etLibro;
    private TextInputEditText etSalida;
    private TextInputEditText etDevolucion;
    private TextInputLayout tilDevolucion;
    private MaterialCheckBox cbDevuelto;
    private TextView tvError;
    private Button btnGuardar;

    private List<Usuario> usuarios = new ArrayList<>();
    private List<Libro> libros = new ArrayList<>();
    private String idPrestamo;
    private String claveSeleccionada;
    private String isbnSeleccionado;
    private String fechaSalida;
    private String fechaDevolucion;
    private boolean cargado;
    private boolean actualizandoFechas;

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

        setContentView(R.layout.activity_formulario_prestamo);

        repositorio = new PrestamoRepositorio(this);
        idPrestamo = getIntent().getStringExtra(EXTRA_ID_PRESTAMO);

        etUsuario = findViewById(R.id.etUsuario);
        etLibro = findViewById(R.id.etLibro);
        etSalida = findViewById(R.id.etSalida);
        etDevolucion = findViewById(R.id.etDevolucion);
        tilDevolucion = findViewById(R.id.tilDevolucion);
        cbDevuelto = findViewById(R.id.cbDevuelto);
        tvError = findViewById(R.id.tvError);
        btnGuardar = findViewById(R.id.btnGuardar);

        TextView tvTitulo = findViewById(R.id.tvTitulo);
        tvTitulo.setText(idPrestamo == null ? "Nuevo préstamo" : "Editar préstamo");
        btnGuardar.setText(idPrestamo == null ? "Registrar" : "Guardar cambios");

        fechaSalida = Fechas.hoy();
        cargado = idPrestamo == null;

        if (savedInstanceState != null)
        {
            claveSeleccionada = savedInstanceState.getString("clave");
            isbnSeleccionado = savedInstanceState.getString("isbn");
            fechaSalida = savedInstanceState.getString("salida", Fechas.hoy());
            fechaDevolucion = savedInstanceState.getString("devolucion");
            cargado = savedInstanceState.getBoolean("cargado", idPrestamo == null);
        }

        configurarEventos();
        mostrarFechas();
        cargarCatalogos();

        if (idPrestamo != null && !cargado)
        {
            cargarPrestamo();
        }
    }

    private void configurarEventos()
    {
        TextInputLayout tilUsuario = findViewById(R.id.tilUsuario);
        TextInputLayout tilLibro = findViewById(R.id.tilLibro);
        TextInputLayout tilSalida = findViewById(R.id.tilSalida);

        etUsuario.setOnClickListener(v -> elegirUsuario());
        tilUsuario.setEndIconOnClickListener(v -> elegirUsuario());

        etLibro.setOnClickListener(v -> elegirLibro());
        tilLibro.setEndIconOnClickListener(v -> elegirLibro());

        etSalida.setOnClickListener(v -> elegirFecha(false));
        tilSalida.setEndIconOnClickListener(v -> elegirFecha(false));

        etDevolucion.setOnClickListener(v -> elegirFecha(true));
        tilDevolucion.setEndIconOnClickListener(v -> elegirFecha(true));

        cbDevuelto.setOnCheckedChangeListener((boton, marcado) -> {
            if (actualizandoFechas || !cargado)
            {
                return;
            }

            if (marcado)
            {
                if (fechaDevolucion == null)
                {
                    fechaDevolucion = Fechas.hoy();
                }
            }
            else
            {
                fechaDevolucion = null;
            }

            mostrarFechas();
        });

        findViewById(R.id.btnCancelar).setOnClickListener(v -> finish());
        btnGuardar.setOnClickListener(v -> guardar());
        btnGuardar.setEnabled(cargado);
    }

    private void cargarCatalogos()
    {
        new UsuarioRepositorio(this).listar().observe(this, lista -> {
            usuarios = lista == null ? new ArrayList<>() : lista;
            mostrarUsuarioSeleccionado();
        });

        new LibroRepositorio(this).listar().observe(this, lista -> {
            libros = lista == null ? new ArrayList<>() : lista;
            mostrarLibroSeleccionado();
        });
    }

    private void cargarPrestamo()
    {
        btnGuardar.setEnabled(false);

        repositorio.observar(idPrestamo).observe(this, prestamo -> {
            if (cargado)
            {
                return;
            }

            if (prestamo == null)
            {
                mostrarError("El préstamo no existe.");
                return;
            }

            claveSeleccionada = prestamo.claveUsuario;
            isbnSeleccionado = prestamo.isbn;
            fechaSalida = prestamo.salida;
            fechaDevolucion = prestamo.devolucion;
            cargado = true;

            mostrarUsuarioSeleccionado();
            mostrarLibroSeleccionado();
            mostrarFechas();
            btnGuardar.setEnabled(true);
        });
    }

    private void elegirFecha(boolean devolucion)
    {
        if (!cargado)
        {
            return;
        }

        String fechaActual = devolucion ? fechaDevolucion : fechaSalida;
        Calendar calendario = calendarioDe(fechaActual);

        DatePickerDialog dialogo = new DatePickerDialog(
                this,
                (vista, anio, mes, dia) -> {
                    String fecha = String.format(Locale.ROOT, "%04d-%02d-%02d", anio, mes + 1, dia);

                    if (devolucion)
                    {
                        fechaDevolucion = fecha;
                    }
                    else
                    {
                        fechaSalida = fecha;
                        if (fechaDevolucion != null && fechaDevolucion.compareTo(fechaSalida) < 0)
                        {
                            fechaDevolucion = null;
                        }
                    }

                    mostrarFechas();
                    tvError.setVisibility(View.GONE);
                },
                calendario.get(Calendar.YEAR),
                calendario.get(Calendar.MONTH),
                calendario.get(Calendar.DAY_OF_MONTH)
        );

        dialogo.getDatePicker().setMaxDate(System.currentTimeMillis());

        if (devolucion)
        {
            Calendar minimo = calendarioDe(fechaSalida);
            minimo.set(Calendar.HOUR_OF_DAY, 0);
            minimo.set(Calendar.MINUTE, 0);
            minimo.set(Calendar.SECOND, 0);
            minimo.set(Calendar.MILLISECOND, 0);

            dialogo.getDatePicker().setMinDate(minimo.getTimeInMillis());
        }

        dialogo.show();
    }

    private Calendar calendarioDe(String fecha)
    {
        Calendar calendario = Calendar.getInstance();
        if (fecha != null)
        {
            try
            {
                String[] partes = fecha.split("-");
                calendario.set(
                        Integer.parseInt(partes[0]),
                        Integer.parseInt(partes[1]) - 1,
                        Integer.parseInt(partes[2])
                );
            }
            catch (Exception ignorado)
            {
                String err = ignorado.getMessage();
            }
        }
        return calendario;
    }

    private void mostrarFechas()
    {
        actualizandoFechas = true;
        etSalida.setText(Fechas.mostrar(fechaSalida));

        boolean devuelto = fechaDevolucion != null;
        cbDevuelto.setChecked(devuelto);
        tilDevolucion.setVisibility(devuelto ? View.VISIBLE : View.GONE);
        etDevolucion.setText(devuelto ? Fechas.mostrar(fechaDevolucion) : "");

        actualizandoFechas = false;
    }

    private void elegirUsuario()
    {
        if (!cargado)
        {
            return;
        }

        if (usuarios.isEmpty())
        {
            mostrarError("No hay usuarios registrados.");
            return;
        }

        View vista = getLayoutInflater().inflate(R.layout.dialog_selector_busqueda, null);

        TextInputLayout tilBusqueda = vista.findViewById(R.id.tilBusqueda);
        TextInputEditText etBusqueda = vista.findViewById(R.id.etBusqueda);
        ListView lista = vista.findViewById(R.id.lvResultados);
        TextView contador = vista.findViewById(R.id.tvResultados);
        TextView vacio = vista.findViewById(R.id.tvSinResultados);

        vista.findViewById(R.id.tvSeleccionados).setVisibility(View.GONE);
        tilBusqueda.setHint("Buscar nombre o matrícula");

        ajustarAltura(lista);

        List<Usuario> filtrados = new ArrayList<>();
        List<String> nombres = new ArrayList<>();
        ArrayAdapter<String> adaptador = new ArrayAdapter<>(this, android.R.layout.simple_list_item_single_choice, nombres);

        lista.setAdapter(adaptador);
        lista.setChoiceMode(ListView.CHOICE_MODE_SINGLE);

        AlertDialog dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle("Seleccionar usuario")
                .setView(vista)
                .setNegativeButton("Cancelar", null)
                .create();

        Runnable filtrar = () -> {
            String consulta = normalizar(texto(etBusqueda));

            filtrados.clear();
            nombres.clear();

            for (Usuario usuario : usuarios)
            {
                if (coincideBusqueda(etiquetaUsuario(usuario), consulta))
                {
                    filtrados.add(usuario);
                    nombres.add(etiquetaUsuario(usuario));
                }
            }

            lista.clearChoices();
            adaptador.notifyDataSetChanged();

            for (int i = 0; i < filtrados.size(); i++)
            {
                if (filtrados.get(i).claveUsuario.equals(claveSeleccionada))
                {
                    lista.setItemChecked(i, true);
                    break;
                }
            }

            lista.requestLayout();
            lista.setSelection(0);

            actualizarResultados(contador, vacio, lista, filtrados.size(), "No se encontraron usuarios.");
        };

        lista.setOnItemClickListener((padre, fila, posicion, id) -> {
            if (posicion < 0 || posicion >= filtrados.size())
            {
                return;
            }

            Usuario usuario = filtrados.get(posicion);
            claveSeleccionada = usuario.claveUsuario;
            etUsuario.setText(etiquetaUsuario(usuario));
            tvError.setVisibility(View.GONE);
            dialogo.dismiss();
        });

        escucharBusqueda(etBusqueda, filtrar);
        filtrar.run();
        mostrarDialogo(dialogo);
    }

    private void elegirLibro()
    {
        if (!cargado)
        {
            return;
        }

        if (libros.isEmpty())
        {
            mostrarError("No hay libros registrados.");
            return;
        }

        View vista = getLayoutInflater().inflate(R.layout.dialog_selector_busqueda, null);

        TextInputLayout tilBusqueda = vista.findViewById(R.id.tilBusqueda);
        TextInputEditText etBusqueda = vista.findViewById(R.id.etBusqueda);
        ListView lista = vista.findViewById(R.id.lvResultados);
        TextView contador = vista.findViewById(R.id.tvResultados);
        TextView vacio = vista.findViewById(R.id.tvSinResultados);

        vista.findViewById(R.id.tvSeleccionados).setVisibility(View.GONE);
        tilBusqueda.setHint("Buscar título o ISBN");

        ajustarAltura(lista);

        FrameLayout contenedor = (FrameLayout) lista.getParent();
        lista.setVisibility(View.GONE);

        RecyclerView recycler = new RecyclerView(this);
        recycler.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        ));
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setVerticalScrollBarEnabled(true);
        recycler.setClipToPadding(false);

        contenedor.addView(recycler, 0);

        AlertDialog dialogo = new MaterialAlertDialogBuilder(this)
                .setTitle("Seleccionar libro")
                .setView(vista)
                .setNegativeButton("Cancelar", null)
                .create();

        LibroAdaptador adaptador = new LibroAdaptador(libro -> {
            isbnSeleccionado = libro.isbn;
            etLibro.setText(etiquetaLibro(libro));
            tvError.setVisibility(View.GONE);
            dialogo.dismiss();
        });

        recycler.setAdapter(adaptador);

        Runnable filtrar = () -> {
            String consulta = normalizar(texto(etBusqueda));
            String consultaCompacta = consulta.replace(" ", "");

            List<Libro> filtrados = new ArrayList<>();
            for (Libro libro : libros)
            {
                String isbnCompacto = normalizar(libro.isbn).replace(" ", "");
                boolean coincide = coincideBusqueda(etiquetaLibro(libro), consulta);

                if (!consultaCompacta.isEmpty() && isbnCompacto.contains(consultaCompacta))
                {
                    coincide = true;
                }

                if (coincide)
                {
                    filtrados.add(libro);
                }
            }

            adaptador.submitList(filtrados, () -> recycler.scrollToPosition(0));
            actualizarResultados(contador, vacio, recycler, filtrados.size(), "No se encontraron libros.");
        };

        escucharBusqueda(etBusqueda, filtrar);
        filtrar.run();
        mostrarDialogo(dialogo);
    }

    private void ajustarAltura(ListView lista)
    {
        FrameLayout contenedor = (FrameLayout) lista.getParent();
        int altura = Math.round(ALTURA_SELECTOR_DP * getResources().getDisplayMetrics().density);
        contenedor.getLayoutParams().height = altura;
        contenedor.requestLayout();
    }

    private void escucharBusqueda(TextInputEditText campo, Runnable filtro)
    {
        campo.addTextChangedListener(new TextWatcher()
        {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after)
            {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count)
            {
                filtro.run();
            }

            @Override
            public void afterTextChanged(Editable s)
            {
            }
        });
    }

    private void actualizarResultados(TextView contador, TextView vacio, View lista, int cantidad, String mensaje)
    {
        contador.setText(cantidad == 1 ? "1 resultado" : cantidad + " resultados");
        vacio.setText(mensaje);
        vacio.setVisibility(cantidad == 0 ? View.VISIBLE : View.GONE);
        lista.setVisibility(cantidad == 0 ? View.GONE : View.VISIBLE);
    }

    private void mostrarDialogo(AlertDialog dialogo)
    {
        if (dialogo.getWindow() != null)
        {
            dialogo.getWindow().setSoftInputMode(
                    WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN
                            | WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            );
        }
        dialogo.show();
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

    private static boolean coincideBusqueda(String datos, String consulta)
    {
        if (consulta.isEmpty())
        {
            return true;
        }

        String normalizado = normalizar(datos);
        for (String palabra : consulta.split("\\s+"))
        {
            if (!normalizado.contains(palabra))
            {
                return false;
            }
        }
        return true;
    }

    private static String nombreCompleto(Usuario usuario)
    {
        String materno = usuario.materno == null || usuario.materno.trim().isEmpty()
                ? "" : " " + usuario.materno.trim();
        return usuario.nombre + " " + usuario.paterno + materno;
    }

    private static String etiquetaUsuario(Usuario usuario)
    {
        return nombreCompleto(usuario) + " (" + usuario.claveUsuario + ")";
    }

    private static String etiquetaLibro(Libro libro)
    {
        return libro.titulo + " (" + libro.isbn + ")";
    }

    private static String texto(TextInputEditText campo)
    {
        return campo.getText() == null ? "" : campo.getText().toString();
    }

    private void mostrarUsuarioSeleccionado()
    {
        for (Usuario usuario : usuarios)
        {
            if (usuario.claveUsuario.equals(claveSeleccionada))
            {
                etUsuario.setText(etiquetaUsuario(usuario));
                return;
            }
        }
        etUsuario.setText(claveSeleccionada == null ? "" : claveSeleccionada);
    }

    private void mostrarLibroSeleccionado()
    {
        for (Libro libro : libros)
        {
            if (libro.isbn.equals(isbnSeleccionado))
            {
                etLibro.setText(etiquetaLibro(libro));
                return;
            }
        }
        etLibro.setText(isbnSeleccionado == null ? "" : isbnSeleccionado);
    }

    @Override
    protected void onSaveInstanceState(Bundle outState)
    {
        outState.putString("clave", claveSeleccionada);
        outState.putString("isbn", isbnSeleccionado);
        outState.putString("salida", fechaSalida);
        outState.putString("devolucion", fechaDevolucion);
        outState.putBoolean("cargado", cargado);
        super.onSaveInstanceState(outState);
    }

    private void guardar()
    {
        tvError.setVisibility(View.GONE);

        if (!cargado)
        {
            return;
        }

        if (claveSeleccionada == null)
        {
            mostrarError("Selecciona un usuario.");
            return;
        }

        if (isbnSeleccionado == null)
        {
            mostrarError("Selecciona un libro.");
            return;
        }

        if (fechaSalida == null)
        {
            mostrarError("Selecciona la fecha de salida.");
            return;
        }

        if (fechaSalida.compareTo(Fechas.hoy()) > 0)
        {
            mostrarError("La fecha de salida no puede ser futura.");
            return;
        }

        if (fechaDevolucion != null)
        {
            if (fechaDevolucion.compareTo(fechaSalida) < 0)
            {
                mostrarError("La devolución no puede ser anterior a la salida.");
                return;
            }

            if (fechaDevolucion.compareTo(Fechas.hoy()) > 0)
            {
                mostrarError("La devolución no puede ser futura.");
                return;
            }
        }

        btnGuardar.setEnabled(false);

        repositorio.guardar(
                idPrestamo,
                claveSeleccionada,
                isbnSeleccionado,
                fechaSalida,
                fechaDevolucion,
                (exito, mensaje) -> {
                    if (exito)
                    {
                        finish();
                    }
                    else
                    {
                        btnGuardar.setEnabled(true);
                        mostrarError(mensaje);
                    }
                }
        );
    }

    private void mostrarError(String mensaje)
    {
        tvError.setText(mensaje);
        tvError.setVisibility(View.VISIBLE);
    }
}
