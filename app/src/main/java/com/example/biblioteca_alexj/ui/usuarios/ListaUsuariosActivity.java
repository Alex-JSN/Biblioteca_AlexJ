package com.example.biblioteca_alexj.ui.usuarios;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.datos.repositorio.UsuarioRepositorio;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ListaUsuariosActivity extends AppCompatActivity implements UsuarioAdaptador.Escuchador
{
    private UsuarioRepositorio repositorio;
    private UsuarioAdaptador adaptador;
    private TextView tvVacio;
    private TextInputEditText etBuscar;
    private List<Usuario> todos = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        SesionUsuario sesion = new SesionUsuario(this);
        if (!sesion.haySesion() || !sesion.esAdministrador())
        {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_lista_usuarios);

        repositorio = new UsuarioRepositorio(this);
        adaptador = new UsuarioAdaptador(sesion.claveUsuario(), this);
        tvVacio = findViewById(R.id.tvVacio);
        etBuscar = findViewById(R.id.etBuscar);

        RecyclerView rv = findViewById(R.id.rvUsuarios);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adaptador);

        findViewById(R.id.fabNuevo).setOnClickListener(v ->
                startActivity(new Intent(this, FormularioUsuarioActivity.class)));

        etBuscar.addTextChangedListener(new TextWatcher()
        {
            @Override
            public void beforeTextChanged(CharSequence s, int inicio, int cuenta, int despues)
            {
            }

            @Override
            public void onTextChanged(CharSequence s, int inicio, int antes, int cuenta)
            {
                filtrar();
            }

            @Override
            public void afterTextChanged(Editable s)
            {
            }
        });

        repositorio.listar().observe(this, lista -> {
            todos = lista;
            filtrar();
        });
    }

    private void filtrar()
    {
        String texto = etBuscar.getText() == null
                ? "" : etBuscar.getText().toString().trim().toLowerCase(Locale.getDefault());

        List<Usuario> visibles;
        if (texto.isEmpty())
        {
            visibles = todos;
        }
        else
        {
            visibles = new ArrayList<>();
            for (Usuario usuario : todos)
            {
                String paraBuscar = (usuario.nombre + " " + usuario.paterno + " "
                        + (usuario.materno == null ? "" : usuario.materno) + " "
                        + usuario.claveUsuario + " " + usuario.correo)
                        .toLowerCase(Locale.getDefault());
                if (paraBuscar.contains(texto))
                {
                    visibles.add(usuario);
                }
            }
        }
        adaptador.submitList(visibles);
        tvVacio.setVisibility(visibles.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void alEditar(Usuario usuario)
    {
        Intent intent = new Intent(this, FormularioUsuarioActivity.class);
        intent.putExtra(FormularioUsuarioActivity.EXTRA_CLAVE, usuario.claveUsuario);
        startActivity(intent);
    }

    @Override
    public void alEliminar(Usuario usuario)
    {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Eliminar usuario")
                .setMessage("¿Eliminar a " + usuario.nombre + " " + usuario.paterno + "?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (dialogo, cual) ->
                        repositorio.eliminar(usuario.claveUsuario, (exito, mensaje) -> {
                            Toast.makeText(this, exito ? "Usuario eliminado" : mensaje,
                                    Toast.LENGTH_LONG).show();
                        }))
                .show();
    }
}