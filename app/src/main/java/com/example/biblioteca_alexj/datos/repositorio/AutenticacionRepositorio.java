package com.example.biblioteca_alexj.datos.repositorio;

import android.content.Context;

import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.datos.remoto.ClienteApi;
import com.example.biblioteca_alexj.datos.remoto.ErrorApi;
import com.example.biblioteca_alexj.datos.remoto.dto.RespuestaLogin;
import com.example.biblioteca_alexj.datos.remoto.dto.SolicitudLogin;
import com.example.biblioteca_alexj.sincronizacion.CierreSesion;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.example.biblioteca_alexj.util.VerificadorLocal;

import java.io.IOException;
import retrofit2.Response;

public class AutenticacionRepositorio extends RepositorioBase
{
    private final SesionUsuario sesion;

    public AutenticacionRepositorio(Context contexto)
    {
        super(contexto);
        this.sesion = new SesionUsuario(contexto);
    }

    public void iniciarSesion(String correo, String contrasena, Resultado resultado)
    {
        ejecutar(resultado, false, () -> {
            String correoLimpio = limpiar(correo);
            exigir(!correoLimpio.isEmpty() && contrasena != null && !contrasena.isEmpty(),
                    "Escribe tu correo y tu contraseña.");

            Response<RespuestaLogin> respuesta;
            try
            {
                respuesta = ClienteApi.servicio(contexto)
                        .login(new SolicitudLogin(correoLimpio, contrasena))
                        .execute();
            }
            catch (IOException e)
            {
                // No hay conexión: se intenta entrar con lo que ya hay en el teléfono
                entrarSinConexion(correoLimpio, contrasena);
                return;
            }

            if (!respuesta.isSuccessful())
            {
                throw new ReglaException(ErrorApi.mensaje(respuesta));
            }

            RespuestaLogin cuerpo = respuesta.body();
            exigir(cuerpo != null && cuerpo.token != null && cuerpo.usuario != null,
                    "Respuesta inesperada del servidor.");

            Usuario usuario = cuerpo.usuario;

            // Si en este teléfono había datos de OTRA persona, se borran antes de continuar
            String propietario = sesion.propietarioLocal();
            if (propietario != null && !propietario.equals(usuario.claveUsuario))
            {
                CierreSesion.borrarDatosLocales(contexto);
            }

            usuario.syncPendiente = 0;
            bd.usuarioDao().guardar(usuario);
            sesion.iniciar(usuario.claveUsuario, usuario.nombre, usuario.tipoUsuario,
                    correoLimpio, cuerpo.token, VerificadorLocal.crear(contrasena));
        });
    }

    // Solo funciona con la misma cuenta que ya inició sesión antes en este teléfono
    private void entrarSinConexion(String correo, String contrasena) throws ReglaException
    {
        exigir(sesion.bloqueadoHasta() <= System.currentTimeMillis(),
                "Demasiados intentos. Espera unos minutos e inténtalo de nuevo.");

        boolean hayCuentaLocal = sesion.propietarioLocal() != null
                && sesion.verificador() != null
                && correo.equalsIgnoreCase(sesion.correoLocal());

        if (!hayCuentaLocal || !VerificadorLocal.coincide(sesion.verificador(), contrasena))
        {
            sesion.registrarFalloSinConexion();
            // Mismo mensaje en todos los casos: no revela si el correo existe
            throw new ReglaException("Sin conexión: solo puedes entrar sin internet con la cuenta "
                    + "que ya usaste en este teléfono y con su contraseña.");
        }

        sesion.reactivar();
    }
}