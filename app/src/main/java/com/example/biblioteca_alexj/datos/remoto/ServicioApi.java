package com.example.biblioteca_alexj.datos.remoto;

import com.example.biblioteca_alexj.datos.remoto.dto.*;

import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import okhttp3.ResponseBody;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Streaming;

public interface ServicioApi
{
    @POST("login")
    Call<RespuestaLogin> login(
            @Body SolicitudLogin solicitud
    );

    @GET("sync/pull")
    Call<RespuestaPull> pull(
            @Query("desde") String desde
    );

    @POST("sync/push")
    Call<RespuestaPush> push(
            @Body CuerpoPush cuerpo
    );

    @Multipart
    @POST("archivos/portada")
    Call<ResponseBody> subirPortada(
            @Part("nombre") RequestBody nombre,
            @Part MultipartBody.Part archivo
    );

    @Multipart
    @POST("archivos/pdf")
    Call<ResponseBody> subirPdf(
            @Part("nombre") RequestBody nombre,
            @Part MultipartBody.Part archivo
    );

    @Streaming
    @GET("archivos/portada/{nombre}")
    Call<ResponseBody> descargarPortada(
            @Path("nombre") String nombre
    );

    @Streaming
    @GET("archivos/pdf/{nombre}")
    Call<ResponseBody> descargarPdf(
            @Path("nombre") String nombre
    );

    @POST("usuarios")
    Call<RespuestaUsuario> crearUsuario(
            @Body SolicitudUsuario cuerpo
    );

    @POST("usuarios/{clave}")
    Call<RespuestaUsuario> editarUsuario(
            @Path("clave") String clave,
            @Body SolicitudUsuario cuerpo
    );

    @POST("usuarios/{clave}/eliminar")
    Call<RespuestaUsuario> eliminarUsuario(
            @Path("clave") String clave
    );

    @POST("prestamos/devolver")
    Call<ResponseBody> devolverPrestamo(
            @Body SolicitudDevolucion cuerpo
    );

    @GET("catalogo")
    Call<RespuestaCatalogo> catalogo();

    @GET("solicitudes")
    Call<RespuestaSolicitudes> solicitudes();

    @POST("solicitudes/crear")
    Call<RespuestaSolicitudes> crearSolicitud(
            @Body Map<String, String> cuerpo
    );

    @POST("solicitudes/cancelar")
    Call<RespuestaSolicitudes> cancelarSolicitud(
            @Body Map<String, String> cuerpo
    );

    @GET("admin/solicitudes")
    Call<RespuestaSolicitudes> solicitudesAdmin();

    @GET("admin/solicitudes/contador")
    Call<RespuestaSolicitudes> contadorSolicitudes();

    @POST("admin/solicitudes/aprobar")
    Call<RespuestaSolicitudes> aprobarSolicitud(
            @Body Map<String, String> cuerpo
    );

    @POST("admin/solicitudes/rechazar")
    Call<RespuestaSolicitudes> rechazarSolicitud(
            @Body Map<String, String> cuerpo
    );
}
