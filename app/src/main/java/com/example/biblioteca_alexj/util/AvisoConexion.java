package com.example.biblioteca_alexj.util;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.biblioteca_alexj.R;
import com.google.android.material.card.MaterialCardView;

public final class AvisoConexion
{
    private static final long DURACION_EN_LINEA = 4000;
    private static final long DURACION_SIN_CONEXION = 6000;
    private static final Handler HANDLER = new Handler(Looper.getMainLooper());
    private static View avisoActual;
    private static Runnable tareaOcultar;

    private AvisoConexion()
    {
    }

    public static void mostrar(Activity actividad, boolean enLinea, String mensaje)
    {
        if (actividad == null || actividad.isFinishing() || actividad.isDestroyed())
        {
            return;
        }

        actividad.runOnUiThread(() -> {
            if (actividad.isFinishing() || actividad.isDestroyed())
            {
                return;
            }

            eliminarAnterior();

            View decor = actividad.getWindow().getDecorView();
            if (!(decor instanceof ViewGroup))
            {
                return;
            }

            ViewGroup raiz = (ViewGroup) decor;

            MaterialCardView tarjeta = (MaterialCardView) LayoutInflater.from(actividad)
                    .inflate(R.layout.componente_aviso_conexion, raiz, false);

            FrameLayout contenedorIcono = tarjeta.findViewById(R.id.contenedorIconoConexion);
            ImageView icono = tarjeta.findViewById(R.id.ivConexion);
            TextView titulo = tarjeta.findViewById(R.id.tvTituloConexion);
            TextView descripcion = tarjeta.findViewById(R.id.tvMensajeConexion);

            boolean modoOscuro = (actividad.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;

            int colorFondo;
            int colorTexto;
            int colorIcono;
            int colorBorde;

            if (enLinea)
            {
                colorFondo = Color.parseColor(modoOscuro ? "#163D2C" : "#DCFCE7");
                colorTexto = Color.parseColor(modoOscuro ? "#A7F3D0" : "#166534");
                colorIcono = Color.parseColor("#16834B");
                colorBorde = Color.parseColor(modoOscuro ? "#357A55" : "#86D5A4");
                icono.setImageResource(R.drawable.ic_wifi_conectado);
                titulo.setText("Conexión restablecida");
            }
            else
            {
                colorFondo = Color.parseColor(modoOscuro ? "#481F24" : "#FEE2E2");
                colorTexto = Color.parseColor(modoOscuro ? "#FECACA" : "#991B1B");
                colorIcono = Color.parseColor("#C62828");
                colorBorde = Color.parseColor(modoOscuro ? "#8C4148" : "#F4A4A4");
                icono.setImageResource(R.drawable.ic_wifi_desconectado);
                titulo.setText("Sin conexión a Internet");
            }

            tarjeta.setCardBackgroundColor(colorFondo);
            tarjeta.setStrokeColor(colorBorde);
            titulo.setTextColor(colorTexto);
            descripcion.setTextColor(colorTexto);
            descripcion.setText(mensaje);

            GradientDrawable fondoIcono = new GradientDrawable();
            fondoIcono.setShape(GradientDrawable.OVAL);
            fondoIcono.setColor(colorIcono);
            contenedorIcono.setBackground(fondoIcono);

            FrameLayout.LayoutParams parametros = new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
            );

            parametros.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
            int margen = dp(actividad, 16);
            parametros.leftMargin = margen;
            parametros.rightMargin = margen;
            parametros.topMargin = obtenerMargenSuperior(actividad);

            tarjeta.setLayoutParams(parametros);
            tarjeta.setElevation(dp(actividad, 12));
            tarjeta.setAlpha(0f);
            tarjeta.setTranslationY(-dp(actividad, 100));

            raiz.addView(tarjeta);
            avisoActual = tarjeta;

            ViewCompat.setOnApplyWindowInsetsListener(tarjeta, (vista, insets) -> {
                Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
                Insets recorte = insets.getInsets(WindowInsetsCompat.Type.displayCutout());

                parametros.topMargin = Math.max(barras.top, recorte.top) + dp(actividad, 10);
                parametros.leftMargin = margen + Math.max(barras.left, recorte.left);
                parametros.rightMargin = margen + Math.max(barras.right, recorte.right);

                vista.setLayoutParams(parametros);
                return insets;
            });

            ViewCompat.requestApplyInsets(tarjeta);

            tarjeta.animate()
                    .translationY(0f)
                    .alpha(1f)
                    .setDuration(320)
                    .setInterpolator(new DecelerateInterpolator())
                    .start();

            tarjeta.setOnClickListener(vista -> ocultar(tarjeta));

            long duracion = enLinea ? DURACION_EN_LINEA : DURACION_SIN_CONEXION;
            tareaOcultar = () -> ocultar(tarjeta);
            HANDLER.postDelayed(tareaOcultar, duracion);
        });
    }

    private static void ocultar(View vista)
    {
        if (avisoActual != vista)
        {
            return;
        }

        if (tareaOcultar != null)
        {
            HANDLER.removeCallbacks(tareaOcultar);
            tareaOcultar = null;
        }

        vista.animate().cancel();
        vista.animate()
                .translationY(-vista.getHeight() - dp(vista, 24))
                .alpha(0f)
                .setDuration(250)
                .setInterpolator(new AccelerateInterpolator())
                .withEndAction(() -> {
                    quitarVista(vista);
                    if (avisoActual == vista)
                    {
                        avisoActual = null;
                    }
                })
                .start();
    }

    public static void limpiar(Activity actividad)
    {
        if (avisoActual == null || actividad == null)
        {
            return;
        }

        View decor = actividad.getWindow().getDecorView();
        if (avisoActual.getParent() == decor)
        {
            eliminarAnterior();
        }
    }

    private static void eliminarAnterior()
    {
        if (tareaOcultar != null)
        {
            HANDLER.removeCallbacks(tareaOcultar);
            tareaOcultar = null;
        }

        if (avisoActual != null)
        {
            View anterior = avisoActual;
            avisoActual = null;
            anterior.animate().cancel();
            quitarVista(anterior);
        }
    }

    private static void quitarVista(View vista)
    {
        if (vista.getParent() instanceof ViewGroup)
        {
            ViewGroup padre = (ViewGroup) vista.getParent();
            padre.removeView(vista);
        }
    }

    private static int obtenerMargenSuperior(Activity actividad)
    {
        View decor = actividad.getWindow().getDecorView();
        WindowInsetsCompat insets = ViewCompat.getRootWindowInsets(decor);

        if (insets != null)
        {
            Insets barras = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets recorte = insets.getInsets(WindowInsetsCompat.Type.displayCutout());
            return Math.max(barras.top, recorte.top) + dp(actividad, 10);
        }

        int recurso = actividad.getResources().getIdentifier("status_bar_height", "dimen", "android");
        int altura = recurso > 0 ? actividad.getResources().getDimensionPixelSize(recurso) : dp(actividad, 24);
        return altura + dp(actividad, 10);
    }

    private static int dp(Activity actividad, int valor)
    {
        return Math.round(valor * actividad.getResources().getDisplayMetrics().density);
    }

    private static int dp(View vista, int valor)
    {
        return Math.round(valor * vista.getResources().getDisplayMetrics().density);
    }
}
