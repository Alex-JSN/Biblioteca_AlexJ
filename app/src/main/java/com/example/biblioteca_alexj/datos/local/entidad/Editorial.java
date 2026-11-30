package com.example.biblioteca_alexj.datos.local.entidad;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "editoriales")
public class Editorial
{
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "IdEditorial")
    public String idEditorial;

    @NonNull
    @ColumnInfo(name = "Editorial")
    public String editorial;

    @NonNull
    @ColumnInfo(name = "ActualizadoEn")
    public String actualizadoEn;

    @ColumnInfo(name = "Eliminado", defaultValue = "0")
    public int eliminado;

    @ColumnInfo(name = "SyncPendiente", defaultValue = "0")
    public int syncPendiente;
}