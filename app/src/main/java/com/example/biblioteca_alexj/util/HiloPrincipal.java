package com.example.biblioteca_alexj.util;

import android.os.Handler;
import android.os.Looper;

public class HiloPrincipal
{
    private static final Handler HANDLER = new Handler(Looper.getMainLooper());
    public static void ejecutar(Runnable tarea)
    {
        HANDLER.post(tarea);
    }
}