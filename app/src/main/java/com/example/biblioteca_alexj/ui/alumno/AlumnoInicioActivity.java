package com.example.biblioteca_alexj.ui.alumno;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;


import androidx.appcompat.app.AppCompatActivity;

import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.repositorio.UsuarioRepositorio;
import com.example.biblioteca_alexj.sincronizacion.CierreSesion;
import com.example.biblioteca_alexj.ui.libros.ListaLibrosActivity;

import com.example.biblioteca_alexj.ui.prestamos.ListaPrestamosActivity;
import com.example.biblioteca_alexj.util.SesionUsuario;

public class AlumnoInicioActivity extends AppCompatActivity
{
    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        SesionUsuario sesion = new SesionUsuario(this);
        if (!sesion.haySesion() || sesion.esAdministrador())
        {   // protección: solo alumnos
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_alumno_inicio);

        TextView tvBienvenida = findViewById(R.id.tvBienvenida);
        TextView tvNombre = findViewById(R.id.tvNombre);
        TextView tvClave = findViewById(R.id.tvClave);
        TextView tvCorreo = findViewById(R.id.tvCorreo);

        tvBienvenida.setText("Hola, " + sesion.nombre());

        // Solo se consulta el usuario de la sesión actual
        new UsuarioRepositorio(this).observar(sesion.claveUsuario())
                .observe(this, usuario -> {
                    if (usuario == null)
                    {
                        return;
                    }
                    String materno = usuario.materno == null ? "" : " " + usuario.materno;
                    tvNombre.setText(usuario.nombre + " " + usuario.paterno + materno);
                    tvClave.setText("Clave: " + usuario.claveUsuario);
                    tvCorreo.setText("Correo: " + usuario.correo);
                });

        findViewById(R.id.btnMisLibros).setOnClickListener(v ->
                startActivity(new Intent(this, ListaLibrosActivity.class)));

        findViewById(R.id.btnMisPrestamos).setOnClickListener(v ->
                startActivity(new Intent(this, ListaPrestamosActivity.class)));

        findViewById(R.id.btnCerrarSesion).setOnClickListener(v ->
                CierreSesion.cerrarSesion(this));
    }
}