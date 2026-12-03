package com.example.biblioteca_alexj.sincronizacion;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

public class TrabajoSincronizacion extends Worker
{
    public TrabajoSincronizacion(@NonNull Context contexto, @NonNull WorkerParameters parametros)
    {
        super(contexto, parametros);
    }

    @NonNull
    @Override
    public Result doWork()
    {
        Sincronizador.ResultadoSync resultado = Sincronizador.ejecutar(getApplicationContext());
        return resultado.reintentar ? Result.retry() : Result.success();
    }
}