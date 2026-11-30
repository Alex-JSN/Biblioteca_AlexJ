package com.example.biblioteca_alexj.datos.local.entidad;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "libros",
        foreignKeys = @ForeignKey(
                entity = Editorial.class,
                parentColumns = "IdEditorial",
                childColumns = "IdEditorial",
                onDelete = ForeignKey.RESTRICT,
                onUpdate = ForeignKey.RESTRICT),
        indices = @Index(value = "IdEditorial", name = "fk_libros_editoriales_idx"))
public class Libro
{
    @PrimaryKey
    @NonNull
    @ColumnInfo(name = "ISBN")
    public String isbn;

    @NonNull
    @ColumnInfo(name = "Titulo")
    public String titulo;

    @Nullable
    @ColumnInfo(name = "Edicion")
    public String edicion;

    @NonNull
    @ColumnInfo(name = "Portada")
    public String portada;

    @NonNull
    @ColumnInfo(name = "Pdf")
    public String pdf;

    @Nullable
    @ColumnInfo(name = "PdfLocal")      // solo local: ruta del PDF descargado
    public String pdfLocal;

    @NonNull
    @ColumnInfo(name = "ActualizadoEn")
    public String actualizadoEn;

    @ColumnInfo(name = "Eliminado", defaultValue = "0")
    public int eliminado;

    @ColumnInfo(name = "SyncPendiente", defaultValue = "0")
    public int syncPendiente;

    @NonNull
    @ColumnInfo(name = "IdEditorial")
    public String idEditorial;
}