package com.example.biblioteca_alexj.datos.local.entidad;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "usuarios",
        indices = @Index(value = "Correo", unique = true, name = "uk_unico"))
public class Usuario
{
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "ClaveUsuario")
    public String claveUsuario;

    @NonNull
    @ColumnInfo(name = "Nombre")
    public String nombre;

    @NonNull
    @ColumnInfo(name = "Paterno")
    public String paterno;

    @Nullable
    @ColumnInfo(name = "Materno")
    public String materno;

    @NonNull
    @ColumnInfo(name = "Correo")
    public String correo;

    @NonNull
    @ColumnInfo(name = "TipoUsuario")
    public String tipoUsuario;          // "administrador" o "alumno"

    @Nullable
    @ColumnInfo(name = "Telefono")
    public String telefono;

    @Nullable
    @ColumnInfo(name = "Calle")
    public String calle;

    @Nullable
    @ColumnInfo(name = "Colonia")
    public String colonia;

    @Nullable
    @ColumnInfo(name = "Ciudad")
    public String ciudad;

    @Nullable
    @ColumnInfo(name = "NumeroExterior")
    public String numeroExterior;

    @Nullable
    @ColumnInfo(name = "ContrasenaPendiente")   // solo local: contraseña inicial CIFRADA, hasta que el servidor la reciba
    public String contrasenaPendiente;

    @NonNull
    @ColumnInfo(name = "ActualizadoEn")
    public String actualizadoEn;

    @ColumnInfo(name = "Eliminado", defaultValue = "0")
    public int eliminado;

    @ColumnInfo(name = "SyncPendiente", defaultValue = "0")
    public int syncPendiente;
}