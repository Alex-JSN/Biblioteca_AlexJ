package com.example.biblioteca_alexj.ui.usuarios;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.RadioButton;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.remoto.dto.SolicitudUsuario;
import com.example.biblioteca_alexj.datos.repositorio.UsuarioRepositorio;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class FormularioUsuarioActivity extends AppCompatActivity
{
    // Sin este dato crea un usuario nuevo; con él, edita ese usuario
    public static final String EXTRA_CLAVE = "clave";

    private UsuarioRepositorio repositorio;

    private TextInputEditText etClave;
    private TextInputEditText etNombre;
    private TextInputEditText etPaterno;
    private TextInputEditText etMaterno;
    private TextInputEditText etTelefono;
    private TextInputEditText etCorreo;
    private TextInputEditText etContrasena;
    private TextInputEditText etCalle;
    private TextInputEditText etNumero;
    private TextInputEditText etColonia;
    private TextInputEditText etCiudad;
    private RadioButton rbAlumno;
    private TextView tvError;
    private Button btnGuardar;

    private boolean esNuevo;
    private String claveOriginal;
    private boolean cargado;

    // Los usuarios nuevos son alumnos; al editar se conserva el tipo que ya tenían
    private String tipoOriginal = "alumno";

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        SesionUsuario sesion = new SesionUsuario(this);
        if (!sesion.haySesion() || !sesion.esAdministrador())
        {   // protección: solo administradores
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_formulario_usuario);

        repositorio = new UsuarioRepositorio(this);
        claveOriginal = getIntent().getStringExtra(EXTRA_CLAVE);
        esNuevo = (claveOriginal == null);

        etClave = findViewById(R.id.etClave);
        etNombre = findViewById(R.id.etNombre);
        etPaterno = findViewById(R.id.etPaterno);
        etMaterno = findViewById(R.id.etMaterno);
        etTelefono = findViewById(R.id.etTelefono);
        etCorreo = findViewById(R.id.etCorreo);
        etContrasena = findViewById(R.id.etContrasena);
        etCalle = findViewById(R.id.etCalle);
        etNumero = findViewById(R.id.etNumero);
        etColonia = findViewById(R.id.etColonia);
        etCiudad = findViewById(R.id.etCiudad);
        rbAlumno = findViewById(R.id.rbAlumno);
        tvError = findViewById(R.id.tvError);
        btnGuardar = findViewById(R.id.btnGuardar);

        TextView tvTitulo = findViewById(R.id.tvTitulo);
        tvTitulo.setText(esNuevo ? "Nuevo usuario" : "Editar usuario");

        TextInputLayout tilContrasena = findViewById(R.id.tilContrasena);
        tilContrasena.setHint(esNuevo ? "Contraseña" : "Nueva contraseña (opcional)");
        tilContrasena.setHelperText(esNuevo
                ? "Mínimo 12 caracteres" : "Déjala vacía para no cambiarla");

        findViewById(R.id.btnCancelar).setOnClickListener(v -> finish());
        btnGuardar.setOnClickListener(v -> guardar());

        if (!esNuevo)
        {
            cargarUsuario();
        }
    }

    private void cargarUsuario()
    {
        etClave.setEnabled(false);   // la clave identifica al usuario: no se cambia

        repositorio.observar(claveOriginal).observe(this, usuario -> {
            if (cargado)
            {
                return;
            }
            if (usuario == null)
            {
                finish();
                return;
            }
            cargado = true;

            tipoOriginal = usuario.tipoUsuario;   // se conserva al guardar

            // Si se edita a un administrador, el selector muestra su rol real
            rbAlumno.setText("administrador".equals(usuario.tipoUsuario)
                    ? "Administrador" : "Alumno");

            etClave.setText(usuario.claveUsuario);
            etNombre.setText(usuario.nombre);
            etPaterno.setText(usuario.paterno);
            etMaterno.setText(usuario.materno);
            etTelefono.setText(usuario.telefono);
            etCorreo.setText(usuario.correo);
            etCalle.setText(usuario.calle);
            etNumero.setText(usuario.numeroExterior);
            etColonia.setText(usuario.colonia);
            etCiudad.setText(usuario.ciudad);
        });
    }

    private void guardar()
    {
        tvError.setVisibility(View.GONE);

        SolicitudUsuario datos = new SolicitudUsuario();
        datos.claveUsuario = esNuevo ? texto(etClave) : claveOriginal;
        datos.nombre = texto(etNombre);
        datos.paterno = texto(etPaterno);
        datos.materno = texto(etMaterno);
        datos.telefono = texto(etTelefono);
        datos.correo = texto(etCorreo);
        datos.contrasena = texto(etContrasena);
        datos.tipoUsuario = esNuevo ? "alumno" : tipoOriginal;
        datos.calle = texto(etCalle);
        datos.numeroExterior = texto(etNumero);
        datos.colonia = texto(etColonia);
        datos.ciudad = texto(etCiudad);

        btnGuardar.setEnabled(false);   // evita guardar dos veces con un doble toque
        repositorio.guardar(esNuevo, datos, (exito, mensaje) -> {
            if (exito)
            {
                finish();
            }
            else
            {
                btnGuardar.setEnabled(true);
                tvError.setText(mensaje);
                tvError.setVisibility(View.VISIBLE);
            }
        });
    }

    private static String texto(TextInputEditText campo)
    {
        return campo.getText() == null ? "" : campo.getText().toString();
    }
}