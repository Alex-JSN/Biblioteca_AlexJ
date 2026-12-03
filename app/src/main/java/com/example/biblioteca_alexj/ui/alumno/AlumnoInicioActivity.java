package com.example.biblioteca_alexj.ui.alumno;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.repositorio.UsuarioRepositorio;
import com.example.biblioteca_alexj.sincronizacion.CierreSesion;
import com.example.biblioteca_alexj.sincronizacion.Sincronizacion;
import com.example.biblioteca_alexj.ui.libros.ListaLibrosActivity;
import com.example.biblioteca_alexj.ui.prestamos.ListaPrestamosActivity;
import com.example.biblioteca_alexj.util.SesionUsuario;

public class AlumnoInicioActivity extends AppCompatActivity
{
    private SesionUsuario sesion;
    private TextView tvSync;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        sesion = new SesionUsuario(this);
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
        TextView tvTelefono = findViewById(R.id.tvTelefono);
        TextView tvDomicilio = findViewById(R.id.tvDomicilio);
        tvSync = findViewById(R.id.tvSync);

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

                    tvTelefono.setText("Teléfono: "
                            + (usuario.telefono == null ? "no registrado" : usuario.telefono));

                    StringBuilder domicilio = new StringBuilder();
                    if (usuario.calle != null)
                    {
                        domicilio.append(usuario.calle);
                        if (usuario.numeroExterior != null)
                        {
                            domicilio.append(" ").append(usuario.numeroExterior);
                        }
                    }
                    if (usuario.colonia != null)
                    {
                        domicilio.append(domicilio.length() > 0 ? ", " : "").append(usuario.colonia);
                    }
                    if (usuario.ciudad != null)
                    {
                        domicilio.append(domicilio.length() > 0 ? ", " : "").append(usuario.ciudad);
                    }
                    tvDomicilio.setText("Domicilio: "
                            + (domicilio.length() == 0 ? "no registrado" : domicilio));
                });

        findViewById(R.id.btnMisLibros).setOnClickListener(v ->
                startActivity(new Intent(this, ListaLibrosActivity.class)));
        findViewById(R.id.btnMisPrestamos).setOnClickListener(v ->
                startActivity(new Intent(this, ListaPrestamosActivity.class)));

        findViewById(R.id.btnSincronizar).setOnClickListener(v -> {
            Sincronizacion.pedirSincronizacion(this);
            Toast.makeText(this, "Sincronización solicitada", Toast.LENGTH_SHORT).show();
        });
        findViewById(R.id.btnCerrarSesion).setOnClickListener(v -> CierreSesion.cerrarSesion(this));
        findViewById(R.id.btnBorrarDatos).setOnClickListener(v -> CierreSesion.olvidarDispositivo(this));

        Sincronizacion.programarPeriodica(this);
        Sincronizacion.pedirSincronizacion(this);
        Sincronizacion.estado(this).observe(this, infos -> mostrarEstado());
        mostrarEstado();
    }

    @Override
    protected void onResume()
    {
        super.onResume();
        if (tvSync != null)
        {
            mostrarEstado();
        }
    }

    private void mostrarEstado()
    {
        String texto = sesion.resultadoSync();
        tvSync.setText(texto == null ? "Todavía no se ha sincronizado." : texto);
    }
}