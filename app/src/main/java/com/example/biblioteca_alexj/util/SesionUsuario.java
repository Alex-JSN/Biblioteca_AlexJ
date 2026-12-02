package com.example.biblioteca_alexj.util;

import android.content.Context;
import android.content.SharedPreferences;

public class SesionUsuario {

    private static final String ARCHIVO = "sesion";
    private static final String CLAVE = "claveUsuario";
    private static final String NOMBRE = "nombre";
    private static final String TIPO = "tipoUsuario";
    private static final String TOKEN = "token";

    private final SharedPreferences prefs;

    public SesionUsuario(Context contexto) {
        this.prefs = contexto.getApplicationContext()
                .getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
    }

    // El token se guarda siempre cifrado
    public void iniciar(String claveUsuario, String nombre, String tipoUsuario, String token) {
        String tokenCifrado;
        try {
            tokenCifrado = AlmacenSeguro.cifrar(token);
        } catch (Exception e) {
            throw new IllegalStateException("No se pudo proteger el token", e);
        }
        prefs.edit()
                .putString(CLAVE, claveUsuario)
                .putString(NOMBRE, nombre)
                .putString(TIPO, tipoUsuario)
                .putString(TOKEN, tokenCifrado)
                .apply();
    }

    // Borra todo: sesión y token
    public void cerrar() {
        prefs.edit().clear().apply();
    }

    // La sesión venció: se quita el token pero se recuerda de quién son los datos locales
    public void invalidarToken() {
        prefs.edit().remove(TOKEN).apply();
    }

    public boolean haySesion() {
        return prefs.getString(CLAVE, null) != null && prefs.getString(TOKEN, null) != null;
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

    // De quién son los datos que hay guardados en este teléfono (aunque el token ya no sirva)
    public String propietarioLocal() {
        return prefs.getString(CLAVE, null);
    }

    // El token descifrado, o null si no hay o no se puede leer
    public String token() {
        String guardado = prefs.getString(TOKEN, null);
        return guardado == null ? null : AlmacenSeguro.descifrar(guardado);
    }
}