package com.example.biblioteca_alexj.util;

import android.widget.TextView;

public class Pendiente
{
    public static void marcar(TextView texto, boolean pendiente)
    {
        if (!pendiente)
        {
            return;
        }
        texto.setText(texto.getText() + "  ·  Pendiente de enviar");
    }
}
