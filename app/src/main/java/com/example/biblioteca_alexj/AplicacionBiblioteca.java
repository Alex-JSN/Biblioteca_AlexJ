package com.example.biblioteca_alexj;

import android.app.Activity;
import android.app.Application;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.biblioteca_alexj.ui.login.LoginActivity;
import com.example.biblioteca_alexj.util.AvisoConexion;
import com.example.biblioteca_alexj.util.EstadoConexion;

public class AplicacionBiblioteca extends Application
{
    private static final String MENSAJE_SIN_CONEXION = "Los cambios se guardarán localmente y se sincronizarán al recuperar Internet.";
    private static final String MENSAJE_SIN_CONEXION_LOGIN = "Solo puedes entrar con la cuenta que ya utilizaste en este dispositivo.";
    private static final String MENSAJE_EN_LINEA = "Sincronizando tus datos...";
    private Activity actividadActual;
    private Boolean ultimoEstado = null;
    private boolean avisoInicialHecho = false;

    @Override
    public void onCreate()
    {
        super.onCreate();

        EstadoConexion.iniciar(this);

        registerActivityLifecycleCallbacks(
                new ActivityLifecycleCallbacks()
                {
                    @Override
                    public void onActivityResumed(@NonNull Activity actividad)
                    {
                        actividadActual = actividad;

                        if (!avisoInicialHecho)
                        {
                            avisoInicialHecho = true;

                            if (!EstadoConexion.hayInternet())
                            {
                                mostrar(false);
                            }
                        }
                    }

                    @Override
                    public void onActivityPaused(@NonNull Activity actividad)
                    {
                        AvisoConexion.limpiar(actividad);

                        if (actividadActual == actividad)
                        {
                            actividadActual = null;
                        }
                    }

                    @Override
                    public void onActivityCreated(@NonNull Activity actividad, @Nullable Bundle estado)
                    {
                    }

                    @Override
                    public void onActivityStarted(@NonNull Activity actividad)
                    {
                    }

                    @Override
                    public void onActivityStopped(@NonNull Activity actividad)
                    {
                    }

                    @Override
                    public void onActivitySaveInstanceState(@NonNull Activity actividad, @NonNull Bundle estado)
                    {
                    }

                    @Override
                    public void onActivityDestroyed(@NonNull Activity actividad)
                    {
                        AvisoConexion.limpiar(actividad);

                        if (actividadActual == actividad)
                        {
                            actividadActual = null;
                        }
                    }
                }
        );

        EstadoConexion.enLinea().observeForever(enLinea -> {
            if (enLinea == null)
            {
                return;
            }

            if (ultimoEstado == null)
            {
                ultimoEstado = enLinea;
                return;
            }

            if (enLinea.equals(ultimoEstado))
            {
                return;
            }

            ultimoEstado = enLinea;

            mostrar(enLinea);
        });
    }

    private String mensajeSinConexion()
    {
        return actividadActual instanceof LoginActivity
                ? MENSAJE_SIN_CONEXION_LOGIN
                : MENSAJE_SIN_CONEXION;
    }

    private void mostrar(boolean enLinea)
    {
        Activity actividad = actividadActual;

        if (actividad == null ||
                actividad.isFinishing() ||
                actividad.isDestroyed())
        {
            return;
        }

        String mensaje = enLinea
                ? MENSAJE_EN_LINEA
                : mensajeSinConexion();

        AvisoConexion.mostrar(
                actividad,
                enLinea,
                mensaje
        );
    }
}
