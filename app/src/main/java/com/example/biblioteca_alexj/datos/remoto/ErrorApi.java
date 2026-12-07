package com.example.biblioteca_alexj.datos.remoto;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import retrofit2.Response;

public class ErrorApi
{
    public static String mensaje(Response<?> respuesta)
    {
        try
        {
            if (respuesta.errorBody() != null)
            {
                JsonObject json = JsonParser.parseString(respuesta.errorBody().string())
                        .getAsJsonObject();
                if (json.has("error"))
                {
                    return json.get("error").getAsString();
                }
            }
        }
        catch (Exception ignorado)
        {
            String mensajeError = ignorado.getMessage();
        }
        return "El servidor respondió con un error (" + respuesta.code() + ").";
    }
}
