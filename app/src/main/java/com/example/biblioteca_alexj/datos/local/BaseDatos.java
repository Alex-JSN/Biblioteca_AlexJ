package com.example.biblioteca_alexj.datos.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.example.biblioteca_alexj.datos.local.dao.AutorDao;
import com.example.biblioteca_alexj.datos.local.dao.EditorialDao;
import com.example.biblioteca_alexj.datos.local.dao.LibroAutorDao;
import com.example.biblioteca_alexj.datos.local.dao.LibroDao;
import com.example.biblioteca_alexj.datos.local.dao.PrestamoDao;
import com.example.biblioteca_alexj.datos.local.dao.UsuarioDao;
import com.example.biblioteca_alexj.datos.local.entidad.Autor;
import com.example.biblioteca_alexj.datos.local.entidad.Editorial;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.datos.local.entidad.LibroAutor;
import com.example.biblioteca_alexj.datos.local.entidad.Prestamo;
import com.example.biblioteca_alexj.datos.local.entidad.Usuario;
import com.example.biblioteca_alexj.datos.local.dao.ResumenDao;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
        entities = {
                Editorial.class,
                Autor.class,
                Usuario.class,
                Libro.class,
                Prestamo.class,
                LibroAutor.class
        },
        version = 2,
        exportSchema = false)
public abstract class BaseDatos extends RoomDatabase
{
    public abstract EditorialDao editorialDao();
    public abstract AutorDao autorDao();
    public abstract UsuarioDao usuarioDao();
    public abstract LibroDao libroDao();
    public abstract PrestamoDao prestamoDao();
    public abstract LibroAutorDao libroAutorDao();

    public abstract ResumenDao resumenDao();

    // Room no permite escribir en el hilo principal: todo guardar/eliminar va aquí
    public static final ExecutorService EJECUTOR = Executors.newFixedThreadPool(4);

    // De la versión 1 a la 2: se agrega la columna de la contraseña pendiente
    private static final Migration MIGRACION_1_2 = new Migration(1, 2)
    {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db)
        {
            db.execSQL("ALTER TABLE usuarios ADD COLUMN ContrasenaPendiente TEXT");
        }
    };

    private static volatile BaseDatos instancia;

    public static BaseDatos obtener(Context contexto)
    {
        if (instancia == null)
        {
            synchronized (BaseDatos.class)
            {
                if (instancia == null)
                {
                    instancia = Room.databaseBuilder(
                                    contexto.getApplicationContext(),
                                    BaseDatos.class,
                                    "biblioteca.db")
                            .addMigrations(MIGRACION_1_2)
                            .build();
                }
            }
        }
        return instancia;
    }
}