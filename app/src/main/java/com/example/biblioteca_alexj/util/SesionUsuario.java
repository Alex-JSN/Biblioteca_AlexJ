package com.example.biblioteca_alexj.util;

import android.content.Context;
import android.content.SharedPreferences;

public class SesionUsuario {

    private static final String ARCHIVO = "sesion";
    private static final String CLAVE = "claveUsuario";
    private static final String NOMBRE = "nombre";
    private static final String TIPO = "tipoUsuario";

    private final SharedPreferences prefs;

    public SesionUsuario(Context contexto) {
        this.prefs = contexto.getApplicationContext()
                .getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
    }

    public void iniciar(String claveUsuario, String nombre, String tipoUsuario) {
        prefs.edit()
                .putString(CLAVE, claveUsuario)
                .putString(NOMBRE, nombre)
                .putString(TIPO, tipoUsuario)
                .apply();
    }

    public void cerrar() {
        prefs.edit().clear().apply();
    }

    public boolean haySesion() {
        return prefs.getString(CLAVE, null) != null;
    }

    public boolean esAdministrador() {
        return "administrador".equals(prefs.getString(TIPO, null));
    }

    public String claveUsuario() {
        return prefs.getString(CLAVE, null);
    }

    public String nombre() {
        return prefs.getString(NOMBRE, "");
    }
}