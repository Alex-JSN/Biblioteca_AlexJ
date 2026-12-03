package com.example.biblioteca_alexj.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.sincronizacion.CierreSesion;
import com.example.biblioteca_alexj.sincronizacion.Sincronizacion;
import com.example.biblioteca_alexj.ui.autores.ListaAutoresActivity;
import com.example.biblioteca_alexj.ui.editoriales.ListaEditorialesActivity;
import com.example.biblioteca_alexj.ui.libros.ListaLibrosActivity;
import com.example.biblioteca_alexj.ui.prestamos.ListaPrestamosActivity;
import com.example.biblioteca_alexj.ui.usuarios.ListaUsuariosActivity;
import com.example.biblioteca_alexj.util.SesionUsuario;

public class AdminInicioActivity extends AppCompatActivity
{
    private SesionUsuario sesion;
    private TextView tvSync;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        sesion = new SesionUsuario(this);
        if (!sesion.haySesion() || !sesion.esAdministrador())
        {   // protección: solo administradores
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_admin_inicio);

        TextView tvBienvenida = findViewById(R.id.tvBienvenida);
        tvBienvenida.setText("Hola, " + sesion.nombre());
        tvSync = findViewById(R.id.tvSync);

        findViewById(R.id.btnUsuarios).setOnClickListener(v ->
                startActivity(new Intent(this, ListaUsuariosActivity.class)));
        findViewById(R.id.btnPrestamos).setOnClickListener(v ->
                startActivity(new Intent(this, ListaPrestamosActivity.class)));
        findViewById(R.id.btnLibros).setOnClickListener(v ->
                startActivity(new Intent(this, ListaLibrosActivity.class)));
        findViewById(R.id.btnEditoriales).setOnClickListener(v ->
                startActivity(new Intent(this, ListaEditorialesActivity.class)));
        findViewById(R.id.btnAutores).setOnClickListener(v ->
                startActivity(new Intent(this, ListaAutoresActivity.class)));
        findViewById(R.id.btnSincronizar).setOnClickListener(v -> {
            Sincronizacion.pedirSincronizacion(this);
            Toast.makeText(this, "Sincronización solicitada", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btnCerrarSesion).setOnClickListener(v -> CierreSesion.cerrarSesion(this));
        findViewById(R.id.btnBorrarDatos).setOnClickListener(v -> CierreSesion.olvidarDispositivo(this));

        // Al abrir: se programa la sincronización periódica y se pide una ahora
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