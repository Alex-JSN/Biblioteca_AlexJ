package com.example.biblioteca_alexj.ui.admin;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.LiveData;

import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.BaseDatos;
import com.example.biblioteca_alexj.datos.repositorio.ResumenRepositorio;
import com.example.biblioteca_alexj.datos.remoto.ClienteApi;
import com.example.biblioteca_alexj.datos.remoto.dto.RespuestaSolicitudes;
import com.example.biblioteca_alexj.sincronizacion.CierreSesion;
import com.example.biblioteca_alexj.sincronizacion.Sincronizacion;
import com.example.biblioteca_alexj.ui.admin.solicitudes.AdminSolicitudesActivity;
import com.example.biblioteca_alexj.ui.autores.ListaAutoresActivity;
import com.example.biblioteca_alexj.ui.editoriales.ListaEditorialesActivity;
import com.example.biblioteca_alexj.ui.libros.ListaLibrosActivity;
import com.example.biblioteca_alexj.ui.prestamos.ListaPrestamosActivity;
import com.example.biblioteca_alexj.ui.usuarios.ListaUsuariosActivity;
import com.example.biblioteca_alexj.util.HiloPrincipal;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.card.MaterialCardView;

import java.util.Objects;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AdminInicioActivity extends AppCompatActivity
{
    private SesionUsuario sesion;
    private GridLayout gridAdmin;
    private TextView tvSync;
    private TextView cntSolicitudes;
    private Call<RespuestaSolicitudes> peticionContador;
    private String claveSesion;
    private String tokenSesion;

    @Override
    protected void onCreate(Bundle estado)
    {
        super.onCreate(estado);

        sesion = new SesionUsuario(this);

        if (!sesion.haySesion() || !sesion.esAdministrador())
        {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        claveSesion = sesion.claveUsuario();
        tokenSesion = sesion.token();

        setContentView(R.layout.activity_admin_inicio);

        gridAdmin = findViewById(R.id.gridAdmin);
        tvSync = findViewById(R.id.tvSync);

        TextView bienvenida = findViewById(R.id.tvBienvenida);
        bienvenida.setText("Hola, bienvenid@ " + sesion.nombre());

        configurarTarjetas();

        Sincronizacion.programarPeriodica(this);
        Sincronizacion.pedirSincronizacion(this);
        Sincronizacion.estado(this).observe(this, infos -> {
            if (sesionValida())
            {
                mostrarEstado();
            }
        });

        mostrarEstado();
    }

    private boolean sesionValida()
    {
        return !isDestroyed() &&
                !isFinishing() &&
                sesion != null &&
                sesion.haySesion() &&
                sesion.esAdministrador() &&
                Objects.equals(claveSesion, sesion.claveUsuario()) &&
                Objects.equals(tokenSesion, sesion.token());
    }

    private void configurarTarjetas()
    {
        ResumenRepositorio resumen = new ResumenRepositorio(this);

        mostrarContador(
                resumen.contarLibros(),
                crearTarjeta("Libros", R.drawable.ic_libros, true, false, () -> abrir(ListaLibrosActivity.class))
        );

        mostrarContador(
                resumen.contarAutores(),
                crearTarjeta("Autores", R.drawable.ic_autores, true, false, () -> abrir(ListaAutoresActivity.class))
        );

        mostrarContador(
                resumen.contarEditoriales(),
                crearTarjeta("Editoriales", R.drawable.ic_editoriales, true, false, () -> abrir(ListaEditorialesActivity.class))
        );

        mostrarContador(
                resumen.contarUsuarios(),
                crearTarjeta("Usuarios", R.drawable.ic_usuarios, true, false, () -> abrir(ListaUsuariosActivity.class))
        );

        mostrarContador(
                resumen.contarPrestamosSinDevolver(),
                crearTarjeta("Préstamos", R.drawable.ic_prestamos, true, false, () -> abrir(ListaPrestamosActivity.class))
        );

        cntSolicitudes = crearTarjeta(
                "Solicitudes",
                R.drawable.ic_solicitudes,
                true,
                false,
                () -> abrir(AdminSolicitudesActivity.class)
        );

        cntSolicitudes.setText("—");

        crearTarjeta(
                "Sincronizar",
                R.drawable.ic_sincronizar,
                false,
                false,
                () -> {
                    Sincronizacion.pedirSincronizacion(this);
                    cargarContadorSolicitudes();
                    Toast.makeText(this, "Sincronización solicitada", Toast.LENGTH_SHORT).show();
                }
        );

        crearTarjeta(
                "Cerrar sesión",
                R.drawable.ic_logout,
                false,
                true,
                () -> CierreSesion.cerrarSesion(this)
        );

        crearTarjeta(
                "Borrar datos",
                R.drawable.ic_eliminar,
                false,
                true,
                () -> CierreSesion.olvidarDispositivo(this)
        );
    }

    private TextView crearTarjeta(
            String titulo,
            int icono,
            boolean tieneContador,
            boolean peligro,
            Runnable accion)
    {
        MaterialCardView tarjeta = new MaterialCardView(
                new ContextThemeWrapper(this, R.style.TarjetaMenu)
        );

        GridLayout.LayoutParams parametros = new GridLayout.LayoutParams(
                GridLayout.spec(GridLayout.UNDEFINED),
                GridLayout.spec(GridLayout.UNDEFINED, 1f)
        );

        parametros.width = 0;
        parametros.height = dp(132);
        parametros.setMargins(dp(5), dp(5), dp(5), dp(5));

        tarjeta.setLayoutParams(parametros);
        tarjeta.setRadius(dp(16));
        tarjeta.setStrokeWidth(dp(1));
        tarjeta.setCardElevation(dp(2));
        tarjeta.setStrokeColor(
                colorTema(com.google.android.material.R.attr.colorOutlineVariant, Color.LTGRAY)
        );
        tarjeta.setCardBackgroundColor(
                colorTema(com.google.android.material.R.attr.colorSurfaceContainer, Color.TRANSPARENT)
        );
        tarjeta.setClickable(true);
        tarjeta.setFocusable(true);

        FrameLayout marco = new FrameLayout(this);
        marco.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));

        LinearLayout interior = new LinearLayout(this);
        interior.setOrientation(LinearLayout.VERTICAL);
        interior.setGravity(Gravity.CENTER);
        interior.setPadding(dp(4), dp(18), dp(4), dp(4));
        interior.setLayoutParams(new FrameLayout.LayoutParams(-1, -1));

        ImageView imagen = new ImageView(this);
        imagen.setLayoutParams(new LinearLayout.LayoutParams(dp(38), dp(38)));
        imagen.setImageResource(icono);
        imagen.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);

        int colorIcono = peligro
                ? colorTema(androidx.appcompat.R.attr.colorError, Color.RED)
                : colorTema(androidx.appcompat.R.attr.colorPrimary, Color.DKGRAY);

        imagen.setImageTintList(ColorStateList.valueOf(colorIcono));
        interior.addView(imagen);

        TextView texto = new TextView(this);
        texto.setText(titulo);
        texto.setTextSize(12);
        texto.setTypeface(null, Typeface.BOLD);
        texto.setGravity(Gravity.CENTER);
        texto.setTextColor(
                colorTema(com.google.android.material.R.attr.colorOnSurface, Color.DKGRAY)
        );
        texto.setPadding(0, dp(8), 0, 0);
        interior.addView(texto);

        marco.addView(interior);

        TextView contador = null;
        if (tieneContador)
        {
            contador = new TextView(
                    new ContextThemeWrapper(this, R.style.ContadorTarjeta)
            );

            FrameLayout.LayoutParams contadorParams = new FrameLayout.LayoutParams(
                    dp(34), dp(34), Gravity.TOP | Gravity.END
            );
            contadorParams.setMargins(0, dp(5), dp(5), 0);
            contador.setLayoutParams(contadorParams);
            contador.setBackgroundResource(R.drawable.bg_contador);
            contador.setGravity(Gravity.CENTER);
            contador.setText("0");
            contador.setTextSize(12);
            contador.setTypeface(null, Typeface.BOLD);
            contador.setTextColor(
                    colorTema(com.google.android.material.R.attr.colorOnPrimary, Color.WHITE)
            );
            marco.addView(contador);
        }

        tarjeta.addView(marco);

        tarjeta.setOnClickListener(v -> {
            if (sesionValida())
            {
                accion.run();
            }
        });

        gridAdmin.addView(tarjeta);
        return contador;
    }

    private void mostrarContador(LiveData<Integer> conteo, TextView contador)
    {
        conteo.observe(this, cantidad -> {
            if (sesionValida())
            {
                contador.setText(String.valueOf(cantidad == null ? 0 : cantidad));
            }
        });
    }

    private void abrir(Class<?> clase)
    {
        startActivity(new Intent(this, clase));
    }

    private void cargarContadorSolicitudes()
    {
        if (!sesionValida() || cntSolicitudes == null)
        {
            return;
        }

        if (peticionContador != null)
        {
            peticionContador.cancel();
        }

        peticionContador = ClienteApi.servicio(this).contadorSolicitudes();
        peticionContador.enqueue(
                new Callback<RespuestaSolicitudes>()
                {
                    @Override
                    public void onResponse(
                            @NonNull Call<RespuestaSolicitudes> call,
                            @NonNull Response<RespuestaSolicitudes> respuesta)
                    {
                        if (!sesionValida() || call != peticionContador || call.isCanceled())
                        {
                            return;
                        }

                        peticionContador = null;

                        if (respuesta.isSuccessful() && respuesta.body() != null)
                        {
                            int total = respuesta.body().total;
                            cntSolicitudes.setText(String.valueOf(total));
                            cntSolicitudes.setContentDescription(total + " solicitudes pendientes de resolver");
                        }
                        else
                        {
                            cntSolicitudes.setText("—");
                        }
                    }

                    @Override
                    public void onFailure(
                            @NonNull Call<RespuestaSolicitudes> call,
                            @NonNull Throwable error)
                    {
                        if (!sesionValida() || call != peticionContador || call.isCanceled())
                        {
                            return;
                        }

                        peticionContador = null;
                        cntSolicitudes.setText("—");
                    }
                }
        );
    }

    private void mostrarEstado()
    {
        if (!sesionValida())
        {
            return;
        }

        String base = sesion.resultadoSync() == null
                ? "Todavía no se ha sincronizado."
                : sesion.resultadoSync();

        tvSync.setText(base);

        BaseDatos.EJECUTOR.execute(() -> {
            int pendientes = CierreSesion.contarPendientes(BaseDatos.obtener(getApplicationContext()));
            HiloPrincipal.ejecutar(() -> {
                if (sesionValida())
                {
                    tvSync.setText(
                            pendientes > 0
                                    ? base + "\nCambios pendientes: " + pendientes
                                    : base
                    );
                }
            });
        });
    }

    private int colorTema(int atributo, int alternativa)
    {
        android.content.res.TypedArray colores = obtainStyledAttributes(new int[]{atributo});
        try
        {
            return colores.getColor(0, alternativa);
        }
        finally
        {
            colores.recycle();
        }
    }

    private int dp(int valor)
    {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onResume()
    {
        super.onResume();
        if (tvSync != null && sesionValida())
        {
            mostrarEstado();
            cargarContadorSolicitudes();
        }
    }

    @Override
    protected void onDestroy()
    {
        if (peticionContador != null)
        {
            peticionContador.cancel();
            peticionContador = null;
        }
        super.onDestroy();
    }
}
