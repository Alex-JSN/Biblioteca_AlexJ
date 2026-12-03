package com.example.biblioteca_alexj.datos.repositorio;

import android.content.Context;
import android.util.Patterns;

import androidx.lifecycle.LiveData;

import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.datos.remoto.ClienteApi;
import com.example.biblioteca_alexj.datos.remoto.ErrorApi;
import com.example.biblioteca_alexj.datos.remoto.ServicioApi;
import com.example.biblioteca_alexj.datos.remoto.dto.RespuestaUsuario;
import com.example.biblioteca_alexj.datos.remoto.dto.SolicitudUsuario;
import com.example.biblioteca_alexj.util.SesionUsuario;

import java.io.IOException;
import java.util.List;

import retrofit2.Response;

public class UsuarioRepositorio extends RepositorioBase
{
    public UsuarioRepositorio(Context contexto)
    {
        super(contexto);
    }

    public LiveData<List<Usuario>> listar()
    {
        return bd.usuarioDao().listar();
    }

    public LiveData<Usuario> observar(String claveUsuario)
    {
        return bd.usuarioDao().observar(claveUsuario);
    }

    // Los usuarios se guardan SIEMPRE en el servidor, porque llevan contraseña
    public void guardar(boolean esNuevo, SolicitudUsuario datos, Resultado resultado)
    {
        ejecutar(resultado, () -> {
            validar(esNuevo, datos);

            Response<RespuestaUsuario> respuesta;
            try
            {
                ServicioApi api = ClienteApi.servicio(contexto);
                respuesta = esNuevo
                        ? api.crearUsuario(datos).execute()
                        : api.editarUsuario(datos.claveUsuario, datos).execute();
            }
            catch (IOException e)
            {
                throw new ReglaException("Necesitas conexión a internet para guardar usuarios.");
            }
            copiarALocal(usuarioDe(respuesta));
        });
    }

    public void eliminar(String claveUsuario, Resultado resultado)
    {
        ejecutar(resultado, () -> {
            Response<RespuestaUsuario> respuesta;
            try
            {
                respuesta = ClienteApi.servicio(contexto).eliminarUsuario(claveUsuario).execute();
            }
            catch (IOException e)
            {
                throw new ReglaException("Necesitas conexión a internet para eliminar usuarios.");
            }
            copiarALocal(usuarioDe(respuesta));   // llega con Eliminado = 1 y sale de la lista
        });
    }

    // El servidor ya guardó: se copia el resultado a la base local para que la lista se actualice
    private void copiarALocal(Usuario usuario)
    {
        usuario.syncPendiente = 0;
        bd.usuarioDao().guardar(usuario);
    }

    private Usuario usuarioDe(Response<RespuestaUsuario> respuesta) throws ReglaException
    {
        if (respuesta.code() == 401)
        {
            new SesionUsuario(contexto).invalidarToken();
            throw new ReglaException(
                    "Tu sesión en el servidor venció. Cierra sesión e inicia de nuevo con internet.");
        }
        if (!respuesta.isSuccessful())
        {
            throw new ReglaException(ErrorApi.mensaje(respuesta));
        }
        exigir(respuesta.body() != null && respuesta.body().usuario != null,
                "Respuesta inesperada del servidor.");
        return respuesta.body().usuario;
    }

    // Las mismas reglas que aplica el servidor, para avisar antes de gastar datos.
    // El servidor las vuelve a comprobar: lo importante es lo que dice él.
    private void validar(boolean esNuevo, SolicitudUsuario d) throws ReglaException
    {
        d.claveUsuario = limpiar(d.claveUsuario);
        d.nombre = limpiar(d.nombre);
        d.paterno = limpiar(d.paterno);
        d.materno = vacioANulo(d.materno);
        d.correo = limpiar(d.correo);
        d.telefono = vacioANulo(d.telefono);
        d.calle = vacioANulo(d.calle);
        d.colonia = vacioANulo(d.colonia);
        d.ciudad = vacioANulo(d.ciudad);
        d.numeroExterior = vacioANulo(d.numeroExterior);

        if (esNuevo)
        {
            exigir(d.claveUsuario.matches("[A-Za-z0-9._-]{1,13}"),
                    "La clave solo puede tener letras, números, punto, guion y guion bajo (máximo 13 caracteres).");
        }
        exigir(!d.nombre.isEmpty() && d.nombre.length() <= 50, "El nombre es obligatorio (máximo 50 caracteres).");
        exigir(!d.paterno.isEmpty() && d.paterno.length() <= 50,
                "El apellido paterno es obligatorio (máximo 50 caracteres).");
        exigir(d.materno == null || d.materno.length() <= 50,
                "El apellido materno no puede pasar de 50 caracteres.");
        exigir(Patterns.EMAIL_ADDRESS.matcher(d.correo).matches() && d.correo.length() <= 255,
                "El correo no es válido.");
        exigir(d.telefono == null || d.telefono.matches("\\d{10}"),
                "El teléfono debe tener exactamente 10 dígitos.");
        exigir("alumno".equals(d.tipoUsuario) || "administrador".equals(d.tipoUsuario),
                "Elige el tipo de usuario.");

        if ("alumno".equals(d.tipoUsuario))
        {
            exigir(d.telefono != null, "Para un alumno es obligatorio indicar el teléfono.");
            exigir(d.calle != null, "Para un alumno es obligatorio indicar la calle.");
            exigir(d.numeroExterior != null, "Para un alumno es obligatorio indicar el número exterior.");
            exigir(d.colonia != null, "Para un alumno es obligatorio indicar la colonia.");
            exigir(d.ciudad != null, "Para un alumno es obligatorio indicar la ciudad.");
        }

        // La contraseña no se recorta: los espacios pueden ser parte de ella
        if (d.contrasena != null && d.contrasena.isEmpty())
        {
            d.contrasena = null;
        }
        if (esNuevo)
        {
            exigir(d.contrasena != null, "La contraseña es obligatoria.");
        }
        exigir(d.contrasena == null || (d.contrasena.length() >= 10 && d.contrasena.length() <= 200),
                "La contraseña debe tener entre 10 y 200 caracteres.");
    }

    private static String vacioANulo(String texto)
    {
        String limpio = limpiar(texto);
        return limpio.isEmpty() ? null : limpio;
    }
}