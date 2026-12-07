package com.example.biblioteca_alexj.ui.catalogo;

import android.app.Application;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.example.biblioteca_alexj.datos.remoto.dto.LibroCatalogo;
import com.example.biblioteca_alexj.util.SesionUsuario;

import java.io.File;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;

public class CatalogoViewModel extends AndroidViewModel
{
    public enum Estado
    {
        INICIAL,
        CARGANDO,
        CARGADO,
        ERROR
    }

    private final MutableLiveData<Estado> estado = new MutableLiveData<>(Estado.INICIAL);
    private final MutableLiveData<List<LibroCatalogo>> resultados = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<String> mensajeError = new MutableLiveData<>("");
    private final Handler principal = new Handler(Looper.getMainLooper());
    private static final long INTERVALO_PORTADAS = 200;
    private final Set<String> portadasNuevas = new HashSet<>();
    private boolean actualizacionProgramada;
    private CatalogoRepositorio repositorio;
    private String claveSesion;
    private String tokenSesion;
    private String consultaActual = "";
    private boolean cargado;
    private boolean consultando;
    private boolean destruido;
    private long generacion;

    private static final class LibroIndexado
    {
        final LibroCatalogo libro;
        final String contenido;
        final String isbn;

        LibroIndexado(LibroCatalogo libro)
        {
            this.libro = libro;
            contenido = normalizar(libro.titulo) + " " +
                    normalizar(libro.isbn) + " " +
                    normalizar(libro.editorial) + " " +
                    normalizar(libro.edicion);
            isbn = normalizar(libro.isbn).replace("-", "").replace(" ", "");
        }
    }

    private final List<LibroIndexado> indice = new ArrayList<>();

    public CatalogoViewModel(@NonNull Application aplicacion)
    {
        super(aplicacion);
    }

    public LiveData<Estado> obtenerEstado()
    {
        return estado;
    }

    public LiveData<List<LibroCatalogo>> obtenerResultados()
    {
        return resultados;
    }

    public LiveData<String> obtenerMensajeError()
    {
        return mensajeError;
    }

    public String obtenerConsultaActual()
    {
        return consultaActual;
    }

    public boolean estaCargado()
    {
        return cargado;
    }

    public void cargar(boolean forzar)
    {
        if (destruido)
        {
            return;
        }

        SesionUsuario sesion = new SesionUsuario(getApplication());
        String clave = sesion.claveUsuario();
        String token = sesion.token();

        if (!sesion.haySesion() || clave == null || token == null || token.trim().isEmpty())
        {
            cerrarRepositorio();
            limpiarDatos();
            publicarError("Debes iniciar sesión nuevamente.");
            return;
        }

        boolean cambioSesion = !Objects.equals(claveSesion, clave) || !Objects.equals(tokenSesion, token);
        if (cambioSesion)
        {
            cerrarRepositorio();
            limpiarDatos();
            claveSesion = clave;
            tokenSesion = token;
        }

        if (!forzar && (cargado || consultando))
        {
            return;
        }

        cerrarRepositorio();
        consultando = true;
        mensajeError.setValue("");

        if (!cargado)
        {
            estado.setValue(Estado.CARGANDO);
        }

        repositorio = new CatalogoRepositorio(getApplication(), claveSesion, tokenSesion);
        final long idGeneracion = generacion;

        repositorio.cargar(
                !cargado,
                new CatalogoRepositorio.Escuchador()
                {
                    @Override
                    public void alRecibirCatalogo(List<LibroCatalogo> libros, boolean actualizado)
                    {
                        if (!generacionValida(idGeneracion))
                        {
                            return;
                        }

                        prepararIndice(libros);
                        cargado = true;
                        if (actualizado)
                        {
                            consultando = false;
                        }
                        aplicarFiltro();
                        estado.setValue(Estado.CARGADO);
                    }

                    @Override
                    public void alRecibirPortada(String nombre)
                    {
                        if (!generacionValida(idGeneracion))
                        {
                            return;
                        }
                        programarActualizacionPortada(nombre);
                    }

                    @Override
                    public void alError(String mensaje, boolean accesoDenegado)
                    {
                        if (!generacionValida(idGeneracion))
                        {
                            return;
                        }

                        consultando = false;
                        mensajeError.setValue(mensaje);

                        if (accesoDenegado)
                        {
                            cerrarRepositorio();
                            limpiarDatos();
                            publicarError(mensaje);
                            return;
                        }

                        if (cargado)
                        {
                            marcarEstadosSinActualizar();
                            aplicarFiltro();
                            estado.setValue(Estado.CARGADO);
                        }
                        else
                        {
                            publicarError(mensaje);
                        }
                    }
                }
        );
    }

