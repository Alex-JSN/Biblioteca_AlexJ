
package com.example.biblioteca_alexj.ui.admin.solicitudes;

import android.os.Bundle;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.remoto.ClienteApi;
import com.example.biblioteca_alexj.datos.remoto.dto.RespuestaSolicitudes;
import com.example.biblioteca_alexj.datos.remoto.dto.SolicitudPrestamo;

import com.example.biblioteca_alexj.sincronizacion.Sincronizacion;
import com.example.biblioteca_alexj.util.SesionUsuario;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import org.json.JSONObject;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import okhttp3.ResponseBody;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminSolicitudesActivity extends AppCompatActivity
{
    private static final String[] FILTROS = {
            "Todos",
            "Pendientes",
            "Aprobadas",
            "Rechazadas",
            "Canceladas",
            "Procesando"
    };

    private final List<SolicitudPrestamo> solicitudes =
            new ArrayList<>();

    private AdminSolicitudesAdaptador adaptador;

    private RecyclerView recycler;

    private TextInputEditText etBuscar;

    private MaterialAutoCompleteTextView actvEstado;

    private TextView tvResultados;
    private TextView tvPendientes;
    private TextView tvAprobadas;
    private TextView tvRechazadas;
    private TextView tvVacio;

    private View contenedorVacio;

    private MaterialButton btnReintentar;

    private CircularProgressIndicator progreso;

    private Call<RespuestaSolicitudes> peticion;

    private AlertDialog confirmacion;

    private String claveSesion;
    private String tokenSesion;

    private int filtroSeleccionado = 0;

    private boolean ocupado;
    private boolean cargado;

    @Override
    protected void onCreate(Bundle estado)
    {
        super.onCreate(estado);

        SesionUsuario sesion =
                new SesionUsuario(this);

        if (!sesion.haySesion() ||
                !sesion.esAdministrador())
        {
            finish();
            return;
        }

        claveSesion = sesion.claveUsuario();

        tokenSesion = sesion.token();

        setContentView(
                R.layout.activity_admin_solicitudes
        );

        enlazarVistas();

        configurarToolbar();

        configurarRecycler();

        configurarBusqueda();

        configurarFiltros();

        btnReintentar.setOnClickListener(
                v -> cargarSolicitudes()
        );

        cargarSolicitudes();
    }

    private boolean sesionValida()
    {
        SesionUsuario sesion =
                new SesionUsuario(this);

        return !isFinishing() &&
                !isDestroyed() &&
                sesion.haySesion() &&
                sesion.esAdministrador() &&
                Objects.equals(
                        claveSesion,
                        sesion.claveUsuario()
                ) &&
                Objects.equals(
                        tokenSesion,
                        sesion.token()
                );
    }

    private void enlazarVistas()
    {
        recycler = findViewById(R.id.rvSolicitudes);

        etBuscar = findViewById(R.id.etBuscar);

        actvEstado = findViewById(
                R.id.actvEstadoSolicitud
        );

        tvResultados = findViewById(
                R.id.tvResultadosSolicitudes
        );

        tvPendientes = findViewById(R.id.tvPendientes);

        tvAprobadas = findViewById(R.id.tvAprobadas);

        tvRechazadas = findViewById(R.id.tvRechazadas);

        tvVacio = findViewById(
                R.id.tvVacioSolicitudes
        );

        contenedorVacio = findViewById(
                R.id.contenedorVacioSolicitudes
        );

        btnReintentar = findViewById(
                R.id.btnReintentarSolicitudes
        );

        progreso = findViewById(
                R.id.progresoSolicitudes
        );
    }

    private void configurarToolbar()
    {
        MaterialToolbar toolbar =
                findViewById(
                        R.id.toolbarSolicitudes
                );

        toolbar.setNavigationOnClickListener(
                v -> finish()
        );

        MenuItem actualizar =
                toolbar.getMenu().add(
                        Menu.NONE,
                        1001,
                        0,
                        "Actualizar"
                );

        actualizar.setIcon(
                R.drawable.ic_sincronizar
        );

        actualizar.setShowAsAction(
                MenuItem.SHOW_AS_ACTION_ALWAYS
        );

        toolbar.setOnMenuItemClickListener(item -> {

            if (!ocupado)
            {
                cargarSolicitudes();
            }

            return true;
        });
    }

    private void configurarRecycler()
    {
        adaptador = new AdminSolicitudesAdaptador(
                new AdminSolicitudesAdaptador.Escuchador()
                {
                    @Override
                    public void alAprobar(
                            SolicitudPrestamo solicitud)
                    {
                        confirmarAprobacion(solicitud);
                    }

                    @Override
                    public void alRechazar(
                            SolicitudPrestamo solicitud)
                    {
                        confirmarRechazo(solicitud);
                    }
                }
        );

        recycler.setLayoutManager(
                new LinearLayoutManager(this)
        );

        recycler.setHasFixedSize(true);

        recycler.setItemAnimator(null);

        recycler.setAdapter(adaptador);
    }

    private void configurarBusqueda()
    {
        TextInputLayout tilBuscar =
                findViewById(R.id.tilBuscar);

        tilBuscar.setHint(
                "Buscar alumno, libro o ISBN"
        );

        etBuscar.addTextChangedListener(
                new TextWatcher()
                {
                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after)
                    {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count)
                    {
                        filtrar();
                    }

                    @Override
                    public void afterTextChanged(
                            Editable editable)
                    {
                    }
                }
        );
    }

    private void configurarFiltros()
    {
        ArrayAdapter<String> opciones =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_list_item_1,
                        FILTROS
                );

        actvEstado.setAdapter(opciones);

        actvEstado.setText(
                FILTROS[0],
                false
        );

        actvEstado.setOnItemClickListener(
                (padre, vista, posicion, id) -> {

                    filtroSeleccionado = posicion;

                    filtrar();
                }
        );
    }

    private void cargarSolicitudes()
    {
        if (!sesionValida() || ocupado)
        {
            return;
        }

        cargado = false;

        establecerOcupado(true);

        recycler.setVisibility(View.GONE);

        contenedorVacio.setVisibility(View.GONE);

        tvResultados.setText(
                "Cargando solicitudes..."
        );

        ejecutar(
                ClienteApi.servicio(this)
                        .solicitudesAdmin(),

                respuesta -> {

                    solicitudes.clear();

                    if (respuesta.solicitudes != null)
                    {
                        solicitudes.addAll(
                                respuesta.solicitudes
                        );

                        solicitudes.removeAll(
                                Collections.singleton(null)
                        );
                    }

                    cargado = true;

                    mostrarContadores();

                    filtrar();
                },

                this::mostrarError
        );
    }

    private void mostrarContadores()
    {
        int pendientes = 0;
        int aprobadas = 0;
        int rechazadas = 0;

        for (SolicitudPrestamo s : solicitudes)
        {
            if (s.estaPendiente() ||
                    s.estaProcesando())
            {
                pendientes++;
            }
            else if (s.estaAprobada())
            {
                aprobadas++;
            }
            else if ("rechazada".equals(s.estado))
            {
                rechazadas++;
            }
        }

        tvPendientes.setText(
                pendientes + "\nPendientes"
        );

        tvAprobadas.setText(
                aprobadas + "\nAprobadas"
        );

        tvRechazadas.setText(
                rechazadas + "\nRechazadas"
        );

        tvPendientes.setTextColor(
                AdminSolicitudesAdaptador.colorEstado(
                        tvPendientes,
                        "pendiente"
                )
        );

        tvAprobadas.setTextColor(
                AdminSolicitudesAdaptador.colorEstado(
                        tvAprobadas,
                        "aprobada"
                )
        );

        tvRechazadas.setTextColor(
                AdminSolicitudesAdaptador.colorEstado(
                        tvRechazadas,
                        "rechazada"
                )
        );
    }

    private void filtrar()
    {
        if (!cargado || ocupado)
        {
            return;
        }

        String consulta =
                normalizar(
                        etBuscar.getText() == null
                                ? ""
                                : etBuscar.getText().toString()
                ).trim();

        List<SolicitudPrestamo> resultado =
                new ArrayList<>();

        for (SolicitudPrestamo s : solicitudes)
        {
            if (!coincideEstado(s))
            {
                continue;
            }

            String contenido =
                    normalizar(s.titulo) + " " +
                            normalizar(s.nombreUsuario) + " " +
                            normalizar(s.claveUsuario) + " " +
                            normalizar(s.isbn);

            boolean coincide = true;

            for (String palabra :
                    consulta.split("\\s+"))
            {
                if (!contenido.contains(palabra))
                {
                    coincide = false;
                    break;
                }
            }

            if (coincide)
            {
                resultado.add(s);
            }
        }

        adaptador.submitList(resultado);

        tvResultados.setText(
                resultado.size() == 1
                        ? "1 solicitud encontrada"
                        : resultado.size() +
                        " solicitudes encontradas"
        );

        recycler.setVisibility(
                resultado.isEmpty()
                        ? View.GONE
                        : View.VISIBLE
        );

        contenedorVacio.setVisibility(
                resultado.isEmpty()
                        ? View.VISIBLE
                        : View.GONE
        );

        btnReintentar.setVisibility(View.GONE);

        tvVacio.setText(
                "No se encontraron solicitudes."
        );
    }

    private boolean coincideEstado(
            SolicitudPrestamo solicitud)
    {
        switch (filtroSeleccionado)
        {
            case 1:
                return solicitud.estaPendiente();

            case 2:
                return solicitud.estaAprobada();

            case 3:
                return "rechazada".equals(
                        solicitud.estado
                );

            case 4:
                return "cancelada".equals(
                        solicitud.estado
                );

            case 5:
                return solicitud.estaProcesando();

            default:
                return true;
        }
    }

    private String normalizar(String texto)
    {
        return texto == null
                ? ""
                : Normalizer.normalize(
                        texto,
                        Normalizer.Form.NFD
                )
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
    }

    private void confirmarAprobacion(
            SolicitudPrestamo solicitud)
    {
        if (ocupado ||
                !sesionValida() ||
                !solicitud.puedeAprobarse())
        {
            return;
        }

        confirmacion =
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Aprobar préstamo")
                        .setMessage(
                                "Libro: " + solicitud.titulo +
                                        "\nAlumno: " +
                                        solicitud.nombreUsuario +
                                        "\n\nSe registrará un préstamo " +
                                        "y se autorizará el acceso al PDF."
                        )
                        .setNegativeButton("Cancelar", null)
                        .setPositiveButton(
                                "Aprobar",
                                (d, cual) ->
                                        resolver(
                                                solicitud,
                                                true,
                                                ""
                                        )
                        )
                        .show();
    }

    private void confirmarRechazo(
            SolicitudPrestamo solicitud)
    {
        if (ocupado ||
                !sesionValida() ||
                !solicitud.estaPendiente())
        {
            return;
        }

        TextInputLayout campo =
                new TextInputLayout(this);

        int margen = Math.round(
                20 * getResources()
                        .getDisplayMetrics()
                        .density
        );

        campo.setPadding(
                margen,
                margen,
                margen,
                margen
        );

        campo.setHint(
                "Motivo del rechazo"
        );

        TextInputEditText motivo =
                new TextInputEditText(campo.getContext());

        motivo.setMinLines(3);

        motivo.setMaxLines(5);

        motivo.setFilters(
                new InputFilter[]{
                        new InputFilter.LengthFilter(255)
                }
        );

        campo.addView(motivo);

        confirmacion =
                new MaterialAlertDialogBuilder(this)
                        .setTitle("Rechazar solicitud")
                        .setView(campo)
                        .setNegativeButton("Volver", null)
                        .setPositiveButton("Rechazar", null)
                        .create();

        confirmacion.show();

        confirmacion.getButton(
                AlertDialog.BUTTON_POSITIVE
        ).setOnClickListener(v -> {

            String texto =
                    motivo.getText() == null
                            ? ""
                            : motivo.getText()
                            .toString().trim();

            if (texto.isEmpty())
            {
                campo.setError(
                        "Escribe un motivo."
                );

                return;
            }

            confirmacion.dismiss();

            resolver(
                    solicitud,
                    false,
                    texto
            );
        });
    }

    private void resolver(
            SolicitudPrestamo solicitud,
            boolean aprobar,
            String motivo)
    {
        if (ocupado || !sesionValida())
        {
            return;
        }

        Map<String, String> datos =
                new HashMap<>();

        datos.put(
                "IdSolicitud",
                solicitud.idSolicitud
        );

        if (!aprobar)
        {
            datos.put("Motivo", motivo);
        }

        establecerOcupado(true);

        Call<RespuestaSolicitudes> llamada =
                aprobar
                        ? ClienteApi.servicio(this)
                        .aprobarSolicitud(datos)
                        : ClienteApi.servicio(this)
                        .rechazarSolicitud(datos);

        ejecutar(
                llamada,

                respuesta -> {

                    Toast.makeText(
                            this,
                            respuesta.mensaje == null
                                    ? "Solicitud resuelta."
                                    : respuesta.mensaje,
                            Toast.LENGTH_LONG
                    ).show();

                    if (aprobar)
                    {
                        Sincronizacion.pedirSincronizacion(
                                getApplicationContext()
                        );
                    }

                    cargarSolicitudes();
                },

                error -> {

                    new MaterialAlertDialogBuilder(this)
                            .setTitle(
                                    "No se pudo completar"
                            )
                            .setMessage(error)
                            .setPositiveButton(
                                    "Aceptar",
                                    (d, cual) ->
                                            cargarSolicitudes()
                            )
                            .show();
                }
        );
    }

    private interface Resultado
    {
        void recibir(RespuestaSolicitudes respuesta);
    }

    private interface Fallo
    {
        void recibir(String mensaje);
    }

    private void ejecutar(
            Call<RespuestaSolicitudes> llamada,
            Resultado resultado,
            Fallo fallo)
    {
        if (peticion != null)
        {
            peticion.cancel();
        }

        peticion = llamada;

        llamada.enqueue(
                new Callback<RespuestaSolicitudes>()
                {
                    @Override
                    public void onResponse(
                            @NonNull Call<RespuestaSolicitudes> call,
                            @NonNull Response<RespuestaSolicitudes> respuesta)
                    {
                        if (!esPeticionValida(call))
                        {
                            return;
                        }

                        peticion = null;

                        establecerOcupado(false);

                        if (!respuesta.isSuccessful() ||
                                respuesta.body() == null)
                        {
                            fallo.recibir(
                                    leerError(respuesta)
                            );

                            return;
                        }

                        resultado.recibir(respuesta.body());
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<RespuestaSolicitudes> call,
                            @NonNull Throwable error)
                    {
                        if (!esPeticionValida(call))
                        {
                            return;
                        }

                        peticion = null;

                        establecerOcupado(false);

                        fallo.recibir(
                                "No se pudo conectar con " +
                                        "el servidor. Actualiza las " +
                                        "solicitudes antes de reintentar."
                        );
                    }
                }
        );
    }

    private boolean esPeticionValida(
            Call<RespuestaSolicitudes> llamada)
    {
        return peticion == llamada &&
                !llamada.isCanceled() &&
                sesionValida();
    }

    private void establecerOcupado(boolean valor)
    {
        ocupado = valor;

        progreso.setVisibility(
                valor ? View.VISIBLE : View.GONE
        );

        etBuscar.setEnabled(!valor);

        actvEstado.setEnabled(!valor);

        adaptador.establecerOcupado(valor);
    }

    private void mostrarError(String mensaje)
    {
        cargado = false;

        recycler.setVisibility(View.GONE);

        contenedorVacio.setVisibility(View.VISIBLE);

        btnReintentar.setVisibility(View.VISIBLE);

        tvResultados.setText(
                "Solicitudes no disponibles"
        );

        tvVacio.setText(mensaje);
    }

    private String leerError(
            Response<RespuestaSolicitudes> respuesta)
    {
        try (ResponseBody cuerpo =
                     respuesta.errorBody())
        {
            if (cuerpo != null)
            {
                JSONObject json =
                        new JSONObject(cuerpo.string());

                String mensaje =
                        json.optString("error", "");

                if (!mensaje.isEmpty())
                {
                    return mensaje;
                }
            }
        }
        catch (Exception ignorado)
        {
        }

        return "No se pudo completar la operación.";
    }

    @Override
    protected void onResume()
    {
        super.onResume();

        if (claveSesion != null &&
                !sesionValida())
        {
            finish();
        }
    }

    @Override
    protected void onDestroy()
    {
        if (peticion != null)
        {
            peticion.cancel();

            peticion = null;
        }

        if (confirmacion != null)
        {
            confirmacion.dismiss();

            confirmacion = null;
        }

        super.onDestroy();
    }
}
