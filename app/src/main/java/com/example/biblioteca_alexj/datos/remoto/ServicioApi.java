package com.example.biblioteca_alexj.datos.remoto;

import com.example.biblioteca_alexj.datos.remoto.dto.RespuestaLogin;
import com.example.biblioteca_alexj.datos.remoto.dto.SolicitudLogin;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface ServicioApi
{
    @POST("login")
    Call<RespuestaLogin> login(@Body SolicitudLogin solicitud);
}