package com.example.biblioteca_alexj.datos.local.entidad;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "prestamos",
        foreignKeys = {
                @ForeignKey(
                        entity = Usuario.class,
                        parentColumns = "ClaveUsuario",
                        childColumns = "ClaveUsuario",
                        onDelete = ForeignKey.RESTRICT,
                        onUpdate = ForeignKey.RESTRICT),
                @ForeignKey(
                        entity = Libro.class,
                        parentColumns = "ISBN",
                        childColumns = "ISBN",
                        onDelete = ForeignKey.RESTRICT,
                        onUpdate = ForeignKey.RESTRICT)
        },
        indices = {
                @Index(value = "ClaveUsuario", name = "fk_prestamos_usuarios_idx"),
                @Index(value = "ISBN", name = "fk_prestamos_libros_idx")
        })
public class Prestamo
{
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "IdPrestamo")
    public String idPrestamo;           // UUID generado en el celular

    @NonNull
    @ColumnInfo(name = "Salida")
    public String salida;               // "YYYY-MM-DD"

    @Nullable
    @ColumnInfo(name = "Devolucion")
    public String devolucion;           // "YYYY-MM-DD" o null

    @NonNull
    @ColumnInfo(name = "ActualizadoEn")
    public String actualizadoEn;

    @ColumnInfo(name = "Eliminado", defaultValue = "0")
    public int eliminado;

    @ColumnInfo(name = "SyncPendiente", defaultValue = "0")
    public int syncPendiente;

    @NonNull
    @ColumnInfo(name = "ClaveUsuario")
    public String claveUsuario;

    @NonNull
    @ColumnInfo(name = "ISBN")
    public String isbn;
}