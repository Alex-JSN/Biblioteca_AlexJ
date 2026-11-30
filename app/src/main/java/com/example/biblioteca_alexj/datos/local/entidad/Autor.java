package com.example.biblioteca_alexj.datos.local.entidad;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "autores")
public class Autor
{
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "IdAutor")
    public String idAutor;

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
    @ColumnInfo(name = "ActualizadoEn")
    public String actualizadoEn;

    @ColumnInfo(name = "Eliminado", defaultValue = "0")
    public int eliminado;

    @ColumnInfo(name = "SyncPendiente", defaultValue = "0")
    public int syncPendiente;
}