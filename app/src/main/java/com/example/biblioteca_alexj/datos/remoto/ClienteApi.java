package com.example.biblioteca_alexj.datos.remoto;

import android.content.Context;

import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.gson.ExclusionStrategy;
import com.google.gson.FieldAttributes;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ClienteApi
{
    // Solo HTTPS: Android bloquea el tráfico sin cifrar por defecto
    public static final String URL_BASE = "https://biblioteca.alwaysdata.net/";
    private static volatile ServicioApi servicio;
    private static volatile Gson gson;
    public static ServicioApi servicio(Context contexto)
    {
        if (servicio == null)
        {
            synchronized (ClienteApi.class)
            {
                if (servicio == null)
                {
                    SesionUsuario sesion = new SesionUsuario(contexto);

                    OkHttpClient cliente = new OkHttpClient.Builder()
                            .connectTimeout(20, TimeUnit.SECONDS)
                            .readTimeout(120, TimeUnit.SECONDS)
                            .writeTimeout(180, TimeUnit.SECONDS)   // subir un PDF de 50 MB tarda
                            .addInterceptor(cadena -> {
                                // A cada petición se le agrega el token de la sesión
                                Request.Builder pedido = cadena.request().newBuilder();
                                String token = sesion.token();
                                if (token != null)
                                {
                                    pedido.header("Authorization", "Bearer " + token);
                                }
                                return cadena.proceed(pedido.build());
                            })
                            .build();

                    servicio = new Retrofit.Builder()
                            .baseUrl(URL_BASE)
                            .client(cliente)
                            .addConverterFactory(GsonConverterFactory.create(gson()))
                            .build()
                            .create(ServicioApi.class);
                }
            }
        }
        return servicio;
    }

    // Convierte entre las entidades de Room y el JSON del servidor:
    //  - campos camelCase de Java  <->  columnas PascalCase (claveUsuario <-> ClaveUsuario, isbn <-> ISBN)
    //  - los campos que solo existen en el teléfono (syncPendiente, pdfLocal, contrasenaPendiente)
    //    nunca viajan dentro de una entidad
    public static Gson gson()
    {
        if (gson == null)
        {
            synchronized (ClienteApi.class)
            {
                if (gson == null)
                {
                    gson = new GsonBuilder()
                            .setFieldNamingStrategy(campo -> {
                                String nombre = campo.getName();
                                if (!esEntidad(campo.getDeclaringClass()))
                                {
                                    return nombre;
                                }
                                if (nombre.equals("isbn"))
                                {
                                    return "ISBN";
                                }
                                return Character.toUpperCase(nombre.charAt(0)) + nombre.substring(1);
                            })
                            .setExclusionStrategies(new ExclusionStrategy() {
                                @Override
                                public boolean shouldSkipField(FieldAttributes campo)
                                {
                                    return esEntidad(campo.getDeclaringClass())
                                            && (campo.getName().equals("syncPendiente")
                                            || campo.getName().equals("pdfLocal")
                                            || campo.getName().equals("contrasenaPendiente"));
                                }

                                @Override
                                public boolean shouldSkipClass(Class<?> clase)
                                {
                                    return false;
                                }
                            })
                            .create();
                }
            }
        }
        return gson;
    }

    private static boolean esEntidad(Class<?> clase)
    {
        return clase.getName().contains(".datos.local.entidad.");
    }
}