package com.example.biblioteca_alexj.ui.prestamos;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.LiveData;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.consulta.PrestamoDetalle;
import com.example.biblioteca_alexj.datos.repositorio.PrestamoRepositorio;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

public class ListaPrestamosActivity extends AppCompatActivity implements PrestamoAdaptador.Escuchador
{
    private PrestamoRepositorio repositorio;
    private PrestamoAdaptador adaptador;
    private TextView tvVacio;
    private MaterialCheckBox cbPendientes;
    private List<PrestamoDetalle> todos = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        SesionUsuario sesion = new SesionUsuario(this);
        if (!sesion.haySesion())
        {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }
        boolean admin = sesion.esAdministrador();

        setContentView(R.layout.activity_lista_prestamos);

        repositorio = new PrestamoRepositorio(this);
        adaptador = new PrestamoAdaptador(admin, this);
        tvVacio = findViewById(R.id.tvVacio);
        cbPendientes = findViewById(R.id.cbPendientes);

        TextView tvTitulo = findViewById(R.id.tvTitulo);
        tvTitulo.setText(admin ? "Préstamos" : "Mis préstamos");

        RecyclerView rv = findViewById(R.id.rvPrestamos);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adaptador);

        if (admin)
        {
            View fab = findViewById(R.id.fabNuevo);
            fab.setVisibility(View.VISIBLE);
            fab.setOnClickListener(v ->
                    startActivity(new Intent(this, FormularioPrestamoActivity.class)));
        }

        // El alumno solo recibe los préstamos de su propia clave
        LiveData<List<PrestamoDetalle>> fuente = admin
                ? repositorio.listarDetalle()
                : repositorio.listarDetallePorUsuario(sesion.claveUsuario());

        fuente.observe(this, lista -> {
            todos = lista;
            aplicarFiltro();
        });

        cbPendientes.setOnCheckedChangeListener((boton, marcado) -> aplicarFiltro());
    }

    private void aplicarFiltro()
    {
        List<PrestamoDetalle> visibles;
        if (cbPendientes.isChecked())
        {
            visibles = new ArrayList<>();
            for (PrestamoDetalle prestamo : todos)
            {
                if (prestamo.devolucion == null)
                {
                    visibles.add(prestamo);
                }
            }
        }
        else
        {
            visibles = todos;
        }
        adaptador.submitList(visibles);
        tvVacio.setVisibility(visibles.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void alDevolver(PrestamoDetalle prestamo)
    {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Registrar devolución")
                .setMessage("¿Registrar la devolución de \"" + prestamo.titulo + "\"?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Registrar", (dialogo, cual) ->
                        repositorio.devolver(prestamo.idPrestamo, (exito, mensaje) -> {
                            if (!exito)
                            {
                                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
                            }
                        }))
                .show();
    }

    @Override
    public void alEliminar(PrestamoDetalle prestamo)
    {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Eliminar préstamo")
                .setMessage("¿Eliminar el préstamo de \"" + prestamo.titulo + "\"?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialogo, cual) ->
                        repositorio.eliminar(prestamo.idPrestamo, (exito, mensaje) -> {
                            if (!exito)
                            {
                                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
                            }
                        }))
                .show();
    }
}