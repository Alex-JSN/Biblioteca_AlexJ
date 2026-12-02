package com.example.biblioteca_alexj;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.biblioteca_alexj.ui.admin.AdminInicioActivity;
import com.example.biblioteca_alexj.ui.alumno.AlumnoInicioActivity;
import com.example.biblioteca_alexj.ui.login.LoginActivity;
import com.example.biblioteca_alexj.util.SesionUsuario;

public class MainActivity extends AppCompatActivity
{
    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        SesionUsuario sesion = new SesionUsuario(this);
        Intent destino;
        if (!sesion.haySesion())
        {
            destino = new Intent(this, LoginActivity.class);
        }
        else if (sesion.esAdministrador())
        {
            destino = new Intent(this, AdminInicioActivity.class);
        }
        else
        {
            destino = new Intent(this, AlumnoInicioActivity.class);
        }

        startActivity(destino);
        finish();
    }
}