package com.example.biblioteca_alexj.datos.local.entidad;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;

@Entity(
        tableName = "libros_autores",
        primaryKeys = {"ISBN", "IdAutor"},
        foreignKeys = {
                @ForeignKey(
                        entity = Libro.class,
                        parentColumns = "ISBN",
                        childColumns = "ISBN",
                        onDelete = ForeignKey.RESTRICT,
                        onUpdate = ForeignKey.RESTRICT),
                @ForeignKey(
                        entity = Autor.class,
                        parentColumns = "IdAutor",
                        childColumns = "IdAutor",
                        onDelete = ForeignKey.RESTRICT,
                        onUpdate = ForeignKey.RESTRICT)
        },
        indices = @Index(value = "IdAutor", name = "fk_libros_autores_autores_idx"))
public class LibroAutor
{

    @NonNull
    @ColumnInfo(name = "ISBN")
    public String isbn;

    @NonNull
    @ColumnInfo(name = "IdAutor")
    public String idAutor;

    @NonNull
    @ColumnInfo(name = "ActualizadoEn")
    public String actualizadoEn;

    @ColumnInfo(name = "Eliminado", defaultValue = "0")
    public int eliminado;

    @ColumnInfo(name = "SyncPendiente", defaultValue = "0")
    public int syncPendiente;
}