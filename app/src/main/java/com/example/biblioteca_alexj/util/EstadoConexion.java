package com.example.biblioteca_alexj.util;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import androidx.annotation.NonNull;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

public class EstadoConexion
{
    private static final MutableLiveData<Boolean> EN_LINEA = new MutableLiveData<>(true);
    private static boolean iniciado = false;

    public static LiveData<Boolean> enLinea()
    {
        return EN_LINEA;
    }

    public static boolean hayInternet()
    {
        return Boolean.TRUE.equals(EN_LINEA.getValue());
    }

    public static synchronized void iniciar(Context contexto)
    {
        if (iniciado)
        {
            return;
        }
        iniciado = true;

        ConnectivityManager manager = (ConnectivityManager)
                contexto.getApplicationContext().getSystemService(Context.CONNECTIVITY_SERVICE);

        EN_LINEA.setValue(estaEnLinea(manager, manager.getActiveNetwork()));

        manager.registerDefaultNetworkCallback(new ConnectivityManager.NetworkCallback() {
            @Override
            public void onCapabilitiesChanged(@NonNull Network red,
                                              @NonNull NetworkCapabilities capacidades)
            {
                EN_LINEA.postValue(tieneInternet(capacidades));
            }

            @Override
            public void onLost(@NonNull Network red)
            {
                EN_LINEA.postValue(false);
            }
        });
    }

    private static boolean estaEnLinea(ConnectivityManager manager, Network red)
    {
        if (red == null)
        {
            return false;
        }
        NetworkCapabilities capacidades = manager.getNetworkCapabilities(red);
        return capacidades != null && tieneInternet(capacidades);
    }

    private static boolean tieneInternet(NetworkCapabilities capacidades)
    {
        return capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && capacidades.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
    }
}
