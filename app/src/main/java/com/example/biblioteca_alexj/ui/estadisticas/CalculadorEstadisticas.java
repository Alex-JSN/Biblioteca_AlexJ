package com.example.biblioteca_alexj.ui.estadisticas;

import com.example.biblioteca_alexj.datos.local.consulta.PrestamoDetalle;
import com.example.biblioteca_alexj.util.Fechas;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

public final class CalculadorEstadisticas
{
    private CalculadorEstadisticas()
    {
    }

    public static class Ranking
    {
        public final String id;
        public final String nombre;
        public int cantidad;

        public Ranking(String id, String nombre)
        {
            this.id = id;
            this.nombre = nombre;
        }
    }

    public static class Resultado
    {
        public int total;
        public int devueltos;
        public int pendientes;
        public int vencidos;
        public int pendientesSync;

        public final int[] devueltosMes = new int[4];
        public final int[] pendientesMes = new int[4];

        public List<Ranking> libros = new ArrayList<>();
        public List<Ranking> usuarios = new ArrayList<>();

        public int porcentajeDevolucion()
        {
            if (total == 0)
            {
                return 0;
            }

            return Math.round(devueltos * 100f / total);
        }
    }

    public static Resultado calcular(
            List<PrestamoDetalle> prestamos,
            int anio,
            int mesSeleccionado,
            int diasPrestamo)
    {
        Resultado resultado = new Resultado();

        Map<String, Ranking> mapaLibros = new LinkedHashMap<>();
        Map<String, Ranking> mapaUsuarios = new LinkedHashMap<>();

        if (prestamos == null)
        {
            return resultado;
        }

        String prefijoAnio = String.format(Locale.ROOT, "%04d-", anio);

        for (PrestamoDetalle prestamo : prestamos)
        {
            if (prestamo == null ||
                    prestamo.salida == null ||
                    prestamo.salida.length() != 10 ||
                    !prestamo.salida.startsWith(prefijoAnio))
            {
                continue;
            }

            int mes;
            try
            {
                mes = Integer.parseInt(prestamo.salida.substring(5, 7));
            }
            catch (NumberFormatException e)
            {
                continue;
            }

            if (mes < 9 || mes > 12)
            {
                continue;
            }

            if (mesSeleccionado != 0 && mesSeleccionado != mes)
            {
                continue;
            }

            int indice = mes - 9;
            resultado.total++;

            boolean devuelto = prestamo.devolucion != null && !prestamo.devolucion.trim().isEmpty();

            if (devuelto)
            {
                resultado.devueltos++;
                resultado.devueltosMes[indice]++;
            }
            else
            {
                resultado.pendientes++;
                resultado.pendientesMes[indice]++;

                if (Fechas.vencido(prestamo.salida, diasPrestamo))
                {
                    resultado.vencidos++;
                }
            }

            if (prestamo.syncPendiente == 1)
            {
                resultado.pendientesSync++;
            }

            acumular(mapaLibros, prestamo.isbn, prestamo.titulo);
            acumular(mapaUsuarios, prestamo.claveUsuario, prestamo.nombreUsuario);
        }

        resultado.libros = mejoresCinco(mapaLibros);
        resultado.usuarios = mejoresCinco(mapaUsuarios);

        return resultado;
    }

    private static void acumular(Map<String, Ranking> mapa, String id, String nombre)
    {
        if (id == null)
        {
            return;
        }

        Ranking elemento = mapa.get(id);
        if (elemento == null)
        {
            elemento = new Ranking(id, nombre == null ? id : nombre);
            mapa.put(id, elemento);
        }

        elemento.cantidad++;
    }

    private static List<Ranking> mejoresCinco(Map<String, Ranking> mapa)
    {
        List<Ranking> lista = new ArrayList<>(mapa.values());

        lista.sort(
                Comparator
                        .comparingInt((Ranking r) -> r.cantidad)
                        .reversed()
                        .thenComparing(r -> r.nombre, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(r -> r.id)
        );

        if (lista.size() > 5)
        {
            return new ArrayList<>(lista.subList(0, 5));
        }

        return lista;
    }
}
