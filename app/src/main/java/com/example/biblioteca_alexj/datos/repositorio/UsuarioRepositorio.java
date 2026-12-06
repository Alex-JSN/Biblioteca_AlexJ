package com.example.biblioteca_alexj.datos.repositorio;

import android.content.Context;
import android.util.Patterns;

import androidx.lifecycle.LiveData;

import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.datos.remoto.dto.SolicitudUsuario;
import com.example.biblioteca_alexj.util.AlmacenSeguro;
import com.example.biblioteca_alexj.util.Fechas;
import com.example.biblioteca_alexj.util.SesionUsuario;

import java.util.List;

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

    // Se guarda en el teléfono y queda pendiente; el servidor lo recibe en la próxima sincronización
    public void guardar(boolean esNuevo, SolicitudUsuario datos, Resultado resultado)
    {
        ejecutar(resultado, () -> {
            validar(esNuevo, datos);

            String claveActual = new SesionUsuario(contexto).claveUsuario();
            if (!esNuevo && datos.claveUsuario.equals(claveActual))
            {
                exigir("administrador".equals(datos.tipoUsuario),
                        "No puedes quitarte a ti mismo el rol de administrador.");
            }

            Usuario existente = bd.usuarioDao().obtener(datos.claveUsuario);
            if (esNuevo)
            {
                // Una clave de un usuario eliminado se puede reutilizar (se reactiva)
                exigir(existente == null || existente.eliminado == 1, "Ya existe un usuario con esa clave.");
            }
            else
            {
                exigir(existente != null && existente.eliminado == 0, "El usuario no existe.");
            }
            exigir(bd.usuarioDao().contarCorreoDeOtro(datos.correo, datos.claveUsuario) == 0,
                    "Ya existe otro usuario con ese correo.");

            Usuario usuario = (existente != null) ? existente : new Usuario();
            usuario.claveUsuario = datos.claveUsuario;
            usuario.nombre = datos.nombre;
            usuario.paterno = datos.paterno;
            usuario.materno = datos.materno;
            usuario.telefono = datos.telefono;
            usuario.correo = datos.correo;
            usuario.tipoUsuario = datos.tipoUsuario;
            usuario.calle = datos.calle;
            usuario.colonia = datos.colonia;
            usuario.ciudad = datos.ciudad;
            usuario.numeroExterior = datos.numeroExterior;
            usuario.eliminado = 0;
            usuario.actualizadoEn = Fechas.ahoraUtc();
            usuario.syncPendiente = 1;

            // Si se escribió una contraseña, se guarda CIFRADA hasta que el servidor la reciba.
            // Si no, se conserva la que ya estaba pendiente (por ejemplo, de un usuario aún sin enviar).
            if (datos.contrasena != null)
            {
                usuario.contrasenaPendiente = AlmacenSeguro.cifrar(datos.contrasena);
            }

            bd.usuarioDao().guardar(usuario);
        });
    }

    public void eliminar(String claveUsuario, Resultado resultado)
    {
        ejecutar(resultado, () -> {
            exigir(!claveUsuario.equals(new SesionUsuario(contexto).claveUsuario()),
                    "No puedes eliminar tu propia cuenta.");
            exigir(bd.usuarioDao().contarPrestamosActivos(claveUsuario) == 0,
                    "No se puede eliminar: el usuario tiene libros sin devolver.");

            bd.usuarioDao().eliminar(claveUsuario, Fechas.ahoraUtc());
        });
    }

    // Las mismas reglas que aplica el servidor, para avisar de inmediato.
    // El servidor las vuelve a comprobar al recibir el usuario.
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
        exigir(!d.nombre.isEmpty() && d.nombre.length() <= 50,
                "El nombre es obligatorio (máximo 50 caracteres).");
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