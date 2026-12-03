package com.example.biblioteca_alexj.ui.login;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.repositorio.AutenticacionRepositorio;
import com.example.biblioteca_alexj.ui.admin.AdminInicioActivity;
import com.example.biblioteca_alexj.ui.alumno.AlumnoInicioActivity;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends AppCompatActivity
{
    private TextInputLayout tilCorreo;
    private TextInputLayout tilContrasena;
    private TextInputEditText etCorreo;
    private TextInputEditText etContrasena;
    private MaterialButton btnIngresar;
    private ProgressBar progreso;
    private AutenticacionRepositorio autenticacion;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        tilCorreo = findViewById(R.id.tilCorreo);
        tilContrasena = findViewById(R.id.tilContrasena);
        etCorreo = findViewById(R.id.etCorreo);
        etContrasena = findViewById(R.id.etContrasena);
        btnIngresar = findViewById(R.id.btnIngresar);
        progreso = findViewById(R.id.progreso);

        autenticacion = new AutenticacionRepositorio(this);

        btnIngresar.setOnClickListener(v -> intentarIngresar());   // <- la línea que faltaba

        etContrasena.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE)
            {
                intentarIngresar();
                return true;
            }
            return false;
        });
    }

    private void intentarIngresar()
    {
        String correo = etCorreo.getText() == null ? "" : etCorreo.getText().toString().trim();
        // La contraseña no se recorta: los espacios pueden ser parte de ella
        String contrasena = etContrasena.getText() == null ? "" : etContrasena.getText().toString();

        tilCorreo.setError(null);
        tilContrasena.setError(null);

        if (correo.isEmpty())
        {
            tilCorreo.setError("Escribe tu correo");
            return;
        }
        if (contrasena.isEmpty())
        {
            tilContrasena.setError("Escribe tu contraseña");
            return;
        }

        mostrarCargando(true);
        autenticacion.iniciarSesion(correo, contrasena, (exito, mensaje) -> {
            mostrarCargando(false);
            if (exito)
            {
                irAlInicio();
            }
            else
            {
                Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void mostrarCargando(boolean cargando)
    {
        progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
        btnIngresar.setEnabled(!cargando);
    }

    private void irAlInicio()
    {
        SesionUsuario sesion = new SesionUsuario(this);

        if (sesion.entroSinConexion())
        {
            Toast.makeText(this, "Entraste sin conexión. Tus cambios se enviarán cuando haya internet.",
                    Toast.LENGTH_LONG).show();
        }

        Class<?> destino = sesion.esAdministrador()
                ? AdminInicioActivity.class
                : AlumnoInicioActivity.class;

        Intent intent = new Intent(this, destino);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}