    private void prepararIndice(List<LibroCatalogo> libros)
    {
        indice.clear();
        if (libros == null)
        {
            return;
        }

        for (LibroCatalogo libro : libros)
        {
            if (libro == null || libro.isbn == null || libro.titulo == null)
            {
                continue;
            }
            indice.add(new LibroIndexado(libro));
        }
    }

    public void buscar(String consulta)
    {
        consultaActual = consulta == null ? "" : consulta;
        if (cargado)
        {
            aplicarFiltro();
        }
    }

    private void aplicarFiltro()
    {
        String texto = normalizar(consultaActual).trim();
        String[] palabras = texto.isEmpty() ? new String[0] : texto.split("\\s+");
        String[] palabrasIsbn = new String[palabras.length];

        for (int i = 0; i < palabras.length; i++)
        {
            palabrasIsbn[i] = palabras[i].replace("-", "");
        }

        List<LibroCatalogo> filtrados = new ArrayList<>();

        for (LibroIndexado elemento : indice)
        {
            boolean coincide = true;

            for (int i = 0; i < palabras.length; i++)
            {
                boolean coincideTexto = elemento.contenido.contains(palabras[i]);
                boolean coincideIsbn = !palabrasIsbn[i].isEmpty() && elemento.isbn.contains(palabrasIsbn[i]);

                if (!coincideTexto && !coincideIsbn)
                {
                    coincide = false;
                    break;
                }
            }

            if (coincide)
            {
                filtrados.add(elemento.libro);
            }
        }

        resultados.setValue(Collections.unmodifiableList(filtrados));
    }

    private void programarActualizacionPortada(String nombre)
    {
        portadasNuevas.add(nombre);
        if (actualizacionProgramada)
        {
            return;
        }

        actualizacionProgramada = true;
        principal.postDelayed(this::actualizarPortadas, INTERVALO_PORTADAS);
    }

    private void actualizarPortadas()
    {
        actualizacionProgramada = false;

        if (destruido || !cargado)
        {
            portadasNuevas.clear();
            return;
        }

        boolean huboCambios = false;

        for (int i = 0; i < indice.size(); i++)
        {
            LibroCatalogo libro = indice.get(i).libro;
            if (!portadasNuevas.contains(libro.portada))
            {
                continue;
            }

            File archivo = CatalogoAlmacenLocal.archivoPortada(getApplication(), libro.portada);
            boolean actualizado = true;

            if (libro instanceof CatalogoRepositorio.LibroLocal)
            {
                actualizado = ((CatalogoRepositorio.LibroLocal) libro).estadoActualizado;
            }

            LibroCatalogo nuevo = new CatalogoRepositorio.LibroLocal(libro, archivo, actualizado);
            indice.set(i, new LibroIndexado(nuevo));
            huboCambios = true;
        }

        portadasNuevas.clear();
        if (huboCambios)
        {
            aplicarFiltro();
        }
    }

    private void marcarEstadosSinActualizar()
    {
        for (int i = 0; i < indice.size(); i++)
        {
            LibroCatalogo libro = indice.get(i).libro;
            File archivo = null;

            if (libro instanceof CatalogoRepositorio.LibroLocal)
            {
                archivo = ((CatalogoRepositorio.LibroLocal) libro).archivoPortada;
            }

            indice.set(i, new LibroIndexado(new CatalogoRepositorio.LibroLocal(libro, archivo, false)));
        }
    }

    private static String normalizar(String texto)
    {
        if (texto == null)
        {
            return "";
        }

        return Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    public boolean sesionVigente()
    {
        if (destruido)
        {
            return false;
        }

        SesionUsuario sesion = new SesionUsuario(getApplication());
        return sesion.haySesion() &&
                Objects.equals(claveSesion, sesion.claveUsuario()) &&
                Objects.equals(tokenSesion, sesion.token());
    }

    private boolean generacionValida(long id)
    {
        return !destruido && generacion == id && sesionVigente();
    }

    private void publicarError(String mensaje)
    {
        consultando = false;
        mensajeError.setValue(mensaje);
        estado.setValue(Estado.ERROR);
    }

    private void limpiarDatos()
    {
        cargado = false;
        consultando = false;
        indice.clear();
        resultados.setValue(Collections.emptyList());
    }

    private void cerrarRepositorio()
    {
        generacion++;
        principal.removeCallbacksAndMessages(null);
        actualizacionProgramada = false;
        portadasNuevas.clear();

        if (repositorio != null)
        {
            repositorio.cerrar();
            repositorio = null;
        }
        consultando = false;
    }

    @Override
    protected void onCleared()
    {
        destruido = true;
        cerrarRepositorio();
        indice.clear();
        claveSesion = null;
        tokenSesion = null;
        super.onCleared();
    }
}
