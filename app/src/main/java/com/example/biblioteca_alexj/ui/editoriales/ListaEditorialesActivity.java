
package com.example.biblioteca_alexj.ui.editoriales;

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
import com.example.biblioteca_alexj.datos.local.entidad.Editorial;
import com.example.biblioteca_alexj.datos.repositorio.EditorialRepositorio;
import com.example.biblioteca_alexj.util.ControladorBusqueda;
import com.example.biblioteca_alexj.util.SesionUsuario;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class ListaEditorialesActivity extends AppCompatActivity
        implements EditorialAdaptador.Escuchador
{
    private EditorialRepositorio repositorio;
    private EditorialAdaptador adaptador;
    private TextView tvVacio;

    private ControladorBusqueda<Editorial> controladorBusqueda;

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

        setContentView(R.layout.activity_lista_editoriales);

        repositorio = new EditorialRepositorio(this);
        adaptador = new EditorialAdaptador(this);
        tvVacio = findViewById(R.id.tvVacio);

        RecyclerView rv = findViewById(R.id.rvEditoriales);

        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adaptador);

        findViewById(R.id.fabNueva).setOnClickListener(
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

        tilBuscar.setHint("Buscar editorial");

        controladorBusqueda = new ControladorBusqueda<>(
                this,
                etBuscar,
                repositorio::buscar,
                (lista, texto) -> {

                    adaptador.submitList(lista);

                    tvVacio.setText(
                            texto.isEmpty()
                                    ? "No hay editoriales registradas"
                                    : "No se encontraron editoriales"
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
    public void alEditar(Editorial editorial)
    {
        mostrarFormulario(editorial);
    }

    @Override
    public void alEliminar(Editorial editorial)
    {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Eliminar editorial")
                .setMessage(
                        "¿Eliminar \"" +
                                editorial.editorial + "\"?"
                )
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialogo, cual) ->

                        repositorio.eliminar(
                                editorial.idEditorial,
                                (exito, mensaje) ->

                                        Toast.makeText(
                                                this,
                                                exito
                                                        ? "Editorial eliminada"
                                                        : mensaje,
                                                Toast.LENGTH_LONG
                                        ).show()
                        )
                )
                .show();
    }

    private void mostrarFormulario(Editorial editorial)
    {
        View vista = getLayoutInflater().inflate(
                R.layout.dialog_editorial, null
        );

        TextInputLayout tilNombre =
                vista.findViewById(R.id.tilNombre);

        TextInputEditText etNombre =
                vista.findViewById(R.id.etNombre);

        if (editorial != null)
        {
            etNombre.setText(editorial.editorial);
        }

        AlertDialog dialogo =
                new MaterialAlertDialogBuilder(this)
                        .setTitle(editorial == null
                                ? "Nueva editorial"
                                : "Editar editorial")
                        .setView(vista)
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton("Guardar", null)
                        .create();

        dialogo.show();

        Button btnGuardar =
                dialogo.getButton(AlertDialog.BUTTON_POSITIVE);

        btnGuardar.setOnClickListener(v -> {

            tilNombre.setError(null);

            String nombre = etNombre.getText() == null
                    ? ""
                    : etNombre.getText().toString();

            String id = editorial == null
                    ? null
                    : editorial.idEditorial;

            btnGuardar.setEnabled(false);

            repositorio.guardar(
                    id,
                    nombre,
                    (exito, mensaje) -> {

                        if (exito)
                        {
                            dialogo.dismiss();
                        }
                        else
                        {
                            btnGuardar.setEnabled(true);
                            tilNombre.setError(mensaje);
                        }
                    }
            );
        });
    }
}
