package com.example.biblioteca_alexj.datos.remoto.dto;

import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.google.gson.annotations.SerializedName;

// Un usuario tal como se envía al servidor. Es lo único que lleva la contraseña,
// y solo mientras el servidor no la ha recibido.
public class UsuarioPush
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
    @SerializedName("Eliminado")      public int eliminado;

    public UsuarioPush(Usuario u, String contrasena)
    {
        this.claveUsuario = u.claveUsuario;
        this.nombre = u.nombre;
        this.paterno = u.paterno;
        this.materno = u.materno;
        this.telefono = u.telefono;
        this.correo = u.correo;
        this.contrasena = contrasena;
        this.tipoUsuario = u.tipoUsuario;
        this.calle = u.calle;
        this.colonia = u.colonia;
        this.ciudad = u.ciudad;
        this.numeroExterior = u.numeroExterior;
        this.eliminado = u.eliminado;
    }
}