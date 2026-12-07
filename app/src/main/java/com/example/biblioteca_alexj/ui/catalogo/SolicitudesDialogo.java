package com.example.biblioteca_alexj.ui.catalogo;

import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Typeface;
import android.view.Gravity;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.remoto.ClienteApi;
import com.example.biblioteca_alexj.datos.remoto.dto.LibroCatalogo;
import com.example.biblioteca_alexj.datos.remoto.dto.RespuestaSolicitudes;
import com.example.biblioteca_alexj.datos.remoto.dto.SolicitudPrestamo;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TimeZone;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class SolicitudesDialogo implements DefaultLifecycleObserver
{
    private final AppCompatActivity actividad;
    private final String claveSesion;
    private final String tokenSesion;
    private AlertDialog dialogoActual;
    private AlertDialog dialogoConfirmacion;
    private Call<RespuestaSolicitudes> peticion;
    private boolean destruido;

    public SolicitudesDialogo(AppCompatActivity actividad)
    {
        this.actividad = actividad;
        SesionUsuario sesion = new SesionUsuario(actividad);
        claveSesion = sesion.claveUsuario();
        tokenSesion = sesion.token();
        actividad.getLifecycle().addObserver(this);
    }

    private boolean sesionValida()
    {
        if (destruido || actividad.isDestroyed() || actividad.isFinishing())
        {
            return false;
        }

        SesionUsuario sesion = new SesionUsuario(actividad);
        return sesion.haySesion() &&
                !sesion.esAdministrador() &&
                Objects.equals(claveSesion, sesion.claveUsuario()) &&
                Objects.equals(tokenSesion, sesion.token());
    }

    public void mostrarLibro(LibroCatalogo libro)
    {
        if (!sesionValida() || libro == null)
        {
            return;
        }

        LinearLayout contenido = crearContenedor();

        ImageView portada = new ImageView(actividad);
        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(
                dp(140),
                dp(190)
        );
        parametros.gravity = Gravity.CENTER_HORIZONTAL;
        parametros.bottomMargin = dp(16);
        portada.setLayoutParams(parametros);
        portada.setScaleType(ImageView.ScaleType.FIT_CENTER);
        portada.setContentDescription("Portada de " + libro.titulo);
        contenido.addView(portada);

        agregarDato(contenido, "ISBN", libro.isbn);
        agregarDato(contenido, "Editorial", libro.editorial);
        agregarDato(contenido, "Edición", libro.edicion);

        TextView aviso = texto("El acceso al PDF requiere un préstamo autorizado.", 14);
        aviso.setPadding(0, dp(12), 0, dp(12));
        contenido.addView(aviso);

        TextView estado = texto("Consultando solicitudes...", 14);
        estado.setTypeface(null, Typeface.BOLD);
        contenido.addView(estado);

        MaterialButton btnAccion = crearBoton(
                "Solicitar préstamo",
                R.drawable.ic_prestamos,
                false
        );
        btnAccion.setEnabled(false);
        contenido.addView(btnAccion);

        AlertDialog dialogo = abrirDialogo(libro.titulo, contenido);
        if (dialogo == null)
        {
            return;
        }

        CatalogoAdaptador.cargarPortada(portada, libro.portada);

        dialogo.setOnDismissListener(d -> {
            CatalogoAdaptador.limpiarPortada(portada);
            liberarDialogo(dialogo);
        });

        consultar(
                respuesta -> {
                    SolicitudPrestamo pendiente = null;
                    if (respuesta.solicitudes != null)
                    {
                        for (SolicitudPrestamo solicitud : respuesta.solicitudes)
                        {
                            if (solicitud != null &&
                                    Objects.equals(libro.isbn, solicitud.isbn) &&
                                    solicitud.estaPendiente())
                            {
                                pendiente = solicitud;
                                break;
                            }
                        }
                    }

                    if (pendiente != null)
                    {
                        SolicitudPrestamo solicitud = pendiente;
                        estado.setText("Solicitud pendiente de aprobación");
                        estado.setTextColor(colorEstado("pendiente"));

                        btnAccion.setText("Cancelar solicitud");
                        btnAccion.setIconResource(R.drawable.ic_eliminar);
                        btnAccion.setEnabled(true);
                        btnAccion.setOnClickListener(v -> confirmarCancelacion(solicitud));
                    }
                    else
                    {
                        estado.setText("Puedes solicitar la autorización.");
                        btnAccion.setEnabled(true);
                        btnAccion.setOnClickListener(v -> confirmarSolicitud(libro));
                    }
                },
                error -> {
                    estado.setText(error);
                    btnAccion.setText("Reintentar");
                    btnAccion.setEnabled(true);
                    btnAccion.setOnClickListener(v -> mostrarLibro(libro));
                }
        );
    }

    private void confirmarSolicitud(LibroCatalogo libro)
    {
        confirmar(
                "Solicitar préstamo",
                "¿Deseas solicitar el libro \"" + libro.titulo + "\"?\n\n" +
                        "El administrador deberá autorizarlo antes de que puedas consultar el PDF.",
                "Solicitar",
                () -> enviarSolicitud(libro)
        );
    }

    private void enviarSolicitud(LibroCatalogo libro)
    {
        if (!sesionValida())
        {
            return;
        }

        mostrarCarga("Enviando solicitud...");

        ejecutar(
                ClienteApi.servicio(actividad)
                        .crearSolicitud(Collections.singletonMap("ISBN", libro.isbn)),
                respuesta -> {
                    mensaje(respuesta.mensaje == null ? "Solicitud enviada." : respuesta.mensaje);
                    mostrarHistorial();
                },
                error -> mostrarError(error, () -> mostrarLibro(libro))
        );
    }

    public void mostrarHistorial()
    {
        if (!sesionValida())
        {
            return;
        }

        mostrarCarga("Consultando tus solicitudes...");
        consultar(
                respuesta -> mostrarLista(respuesta.solicitudes),
                error -> mostrarError(error, this::mostrarHistorial)
        );
    }

    private void mostrarLista(List<SolicitudPrestamo> solicitudes)
    {
        if (!sesionValida())
        {
            return;
        }

        LinearLayout contenido = crearContenedor();
        int total = solicitudes == null ? 0 : solicitudes.size();

        TextView encabezado = texto(
                total == 1 ? "1 solicitud registrada" : total + " solicitudes registradas",
                14
        );
        encabezado.setPadding(0, 0, 0, dp(16));
        contenido.addView(encabezado);

        if (total == 0)
        {
            ImageView icono = new ImageView(actividad);
            LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(dp(64), dp(64));
            parametros.gravity = Gravity.CENTER_HORIZONTAL;
            icono.setLayoutParams(parametros);
            icono.setImageResource(R.drawable.ic_catalogo);
            icono.setImageTintList(ColorStateList.valueOf(colorPrimario()));
            contenido.addView(icono);

            TextView vacio = texto(
                    "Todavía no tienes solicitudes.\n\n" +
                            "Selecciona un libro del catálogo para solicitar su préstamo.",
                    15
            );
            vacio.setGravity(Gravity.CENTER);
            vacio.setPadding(0, dp(16), 0, dp(24));
            contenido.addView(vacio);
        }
        else
        {
            for (SolicitudPrestamo solicitud : solicitudes)
            {
                if (solicitud != null)
                {
                    agregarTarjeta(contenido, solicitud);
                }
            }
        }

        MaterialButton actualizar = crearBoton(
                "Actualizar solicitudes",
                R.drawable.ic_sincronizar,
                true
        );
        actualizar.setOnClickListener(v -> mostrarHistorial());
        contenido.addView(actualizar);

        abrirDialogo("Mis solicitudes", contenido);
    }

    private void agregarTarjeta(LinearLayout padre, SolicitudPrestamo solicitud)
    {
        MaterialCardView tarjeta = new MaterialCardView(actividad);
        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        parametros.bottomMargin = dp(12);
        tarjeta.setLayoutParams(parametros);
        tarjeta.setRadius(dp(16));
        tarjeta.setCardElevation(0);
        tarjeta.setStrokeWidth(dp(1));
        tarjeta.setStrokeColor(
                colorTema(com.google.android.material.R.attr.colorOutlineVariant, Color.LTGRAY)
        );
        tarjeta.setCardBackgroundColor(
                colorTema(com.google.android.material.R.attr.colorSurfaceContainer, Color.TRANSPARENT)
        );

        LinearLayout interior = new LinearLayout(actividad);
        interior.setOrientation(LinearLayout.VERTICAL);
        interior.setPadding(dp(16), dp(16), dp(16), dp(16));

        TextView titulo = texto(solicitud.titulo, 17);
        titulo.setTypeface(null, Typeface.BOLD);
        interior.addView(titulo);

        agregarDato(interior, "ISBN", solicitud.isbn);
        agregarDato(interior, "Solicitado", fechaVisible(solicitud.fechaSolicitud));

        TextView estado = texto(solicitud.estadoVisible(), 14);
        estado.setTextColor(colorEstado(solicitud.estado));
        estado.setTypeface(null, Typeface.BOLD);
        estado.setPadding(0, dp(10), 0, dp(8));
        interior.addView(estado);

        agregarDato(interior, "Resuelta", fechaVisible(solicitud.fechaResolucion));
        agregarDato(interior, "Motivo", solicitud.motivo);

        if (solicitud.estaPendiente())
        {
            MaterialButton cancelar = crearBoton(
                    "Cancelar solicitud",
                    R.drawable.ic_eliminar,
                    true
            );
            int rojo = colorEstado("rechazada");
            cancelar.setTextColor(rojo);
            cancelar.setIconTint(ColorStateList.valueOf(rojo));
            cancelar.setStrokeColor(ColorStateList.valueOf(rojo));
            cancelar.setOnClickListener(v -> confirmarCancelacion(solicitud));
            interior.addView(cancelar);
        }

        tarjeta.addView(interior);
        padre.addView(tarjeta);
    }

    private void confirmarCancelacion(SolicitudPrestamo solicitud)
    {
        if (solicitud == null || !solicitud.estaPendiente())
        {
            return;
        }

        confirmar(
                "Cancelar solicitud",
                "¿Deseas cancelar la solicitud de \"" + solicitud.titulo + "\"?",
                "Cancelar solicitud",
                () -> cancelarSolicitud(solicitud)
        );
    }

    private void cancelarSolicitud(SolicitudPrestamo solicitud)
    {
        if (!sesionValida())
        {
            return;
        }

        mostrarCarga("Cancelando solicitud...");

        ejecutar(
                ClienteApi.servicio(actividad)
                        .cancelarSolicitud(Collections.singletonMap("IdSolicitud", solicitud.idSolicitud)),
                respuesta -> {
                    mensaje(respuesta.mensaje == null ? "Solicitud cancelada." : respuesta.mensaje);
                    mostrarHistorial();
                },
                error -> mostrarError(error, this::mostrarHistorial)
        );
    }

    private void consultar(Resultado resultado, Fallo fallo)
    {
        if (!sesionValida())
        {
            return;
        }

        ejecutar(ClienteApi.servicio(actividad).solicitudes(), resultado, fallo);
    }

    private interface Resultado
    {
        void recibir(RespuestaSolicitudes respuesta);
    }

    private interface Fallo
    {
        void recibir(String mensaje);
    }

    private void ejecutar(Call<RespuestaSolicitudes> llamada, Resultado resultado, Fallo fallo)
    {
        if (!sesionValida())
        {
            llamada.cancel();
            return;
        }

        cancelarPeticion();
        peticion = llamada;

        llamada.enqueue(
                new Callback<RespuestaSolicitudes>()
                {
                    @Override
                    public void onResponse(
                            @NonNull Call<RespuestaSolicitudes> call,
                            @NonNull Response<RespuestaSolicitudes> respuesta)
                    {
                        if (!esPeticionActual(call))
                        {
                            return;
                        }

                        peticion = null;

                        if (!respuesta.isSuccessful() || respuesta.body() == null)
                        {
                            fallo.recibir(leerError(respuesta));
                            return;
                        }

                        resultado.recibir(respuesta.body());
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<RespuestaSolicitudes> call,
                            @NonNull Throwable error)
                    {
                        if (!esPeticionActual(call))
                        {
                            return;
                        }

                        peticion = null;
                        fallo.recibir("No se pudo completar la operación. Comprueba tu conexión a Internet.");
                    }
                }
        );
    }

    private boolean esPeticionActual(Call<RespuestaSolicitudes> llamada)
    {
        return sesionValida() && peticion == llamada && !llamada.isCanceled();
    }

    private String leerError(Response<RespuestaSolicitudes> respuesta)
    {
        try (ResponseBody cuerpo = respuesta.errorBody())
        {
            if (cuerpo != null)
            {
                JSONObject json = new JSONObject(cuerpo.string());
                String error = json.optString("error", "");
                if (!error.trim().isEmpty())
                {
                    return error;
                }
            }
        }
        catch (Exception ignorado)
        {
            String err = ignorado.getMessage();
        }

        if (respuesta.code() == 401)
        {
            return "Tu sesión ha vencido. Inicia sesión nuevamente.";
        }

        if (respuesta.code() == 403)
        {
            return "No tienes permiso para esta operación.";
        }

        return "No se pudo completar la operación.";
    }

    private void mostrarCarga(String mensaje)
    {
        LinearLayout contenido = crearContenedor();

        CircularProgressIndicator indicador = new CircularProgressIndicator(actividad);
        indicador.setIndeterminate(true);

        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(dp(48), dp(48));
        parametros.gravity = Gravity.CENTER_HORIZONTAL;
        indicador.setLayoutParams(parametros);
        contenido.addView(indicador);

        TextView descripcion = texto(mensaje, 15);
        descripcion.setGravity(Gravity.CENTER);
        descripcion.setPadding(0, dp(16), 0, dp(16));
        contenido.addView(descripcion);

        abrirDialogo("Solicitudes de préstamo", contenido);
    }

    private void mostrarError(String error, Runnable reintentar)
    {
        if (!sesionValida())
        {
            return;
        }

        LinearLayout contenido = crearContenedor();
        contenido.addView(texto(error, 15));

        MaterialButton boton = crearBoton(
                "Reintentar",
                R.drawable.ic_sincronizar,
                false
        );
        boton.setOnClickListener(v -> reintentar.run());
        contenido.addView(boton);

        abrirDialogo("No se pudo completar", contenido);
    }

    private AlertDialog abrirDialogo(String titulo, LinearLayout contenido)
    {
        if (!sesionValida())
        {
            return null;
        }

        cerrarDialogo();

        ScrollView scroll = new ScrollView(actividad);
        scroll.setFillViewport(false);
        scroll.addView(contenido);

        AlertDialog dialogo = new MaterialAlertDialogBuilder(actividad)
                .setTitle(titulo)
                .setView(scroll)
                .setPositiveButton("Cerrar", null)
                .create();

        dialogoActual = dialogo;
        dialogo.setOnDismissListener(d -> liberarDialogo(dialogo));
        dialogo.show();

        return dialogo;
    }

    private void confirmar(String titulo, String mensaje, String accion, Runnable ejecutar)
    {
        if (!sesionValida())
        {
            return;
        }

        cerrarConfirmacion();

        AlertDialog confirmacion = new MaterialAlertDialogBuilder(actividad)
                .setTitle(titulo)
                .setMessage(mensaje)
                .setNegativeButton("Volver", null)
                .setPositiveButton(
                        accion,
                        (dialogo, cual) -> {
                            if (sesionValida())
                            {
                                ejecutar.run();
                            }
                        }
                )
                .create();

        dialogoConfirmacion = confirmacion;
        confirmacion.setOnDismissListener(d -> {
            if (dialogoConfirmacion == confirmacion)
            {
                dialogoConfirmacion = null;
            }
        });

        confirmacion.show();
    }

    private void cerrarConfirmacion()
    {
        if (dialogoConfirmacion != null)
        {
            AlertDialog anterior = dialogoConfirmacion;
            dialogoConfirmacion = null;
            anterior.dismiss();
        }
    }

    private void liberarDialogo(AlertDialog dialogo)
    {
        if (dialogoActual == dialogo)
        {
            dialogoActual = null;
            cancelarPeticion();
        }
    }

    private void cerrarDialogo()
    {
        cancelarPeticion();
        cerrarConfirmacion();

        if (dialogoActual != null)
        {
            AlertDialog anterior = dialogoActual;
            dialogoActual = null;
            anterior.dismiss();
        }
    }

    private void cancelarPeticion()
    {
        if (peticion != null)
        {
            Call<RespuestaSolicitudes> anterior = peticion;
            peticion = null;
            anterior.cancel();
        }
    }

    private LinearLayout crearContenedor()
    {
        LinearLayout contenedor = new LinearLayout(actividad);
        contenedor.setOrientation(LinearLayout.VERTICAL);
        contenedor.setPadding(dp(20), dp(12), dp(20), dp(16));
        return contenedor;
    }

    private TextView texto(String valor, int tamano)
    {
        TextView texto = new TextView(actividad);
        texto.setText(valor == null ? "" : valor);
        texto.setTextSize(tamano);
        texto.setTextColor(
                colorTema(com.google.android.material.R.attr.colorOnSurface, Color.DKGRAY)
        );
        return texto;
    }

    private void agregarDato(LinearLayout padre, String etiqueta, String valor)
    {
        if (valor == null || valor.trim().isEmpty())
        {
            return;
        }

        TextView campo = texto(etiqueta + ": " + valor, 14);
        campo.setPadding(0, dp(5), 0, dp(5));
        padre.addView(campo);
    }

    private MaterialButton crearBoton(String titulo, int icono, boolean secundario)
    {
        MaterialButton boton = new MaterialButton(actividad);
        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(52)
        );
        parametros.topMargin = dp(10);
        boton.setLayoutParams(parametros);
        boton.setText(titulo);
        boton.setAllCaps(false);
        boton.setCornerRadius(dp(14));
        boton.setIconResource(icono);
        boton.setIconSize(dp(20));
        boton.setIconGravity(MaterialButton.ICON_GRAVITY_TEXT_START);
        boton.setIconPadding(dp(8));
        boton.setInsetTop(0);
        boton.setInsetBottom(0);

        int primario = colorPrimario();
        int sobrePrimario = colorTema(com.google.android.material.R.attr.colorOnPrimary, Color.WHITE);

        if (secundario)
        {
            boton.setBackgroundTintList(ColorStateList.valueOf(Color.TRANSPARENT));
            boton.setStrokeWidth(dp(1));
            boton.setStrokeColor(ColorStateList.valueOf(primario));
            boton.setTextColor(primario);
            boton.setIconTint(ColorStateList.valueOf(primario));
        }
        else
        {
            boton.setBackgroundTintList(ColorStateList.valueOf(primario));
            boton.setTextColor(sobrePrimario);
            boton.setIconTint(ColorStateList.valueOf(sobrePrimario));
        }

        return boton;
    }

    private int colorPrimario()
    {
        return colorTema(androidx.appcompat.R.attr.colorPrimary, Color.DKGRAY);
    }

    private int colorEstado(String estado)
    {
        boolean oscuro = (actividad.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;

        if ("pendiente".equals(estado))
        {
            return Color.parseColor(oscuro ? "#FCD687" : "#946200");
        }

        if ("aprobada".equals(estado))
        {
            return Color.parseColor(oscuro ? "#86EFAC" : "#2E7D32");
        }

        if ("rechazada".equals(estado))
        {
            return Color.parseColor(oscuro ? "#FFB4AB" : "#B3261E");
        }

        return colorTema(com.google.android.material.R.attr.colorOnSurfaceVariant, Color.GRAY);
    }

    private int colorTema(int atributo, int alternativa)
    {
        android.content.res.TypedArray colores = actividad.obtainStyledAttributes(new int[]{atributo});
        try
        {
            return colores.getColor(0, alternativa);
        }
        finally
        {
            colores.recycle();
        }
    }

    private String fechaVisible(String fecha)
    {
        if (fecha == null || fecha.trim().isEmpty())
        {
            return "";
        }

        try
        {
            SimpleDateFormat entrada = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT);
            entrada.setTimeZone(TimeZone.getTimeZone("UTC"));

            Date instante = entrada.parse(fecha.length() >= 19 ? fecha.substring(0, 19) : fecha);
            SimpleDateFormat salida = new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());

            return instante == null ? fecha : salida.format(instante);
        }
        catch (Exception error)
        {
            return fecha;
        }
    }

    private void mensaje(String contenido)
    {
        if (sesionValida())
        {
            Toast.makeText(actividad, contenido, Toast.LENGTH_LONG).show();
        }
    }

    private int dp(int valor)
    {
        return Math.round(valor * actividad.getResources().getDisplayMetrics().density);
    }

    @Override
    public void onDestroy(@NonNull LifecycleOwner owner)
    {
        destruido = true;
        cancelarPeticion();
        cerrarDialogo();
        owner.getLifecycle().removeObserver(this);
    }
}
