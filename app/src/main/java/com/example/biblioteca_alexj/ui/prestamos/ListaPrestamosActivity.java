package com.example.biblioteca_alexj.ui.prestamos;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.consulta.PrestamoDetalle;
import com.example.biblioteca_alexj.datos.repositorio.PrestamoRepositorio;
import com.example.biblioteca_alexj.ui.estadisticas.EstadisticasActivity;
import com.example.biblioteca_alexj.util.ControladorBusqueda;
import com.example.biblioteca_alexj.util.Fechas;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public class ListaPrestamosActivity extends AppCompatActivity
        implements PrestamoAdaptador.Escuchador
{
    private PrestamoRepositorio repositorio;
    private PrestamoAdaptador adaptador;
    private SesionUsuario sesion;
    private ControladorBusqueda<PrestamoDetalle> controladorBusqueda;
    private TextView tvVacio;
    private TextView tvResultados;
    private boolean admin;
    private List<PrestamoDetalle> todos = new ArrayList<>();

    private static final int TODOS = 0;
    private static final int SIN_DEVOLVER = 1;
    private static final int DEVUELTOS = 2;
    private static final int VENCIDOS = 3;
    private static final int PENDIENTES_SYNC = 4;

    private int estadoSeleccionado = TODOS;

    private final String[] estados = {
            "Todos",
            "Sin devolver",
            "Devueltos",
            "Vencidos",
            "Pendientes de sincronizar"
    };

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

        admin = sesion.esAdministrador();
        setContentView(R.layout.activity_lista_prestamos);

        repositorio = new PrestamoRepositorio(this);
        adaptador = new PrestamoAdaptador(admin, this);
        tvVacio = findViewById(R.id.tvVacio);
        tvResultados = findViewById(R.id.tvResultados);

        if (savedInstanceState != null)
        {
            estadoSeleccionado = savedInstanceState.getInt("estado", TODOS);
            if (estadoSeleccionado < 0 || estadoSeleccionado >= estados.length)
            {
                estadoSeleccionado = TODOS;
            }
        }

        configurarEncabezado();
        configurarListado();
        configurarBotones();
        configurarEstados();
        configurarBusqueda();
    }

    private void configurarEncabezado()
    {
        TextView tvTitulo = findViewById(R.id.tvTitulo);
        TextView tvSubtitulo = findViewById(R.id.tvSubtitulo);

        tvTitulo.setText(admin ? "Préstamos" : "Mis préstamos");
        tvSubtitulo.setText(
                admin
                        ? "Administra los préstamos de la biblioteca"
                        : "Consulta tus préstamos y devoluciones"
        );
    }

    private void configurarListado()
    {
        RecyclerView recycler = findViewById(R.id.rvPrestamos);
        recycler.setLayoutManager(new LinearLayoutManager(this));
        recycler.setAdapter(adaptador);
    }

    private void configurarBotones()
    {
        View fabNuevo = findViewById(R.id.fabNuevo);
        View btnEstadisticas = findViewById(R.id.btnEstadisticas);

        fabNuevo.setVisibility(admin ? View.VISIBLE : View.GONE);
        btnEstadisticas.setVisibility(admin ? View.VISIBLE : View.GONE);

        fabNuevo.setOnClickListener(v -> {
            if (!admin)
            {
                return;
            }
            startActivity(new Intent(this, FormularioPrestamoActivity.class));
        });

        btnEstadisticas.setOnClickListener(v -> {
            if (!sesion.haySesion() || !sesion.esAdministrador())
            {
                return;
            }
            startActivity(new Intent(this, EstadisticasActivity.class));
        });
    }

    private void configurarEstados()
    {
        MaterialAutoCompleteTextView selector = findViewById(R.id.actvEstado);
        ArrayAdapter<String> adaptadorEstados = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                estados
        );

        selector.setAdapter(adaptadorEstados);
        selector.setSaveEnabled(false);
        selector.setText(estados[estadoSeleccionado], false);

        selector.setOnItemClickListener((padre, vista, posicion, id) -> {
            String estado = padre.getItemAtPosition(posicion).toString();
            for (int i = 0; i < estados.length; i++)
            {
                if (estados[i].equals(estado))
                {
                    estadoSeleccionado = i;
                    break;
                }
            }
            aplicarFiltro();
        });
    }

    private void configurarBusqueda()
    {
        TextInputLayout tilBuscar = findViewById(R.id.tilBuscar);
        TextInputEditText etBuscar = findViewById(R.id.etBuscar);

        tilBuscar.setHint(
                admin
                        ? "Buscar usuario, matrícula o libro"
                        : "Buscar título o ISBN"
        );
        tilBuscar.setStartIconDrawable(R.drawable.ic_buscar);

        controladorBusqueda = new ControladorBusqueda<>(
                this,
                etBuscar,
                texto -> admin
                        ? repositorio.buscar(texto)
                        : repositorio.buscarDeUsuario(sesion.claveUsuario(), texto),
                (lista, texto) -> {
                    todos = lista;
                    aplicarFiltro();
                }
        );
    }

    private void aplicarFiltro()
    {
        List<PrestamoDetalle> visibles = new ArrayList<>();
        int dias = sesion.diasPrestamo();

        for (PrestamoDetalle prestamo : todos)
        {
            boolean pendiente = prestamo.devolucion == null;
            boolean coincide;

            switch (estadoSeleccionado)
            {
                case SIN_DEVOLVER:
                    coincide = pendiente;
                    break;
                case DEVUELTOS:
                    coincide = !pendiente;
                    break;
                case VENCIDOS:
                    coincide = pendiente && prestamo.salida != null && Fechas.vencido(prestamo.salida, dias);
                    break;
                case PENDIENTES_SYNC:
                    coincide = prestamo.syncPendiente == 1;
                    break;
                case TODOS:
                default:
                    coincide = true;
                    break;
            }

            if (coincide)
            {
                visibles.add(prestamo);
            }
        }

        adaptador.submitList(visibles);
        tvVacio.setVisibility(visibles.isEmpty() ? View.VISIBLE : View.GONE);

        int cantidad = visibles.size();
        tvResultados.setText(
                cantidad == 1
                        ? "1 préstamo encontrado"
                        : cantidad + " préstamos encontrados"
        );
    }

    @Override
    public void alEditar(PrestamoDetalle prestamo)
    {
        if (!admin || !sesion.haySesion())
        {
            return;
        }

        Intent intent = new Intent(this, FormularioPrestamoActivity.class);
        intent.putExtra(FormularioPrestamoActivity.EXTRA_ID_PRESTAMO, prestamo.idPrestamo);
        startActivity(intent);
    }

    @Override
    public void alDevolver(PrestamoDetalle prestamo)
    {
        if (!sesion.haySesion())
        {
            return;
        }

        if (!admin && !Objects.equals(sesion.claveUsuario(), prestamo.claveUsuario))
        {
            return;
        }

        if (prestamo.devolucion != null)
        {
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Registrar devolución")
                .setMessage("¿Registrar la devolución de \"" + prestamo.titulo + "\"?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Devolver", (dialogo, cual) ->
                        repositorio.devolver(prestamo.idPrestamo, (exito, mensaje) -> {
                            if (exito)
                            {
                                mostrarMensaje("Devolución registrada.");
                            }
                            else
                            {
                                mostrarMensaje(mensaje);
                            }
                        })
                )
                .show();
    }

    @Override
    public void alEliminar(PrestamoDetalle prestamo)
    {
        if (!admin || !sesion.haySesion())
        {
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Eliminar préstamo")
                .setMessage("¿Eliminar el préstamo de \"" + prestamo.titulo + "\"?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialogo, cual) ->
                        repositorio.eliminar(prestamo.idPrestamo, (exito, mensaje) -> {
                            if (exito)
                            {
                                mostrarMensaje("Préstamo eliminado.");
                            }
                            else
                            {
                                mostrarMensaje(mensaje);
                            }
                        })
                )
                .show();
    }

    @Override
    protected void onResume()
    {
        super.onResume();

        if (sesion == null)
        {
            return;
        }

        if (!sesion.haySesion() || admin != sesion.esAdministrador())
        {
            finish();
            return;
        }

        if (adaptador != null)
        {
            aplicarFiltro();
            adaptador.notifyDataSetChanged();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState)
    {
        outState.putInt("estado", estadoSeleccionado);
        super.onSaveInstanceState(outState);
    }

    private void mostrarMensaje(String mensaje)
    {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
    }
}