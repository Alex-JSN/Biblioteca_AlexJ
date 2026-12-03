package com.example.biblioteca_alexj.sincronizacion;

import android.content.Context;

import androidx.lifecycle.LiveData;
import androidx.work.BackoffPolicy;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.ExistingWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.OneTimeWorkRequest;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkInfo;
import androidx.work.WorkManager;

import java.util.List;
import java.util.concurrent.TimeUnit;

// Programa la sincronización. Android la lanza cuando HAY internet:
// si no lo hay, espera y la ejecuta sola cuando vuelva.
public class Sincronizacion
{
    private static final String TRABAJO_PEDIDO = "sync_pedido";
    private static final String TRABAJO_PERIODICO = "sync_periodico";

    private static Constraints conRed()
    {
        return new Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build();
    }

    // Una sincronización lo antes posible (cuando haya internet)
    public static void pedirSincronizacion(Context contexto)
    {
        OneTimeWorkRequest pedido = new OneTimeWorkRequest.Builder(TrabajoSincronizacion.class)
                .setConstraints(conRed())
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
                .build();
        WorkManager.getInstance(contexto.getApplicationContext())
                .enqueueUniqueWork(TRABAJO_PEDIDO, ExistingWorkPolicy.APPEND_OR_REPLACE, pedido);
    }

    // Una vez cada 15 minutos (es lo mínimo que permite Android)
    public static void programarPeriodica(Context contexto)
    {
        PeriodicWorkRequest periodico =
                new PeriodicWorkRequest.Builder(TrabajoSincronizacion.class, 15, TimeUnit.MINUTES)
                        .setConstraints(conRed())
                        .build();
        WorkManager.getInstance(contexto.getApplicationContext())
                .enqueueUniquePeriodicWork(TRABAJO_PERIODICO, ExistingPeriodicWorkPolicy.KEEP, periodico);
    }

    // Para que las pantallas se enteren de cuándo cambia el estado
    public static LiveData<List<WorkInfo>> estado(Context contexto)
    {
        return WorkManager.getInstance(contexto.getApplicationContext())
                .getWorkInfosForUniqueWorkLiveData(TRABAJO_PEDIDO);
    }

    public static void cancelarTodo(Context contexto)
    {
        WorkManager manager = WorkManager.getInstance(contexto.getApplicationContext());
        manager.cancelUniqueWork(TRABAJO_PEDIDO);
        manager.cancelUniqueWork(TRABAJO_PERIODICO);
    }
}