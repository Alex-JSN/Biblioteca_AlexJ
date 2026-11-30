package com.example.biblioteca_alexj.datos.repositorio;

import android.content.Context;
import android.util.Log;

import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.util.SesionUsuario;

public class AutenticacionRepositorio extends RepositorioBase {

    // TEMPORAL: mientras no exista la API. NUNCA publicar la app con esto activo.
    private static final boolean MODO_DESARROLLO = true;
    private static final String CONTRASENA_DESARROLLO = "dev1234";

    // Mismo mensaje para correo y contraseña: no revela cuál falló
    private static final String ERROR_CREDENCIALES = "Correo o contraseña incorrectos.";

    private final SesionUsuario sesion;

    public AutenticacionRepositorio(Context contexto) {
        super(contexto);
        this.sesion = new SesionUsuario(contexto);
    }

    public void iniciarSesion(String correo, String contrasena, Resultado resultado) {
        ejecutar(resultado, () -> {
            exigir(MODO_DESARROLLO, "El inicio de sesión requiere la API.");

            // TODO: reemplazar por una llamada HTTPS a la API que valide el hash
            Usuario usuario = bd.usuarioDao().obtenerPorCorreo(limpiar(correo));
            exigir(usuario != null && CONTRASENA_DESARROLLO.equals(contrasena), ERROR_CREDENCIALES);

            sesion.iniciar(usuario.claveUsuario, usuario.nombre, usuario.tipoUsuario);
            Log.d("LoginDebug", "correo='" + limpiar(correo) + "' encontrado=" + (usuario != null)
                    + " longitudContrasena=" + contrasena.length());
        });
    }
}