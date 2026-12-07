
package com.example.biblioteca_alexj.ui.autores;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.entidad.Autor;
import com.example.biblioteca_alexj.datos.repositorio.AutorRepositorio;
import com.example.biblioteca_alexj.util.ControladorBusqueda;
import com.example.biblioteca_alexj.util.SesionUsuario;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class ListaAutoresActivity extends AppCompatActivity
        implements AutorAdaptador.Escuchador
{
    private AutorRepositorio repositorio;
    private AutorAdaptador adaptador;
    private TextView tvVacio;

    private ControladorBusqueda<Autor> controladorBusqueda;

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

        setContentView(R.layout.activity_lista_autores);

        repositorio = new AutorRepositorio(this);
        adaptador = new AutorAdaptador(this);
        tvVacio = findViewById(R.id.tvVacio);

        RecyclerView rv = findViewById(R.id.rvAutores);

        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adaptador);

        findViewById(R.id.fabNuevo).setOnClickListener(
                v -> mostrarFormulario(null)
        );

        configurarBusqueda();
    }

    private void configurarBusqueda()
    {
        TextInputLayout tilBuscar =
                findViewById(R.id.tilBuscar);

        TextInputEditText etBuscar =
                findViewById(R.id.etBuscar);

        tilBuscar.setHint("Buscar por nombre o apellido");

        controladorBusqueda = new ControladorBusqueda<>(
                this,
                etBuscar,
                repositorio::buscar,
                (lista, texto) -> {

                    adaptador.submitList(lista);

                    tvVacio.setText(
                            texto.isEmpty()
                                    ? "No hay autores registrados"
                                    : "No se encontraron autores"
                    );

                    tvVacio.setVisibility(
                            lista.isEmpty()
                                    ? View.VISIBLE
                                    : View.GONE
                    );
                }
        );
    }

    @Override
    public void alEditar(Autor autor)
    {
        mostrarFormulario(autor);
    }

    @Override
    public void alEliminar(Autor autor)
    {
        String materno = autor.materno == null
                ? ""
                : " " + autor.materno;

        new MaterialAlertDialogBuilder(this)
                .setTitle("Eliminar autor")
                .setMessage(
                        "¿Eliminar a " +
                                autor.nombre + " " +
                                autor.paterno + materno + "?"
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialogo, cual) ->

                        repositorio.eliminar(
                                autor.idAutor,
                                (exito, mensaje) ->

                                        Toast.makeText(
                                                this,
                                                exito
                                                        ? "Autor eliminado"
                                                        : mensaje,
                                                Toast.LENGTH_LONG
                                        ).show()
                        )
                )
                .show();
    }

    private void mostrarFormulario(Autor autor)
    {
        View vista = getLayoutInflater().inflate(
                R.layout.dialog_autor, null
        );

        TextInputEditText etNombre =
                vista.findViewById(R.id.etNombre);

        TextInputEditText etPaterno =
                vista.findViewById(R.id.etPaterno);

        TextInputEditText etMaterno =
                vista.findViewById(R.id.etMaterno);

        TextView tvError =
                vista.findViewById(R.id.tvError);

        if (autor != null)
        {
            etNombre.setText(autor.nombre);
            etPaterno.setText(autor.paterno);
            etMaterno.setText(autor.materno);
        }

        AlertDialog dialogo =
                new MaterialAlertDialogBuilder(this)
                        .setTitle(autor == null
                                ? "Nuevo autor"
                                : "Editar autor")
                        .setView(vista)
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Guardar", null)
                        .create();

        dialogo.show();

        Button btnGuardar =
                dialogo.getButton(AlertDialog.BUTTON_POSITIVE);

        btnGuardar.setOnClickListener(v -> {

            tvError.setVisibility(View.GONE);

            String id = autor == null
                    ? null
                    : autor.idAutor;

            btnGuardar.setEnabled(false);

            repositorio.guardar(
                    id,
                    texto(etNombre),
                    texto(etPaterno),
                    texto(etMaterno),
                    (exito, mensaje) -> {

                        if (exito)
                        {
                            dialogo.dismiss();
                        }
                        else
                        {
                            btnGuardar.setEnabled(true);
                            tvError.setText(mensaje);
                            tvError.setVisibility(View.VISIBLE);
                        }
                    }
            );
        });
    }

    private static String texto(TextInputEditText campo)
    {
        return campo.getText() == null
                ? ""
                : campo.getText().toString();
    }
}
