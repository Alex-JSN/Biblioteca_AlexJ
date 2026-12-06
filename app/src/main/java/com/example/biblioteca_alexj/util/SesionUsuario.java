package com.example.biblioteca_alexj.util;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

public class SesionUsuario {

    private static final String ARCHIVO = "sesion";
    private static final String CLAVE = "claveUsuario";
    private static final String NOMBRE = "nombre";
    private static final String TIPO = "tipoUsuario";
    private static final String CORREO = "correo";
    private static final String TOKEN = "token";
    private static final String VERIFICADOR = "verificador";
    private static final String ACTIVA = "activa";
    private static final String SIN_CONEXION = "entroSinConexion";
    private static final String FALLOS_SIN_CONEXION = "fallosSinConexion";
    private static final String BLOQUEO_HASTA = "bloqueoHasta";
    private static final String DESDE_SYNC = "desdeSync";
    private static final String ARCHIVOS_SUBIDOS = "archivosSubidos";
    private static final String RESULTADO_SYNC = "resultadoSync";
    private static final String DIAS_PRESTAMO = "diasPrestamo";

    private static final int MAX_FALLOS = 5;
    private static final long BLOQUEO_MS = 15 * 60 * 1000L;

    private final SharedPreferences prefs;

    public SesionUsuario(Context contexto) {
        this.prefs = contexto.getApplicationContext()
                .getSharedPreferences(ARCHIVO, Context.MODE_PRIVATE);
    }

    /* ---------------------------------------------------------- sesión */

    // Inicio de sesión con internet. El token y la huella se guardan cifrados.
    public void iniciar(String claveUsuario, String nombre, String tipoUsuario,
                        String correo, String token, String verificador) {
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
                .putString(CORREO, correo)
                .putString(TOKEN, tokenCifrado)
                .putString(VERIFICADOR, verificador)
                .putBoolean(ACTIVA, true)
                .putBoolean(SIN_CONEXION, false)
                .putInt(FALLOS_SIN_CONEXION, 0)
                .putLong(BLOQUEO_HASTA, 0)
                .apply();
    }

    // Inicio de sesión sin internet (los datos ya estaban en el teléfono)
    public void reactivar() {
        prefs.edit()
                .putBoolean(ACTIVA, true)
                .putBoolean(SIN_CONEXION, true)
                .putInt(FALLOS_SIN_CONEXION, 0)
                .putLong(BLOQUEO_HASTA, 0)
                .apply();
    }

    // Cerrar sesión: NO borra los datos locales
    public void desactivar() {
        prefs.edit().putBoolean(ACTIVA, false).apply();
    }

    // Olvida todo (se usa al borrar los datos del teléfono)
    public void olvidarTodo() {
        prefs.edit().clear().apply();
    }

    // El servidor dijo que el token ya no sirve
    public void invalidarToken() {
        prefs.edit().remove(TOKEN).apply();
    }

    public boolean haySesion() {
        return prefs.getBoolean(ACTIVA, false) && prefs.getString(CLAVE, null) != null;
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

    // De quién son los datos que hay guardados en este teléfono
    public String propietarioLocal() {
        return prefs.getString(CLAVE, null);
    }

    public String correoLocal() {
        return prefs.getString(CORREO, null);
    }

    public String verificador() {
        return prefs.getString(VERIFICADOR, null);
    }

    public boolean entroSinConexion() {
        return prefs.getBoolean(SIN_CONEXION, false);
    }

    // El token descifrado, o null si no hay o no se puede leer
    public String token() {
        String guardado = prefs.getString(TOKEN, null);
        return guardado == null ? null : AlmacenSeguro.descifrar(guardado);
    }

    /* ------------------------------------- intentos fallidos sin conexión */

    public long bloqueadoHasta() {
        return prefs.getLong(BLOQUEO_HASTA, 0);
    }

    public void registrarFalloSinConexion() {
        int fallos = prefs.getInt(FALLOS_SIN_CONEXION, 0) + 1;
        SharedPreferences.Editor editor = prefs.edit();
        if (fallos >= MAX_FALLOS) {
            editor.putInt(FALLOS_SIN_CONEXION, 0)
                    .putLong(BLOQUEO_HASTA, System.currentTimeMillis() + BLOQUEO_MS);
        } else {
            editor.putInt(FALLOS_SIN_CONEXION, fallos);
        }
        editor.apply();
    }

    /* ------------------------------------------------- datos de sincronización */

    public String desdeSync() {
        return prefs.getString(DESDE_SYNC, null);
    }

    public void guardarDesdeSync(String marca) {
        prefs.edit().putString(DESDE_SYNC, marca).apply();
    }

    public boolean archivoSubido(String nombre) {
        return prefs.getStringSet(ARCHIVOS_SUBIDOS, new HashSet<>()).contains(nombre);
    }

    public void marcarArchivoSubido(String nombre) {
        Set<String> copia = new HashSet<>(prefs.getStringSet(ARCHIVOS_SUBIDOS, new HashSet<>()));
        copia.add(nombre);
        prefs.edit().putStringSet(ARCHIVOS_SUBIDOS, copia).apply();
    }

    public String resultadoSync() {
        return prefs.getString(RESULTADO_SYNC, null);
    }

    public void guardarResultadoSync(String texto) {
        prefs.edit().putString(RESULTADO_SYNC, texto).apply();
    }

    /* ------------------------------------------------- límite de préstamo */

    // Días que dura un préstamo; el servidor lo envía en cada sincronización
    public int diasPrestamo() {
        return prefs.getInt(DIAS_PRESTAMO, 5);
    }

    public void guardarDiasPrestamo(int dias) {
        prefs.edit().putInt(DIAS_PRESTAMO, dias).apply();
    }
}