package com.example.biblioteca_alexj.util;

import android.widget.TextView;

public class Pendiente
{
    // Se llama DESPUÉS de escribir el texto del campo: solo le agrega el aviso.
    // No toca colores ni estilos.
    public static void marcar(TextView texto, boolean pendiente)
    {
        if (!pendiente)
        {
            return;
        }
        texto.setText(texto.getText() + "  ·  Pendiente de enviar");
    }
}