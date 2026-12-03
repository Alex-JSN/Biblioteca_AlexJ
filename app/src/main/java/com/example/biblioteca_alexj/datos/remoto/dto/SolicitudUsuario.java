package com.example.biblioteca_alexj.datos.remoto.dto;

import com.google.gson.annotations.SerializedName;

// Lo que se envía al crear o editar un usuario (los campos vacíos no viajan)
public class SolicitudUsuario
{
    @SerializedName("ClaveUsuario")   public String claveUsuario;
    @SerializedName("Nombre")         public String nombre;
    @SerializedName("Paterno")        public String paterno;
    @SerializedName("Materno")        public String materno;
    @SerializedName("Telefono")       public String telefono;
    @SerializedName("Correo")         public String correo;
    @SerializedName("Contrasena")     public String contrasena;
    @SerializedName("TipoUsuario")    public String tipoUsuario;
    @SerializedName("Calle")          public String calle;
    @SerializedName("Colonia")        public String colonia;
    @SerializedName("Ciudad")         public String ciudad;
    @SerializedName("NumeroExterior") public String numeroExterior;
}