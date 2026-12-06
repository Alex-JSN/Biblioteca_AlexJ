package com.example.biblioteca_alexj;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.biblioteca_alexj.ui.login.LoginActivity;
import com.example.biblioteca_alexj.util.EstadoConexion;
import com.google.android.material.snackbar.Snackbar;

public class AplicacionBiblioteca extends Application {

    private static final String MENSAJE_SIN_CONEXION =
            "Estás sin conexión. Lo que registres quedará pendiente.";
    private static final String MENSAJE_SIN_CONEXION_LOGIN =
            "Estás sin conexión. Solo puedes entrar con la cuenta que ya usaste aquí.";
    private static final String MENSAJE_EN_LINEA =
            "Estás en línea de nuevo. Sincronizando...";

    private Activity actividadActual;      // la pantalla que el usuario está viendo
    private Boolean ultimoEstado = null;   // la última conexión que conocíamos
    private boolean avisoInicialHecho = false;

    @Override
    public void onCreate() {
        super.onCreate();

        EstadoConexion.iniciar(this);

        registerActivityLifecycleCallbacks(new ActivityLifecycleCallbacks() {
            @Override
            public void onActivityResumed(@NonNull Activity actividad) {
                actividadActual = actividad;

                // Al entrar a la app por primera vez: si no hay internet, se avisa
                if (!avisoInicialHecho) {
                    avisoInicialHecho = true;
                    if (!EstadoConexion.hayInternet()) {
                        mostrar(mensajeSinConexion());
                    }
                }
            }

            @Override
            public void onActivityPaused(@NonNull Activity actividad) {
                if (actividadActual == actividad) {
                    actividadActual = null;
                }
            }

            @Override
            public void onActivityCreated(@NonNull Activity actividad, @Nullable Bundle estado) { }

            @Override
            public void onActivityStarted(@NonNull Activity actividad) { }

            @Override
            public void onActivityStopped(@NonNull Activity actividad) { }

            @Override
            public void onActivitySaveInstanceState(@NonNull Activity actividad, @NonNull Bundle estado) { }

            @Override
            public void onActivityDestroyed(@NonNull Activity actividad) { }
        });

        // Cada vez que la conexión CAMBIA, se muestra el aviso que corresponda
        EstadoConexion.enLinea().observeForever(enLinea -> {
            if (ultimoEstado == null) {      // primer valor: solo se recuerda
                ultimoEstado = enLinea;
                return;
            }
            if (enLinea.equals(ultimoEstado)) {
                return;                      // no cambió nada
            }
            ultimoEstado = enLinea;
            mostrar(enLinea ? MENSAJE_EN_LINEA : mensajeSinConexion());
        });
    }

    // En el login el mensaje es distinto: ahí lo importante es quién puede entrar sin internet
    private String mensajeSinConexion() {
        return (actividadActual instanceof LoginActivity)
                ? MENSAJE_SIN_CONEXION_LOGIN
                : MENSAJE_SIN_CONEXION;
    }

    private void mostrar(String mensaje) {
        Activity actividad = actividadActual;
        if (actividad == null || actividad.isFinishing()) {
            return;
        }
        View raiz = actividad.findViewById(android.R.id.content);
        if (raiz != null) {
            Snackbar.make(raiz, mensaje, 7000).show();   // 7 segundos
        }
    }
}