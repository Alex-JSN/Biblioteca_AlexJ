package com.example.biblioteca_alexj.ui.estadisticas;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.biblioteca_alexj.MainActivity;
import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.local.consulta.PrestamoDetalle;
import com.example.biblioteca_alexj.datos.local.entidad.Libro;
import com.example.biblioteca_alexj.datos.repositorio.LibroRepositorio;
import com.example.biblioteca_alexj.datos.repositorio.PrestamoRepositorio;
import com.example.biblioteca_alexj.util.Archivos;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.color.MaterialColors;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

public class EstadisticasActivity extends AppCompatActivity
{
    private SesionUsuario sesion;
    private GraficaPrestamos graficaBarras;
    private GraficaPrestamos graficaCircular;
    private MaterialAutoCompleteTextView actvAnio;
    private MaterialAutoCompleteTextView actvMes;
    private LinearLayout contenedorIndicadores;
    private LinearLayout contenedorRankingLibros;
    private LinearLayout contenedorRankingUsuarios;
    private LinearLayout leyendaBarras;
    private LinearLayout leyendaCircular;
    private TextView tvPeriodo;
    private TextView tvActualizacion;
    private List<PrestamoDetalle> prestamos = new ArrayList<>();
    private final Map<String, Libro> libros = new HashMap<>();
    private int anioSeleccionado = Calendar.getInstance().get(Calendar.YEAR);
    private int mesSeleccionado = 0;
    private boolean datosCargados;

    private final String[] nombresMeses = {
            "Cuatro meses",
            "Septiembre",
            "Octubre",
            "Noviembre",
            "Diciembre"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        sesion = new SesionUsuario(this);
        if (!sesion.haySesion() || !sesion.esAdministrador())
        {
            startActivity(new Intent(this, MainActivity.class));
            finish();
            return;
        }

        setContentView(R.layout.activity_estadisticas);

        if (savedInstanceState != null)
        {
            anioSeleccionado = savedInstanceState.getInt("anio", anioSeleccionado);
            mesSeleccionado = savedInstanceState.getInt("mes", 0);
            if (mesSeleccionado != 0 && (mesSeleccionado < 9 || mesSeleccionado > 12))
            {
                mesSeleccionado = 0;
            }
        }

        vincularVistas();
        configurarToolbar();
        configurarMeses();
        configurarAnios();
        configurarLeyendaBarras();
        cargarDatos();
    }

    private void vincularVistas()
    {
        graficaBarras = findViewById(R.id.graficaBarras);
        graficaCircular = findViewById(R.id.graficaCircular);
        actvAnio = findViewById(R.id.actvAnio);
        actvMes = findViewById(R.id.actvMes);
        contenedorIndicadores = findViewById(R.id.contenedorIndicadores);
        contenedorRankingLibros = findViewById(R.id.contenedorRankingLibros);
        contenedorRankingUsuarios = findViewById(R.id.contenedorRankingUsuarios);
        leyendaBarras = findViewById(R.id.leyendaBarras);
        leyendaCircular = findViewById(R.id.leyendaCircular);
        tvPeriodo = findViewById(R.id.tvPeriodo);
        tvActualizacion = findViewById(R.id.tvActualizacion);
    }

    private void configurarToolbar()
    {
        MaterialToolbar toolbar = findViewById(R.id.toolbarEstadisticas);
        toolbar.setNavigationOnClickListener(v -> finish());
    }

    private void configurarMeses()
    {
        ArrayAdapter<String> adaptador = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                nombresMeses
        );

        actvMes.setAdapter(adaptador);

        int indice = mesSeleccionado == 0 ? 0 : mesSeleccionado - 8;
        actvMes.setText(nombresMeses[indice], false);

        actvMes.setOnItemClickListener((padre, vista, posicion, id) -> {
            String mes = padre.getItemAtPosition(posicion).toString();
            for (int i = 0; i < nombresMeses.length; i++)
            {
                if (nombresMeses[i].equals(mes))
                {
                    mesSeleccionado = i == 0 ? 0 : i + 8;
                    break;
                }
            }
            actualizarPantalla();
        });
    }

    private void configurarAnios()
    {
        TreeSet<Integer> disponibles = new TreeSet<>(java.util.Collections.reverseOrder());
        disponibles.add(Calendar.getInstance().get(Calendar.YEAR));
        disponibles.add(2026);
        disponibles.add(anioSeleccionado);

        for (PrestamoDetalle prestamo : prestamos)
        {
            if (prestamo.salida == null || prestamo.salida.length() < 4)
            {
                continue;
            }

            try
            {
                disponibles.add(Integer.parseInt(prestamo.salida.substring(0, 4)));
            }
            catch (NumberFormatException ignorado)
            {
            }
        }

        List<String> anios = new ArrayList<>();
        for (Integer anio : disponibles)
        {
            anios.add(String.valueOf(anio));
        }

        actvAnio.setAdapter(new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                anios
        ));

        actvAnio.setText(String.valueOf(anioSeleccionado), false);

        actvAnio.setOnItemClickListener((padre, vista, posicion, id) -> {
            String seleccionado = padre.getItemAtPosition(posicion).toString();
            anioSeleccionado = Integer.parseInt(seleccionado);
            actualizarPantalla();
        });
    }

    private void cargarDatos()
    {
        new PrestamoRepositorio(this)
                .listarDetalle()
                .observe(this, lista -> {
                    prestamos = lista == null ? new ArrayList<>() : new ArrayList<>(lista);
                    datosCargados = true;
                    configurarAnios();
                    actualizarPantalla();
                });

        new LibroRepositorio(this)
                .listar()
                .observe(this, lista -> {
                    libros.clear();
                    if (lista != null)
                    {
                        for (Libro libro : lista)
                        {
                            libros.put(libro.isbn, libro);
                        }
                    }

                    if (datosCargados)
                    {
                        actualizarPantalla();
                    }
                });
    }

    private void actualizarPantalla()
    {
        if (!datosCargados)
        {
            return;
        }

        CalculadorEstadisticas.Resultado resultado = CalculadorEstadisticas.calcular(
                prestamos,
                anioSeleccionado,
                mesSeleccionado,
                sesion.diasPrestamo()
        );

        if (mesSeleccionado == 0)
        {
            tvPeriodo.setText("Septiembre – Diciembre de " + anioSeleccionado);
        }
        else
        {
            tvPeriodo.setText(nombresMeses[mesSeleccionado - 8] + " de " + anioSeleccionado);
        }

        mostrarIndicadores(resultado);
        mostrarGraficas(resultado);
        mostrarRanking(contenedorRankingLibros, resultado.libros, true);
        mostrarRanking(contenedorRankingUsuarios, resultado.usuarios, false);

        tvActualizacion.setText("Datos del almacenamiento local.\nLos indicadores se actualizan al sincronizar.");
    }

    private void mostrarIndicadores(CalculadorEstadisticas.Resultado r)
    {
        contenedorIndicadores.removeAllViews();

        int primario = colorTema(androidx.appcompat.R.attr.colorPrimary, 0xFF7955B5);
        int secundario = colorTema(com.google.android.material.R.attr.colorSecondary, 0xFF685A80);
        int error = colorTema(androidx.appcompat.R.attr.colorError, 0xFFB3261E);

        boolean oscuro = (getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        int verde = oscuro ? 0xFF9CD6AC : 0xFF2E7046;
        int naranja = graficaBarras.colorPendientes();

        LinearLayout fila1 = crearFila();
        fila1.addView(tarjetaIndicador("Total de préstamos", String.valueOf(r.total), primario, R.drawable.ic_libros));
        fila1.addView(tarjetaIndicador("Devueltos", String.valueOf(r.devueltos), verde, android.R.drawable.checkbox_on_background));

        LinearLayout fila2 = crearFila();
        fila2.addView(tarjetaIndicador("Sin devolver", String.valueOf(r.pendientes), naranja, android.R.drawable.ic_menu_recent_history));
        fila2.addView(tarjetaIndicador("Tasa de devolución", r.total == 0 ? "—" : r.porcentajeDevolucion() + "%", primario, R.drawable.ic_estadisticas));

        LinearLayout fila3 = crearFila();
        fila3.addView(tarjetaIndicador("Vencidos", String.valueOf(r.vencidos), error, android.R.drawable.ic_dialog_alert));
        fila3.addView(tarjetaIndicador("Pendientes de sincronizar", String.valueOf(r.pendientesSync), secundario, android.R.drawable.ic_popup_sync));
    }

    private LinearLayout crearFila()
    {
        LinearLayout fila = new LinearLayout(this);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        contenedorIndicadores.addView(fila);
        return fila;
    }

    private MaterialCardView tarjetaIndicador(String titulo, String valor, int color, int icono)
    {
        MaterialCardView tarjeta = new MaterialCardView(this);
        LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
        );
        parametros.setMargins(dp(4), dp(4), dp(4), dp(4));
        tarjeta.setLayoutParams(parametros);
        tarjeta.setRadius(dp(16));
        tarjeta.setCardElevation(0);

        int fondo = colorTema(com.google.android.material.R.attr.colorSurfaceContainer, 0xFFF1ECF5);
        int fondoTintado = MaterialColors.layer(fondo, color, 0.09f);
        tarjeta.setCardBackgroundColor(fondoTintado);
        tarjeta.setStrokeWidth(dp(1));
        tarjeta.setStrokeColor(colorTema(com.google.android.material.R.attr.colorOutlineVariant, 0xFFD0C7D9));

        LinearLayout contenido = new LinearLayout(this);
        contenido.setOrientation(LinearLayout.VERTICAL);
        contenido.setPadding(dp(14), dp(14), dp(14), dp(14));

        ImageView imagen = new ImageView(this);
        imagen.setImageResource(icono);
        imagen.setImageTintList(ColorStateList.valueOf(color));
        imagen.setContentDescription(null);
        imagen.setLayoutParams(new LinearLayout.LayoutParams(dp(24), dp(24)));
        contenido.addView(imagen);

        TextView etiqueta = crearTexto(titulo, 12, colorTextoSecundario(), false);
        etiqueta.setMinLines(2);
        LinearLayout.LayoutParams parametrosTitulo = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        parametrosTitulo.topMargin = dp(9);
        etiqueta.setLayoutParams(parametrosTitulo);
        contenido.addView(etiqueta);

        TextView numero = crearTexto(valor, 28, color, true);
        contenido.addView(numero);

        tarjeta.addView(contenido);
        return tarjeta;
    }

    private void mostrarGraficas(CalculadorEstadisticas.Resultado r)
    {
        if (mesSeleccionado == 0)
        {
            graficaBarras.establecerBarras(
                    new String[]{"Sep.", "Oct.", "Nov.", "Dic."},
                    r.devueltosMes,
                    r.pendientesMes
            );
        }
        else
        {
            int indice = mesSeleccionado - 9;
            graficaBarras.establecerBarras(
                    new String[]{nombresMeses[mesSeleccionado - 8]},
                    new int[]{r.devueltosMes[indice]},
                    new int[]{r.pendientesMes[indice]}
            );
        }

        graficaCircular.establecerCircular(r.devueltos, r.pendientes);

        leyendaCircular.removeAllViews();
        agregarLeyendaCircular("Devueltos", r.devueltos, graficaCircular.colorDevueltos());
        agregarLeyendaCircular("Sin devolver", r.pendientes, graficaCircular.colorPendientes());
    }

    private void configurarLeyendaBarras()
    {
        leyendaBarras.removeAllViews();
        leyendaBarras.addView(crearLeyenda("Devueltos", graficaBarras.colorDevueltos()));
        leyendaBarras.addView(crearLeyenda("Sin devolver", graficaBarras.colorPendientes()));
    }

    private LinearLayout crearLeyenda(String etiqueta, int color)
    {
        LinearLayout fila = new LinearLayout(this);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setGravity(Gravity.CENTER_VERTICAL);
        fila.setPadding(dp(5), dp(4), dp(5), dp(4));

        View punto = new View(this);
        punto.setBackground(fondoRedondeado(color, dp(3)));

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(10), dp(10));
        params.setMarginEnd(dp(6));
        fila.addView(punto, params);

        fila.addView(crearTexto(etiqueta, 11, colorTextoSecundario(), false));
        return fila;
    }

    private void agregarLeyendaCircular(String titulo, int valor, int color)
    {
        LinearLayout bloque = new LinearLayout(this);
        bloque.setOrientation(LinearLayout.VERTICAL);
        bloque.setPadding(0, dp(5), 0, dp(8));

        bloque.addView(crearLeyenda(titulo, color));

        TextView numero = crearTexto(String.valueOf(valor), 23, colorTexto(), true);
        numero.setPadding(dp(5), 0, 0, 0);
        bloque.addView(numero);

        leyendaCircular.addView(bloque);
    }

    private void mostrarRanking(
            LinearLayout contenedor,
            List<CalculadorEstadisticas.Ranking> ranking,
            boolean esLibro)
    {
        contenedor.removeAllViews();

        if (ranking.isEmpty())
        {
            TextView vacio = crearTexto("No hay préstamos en este periodo.", 13, colorTextoSecundario(), false);
            vacio.setPadding(0, dp(16), 0, dp(16));
            contenedor.addView(vacio);
            return;
        }

        int maximo = ranking.get(0).cantidad;

        for (int i = 0; i < ranking.size(); i++)
        {
            CalculadorEstadisticas.Ranking elemento = ranking.get(i);
            contenedor.addView(crearFilaRanking(elemento, i + 1, maximo, esLibro));
        }
    }

    private LinearLayout crearFilaRanking(
            CalculadorEstadisticas.Ranking elemento,
            int posicion,
            int maximo,
            boolean esLibro)
    {
        LinearLayout fila = new LinearLayout(this);
        fila.setOrientation(LinearLayout.HORIZONTAL);
        fila.setGravity(Gravity.CENTER_VERTICAL);
        fila.setPadding(0, dp(9), 0, dp(9));

        TextView numero = crearTexto(String.valueOf(posicion), 14, colorTextoSecundario(), true);
        numero.setGravity(Gravity.CENTER);
        fila.addView(numero, new LinearLayout.LayoutParams(dp(22), LinearLayout.LayoutParams.WRAP_CONTENT));

        if (esLibro)
        {
            ImageView portada = new ImageView(this);
            portada.setScaleType(ImageView.ScaleType.FIT_CENTER);

            LinearLayout.LayoutParams parametros = new LinearLayout.LayoutParams(dp(42), dp(60));
            parametros.setMarginEnd(dp(12));
            fila.addView(portada, parametros);

            Libro libro = libros.get(elemento.id);
            if (libro != null && libro.portada != null)
            {
                Glide.with(this)
                        .load(Archivos.portada(this, libro.portada))
                        .placeholder(android.R.drawable.ic_menu_gallery)
                        .error(android.R.drawable.ic_menu_gallery)
                        .into(portada);
            }
            else
            {
                portada.setImageResource(android.R.drawable.ic_menu_gallery);
            }
        }
        else
        {
            TextView avatar = crearTexto(
                    inicial(elemento.nombre),
                    18,
                    colorTema(com.google.android.material.R.attr.colorOnPrimaryContainer, 0xFF513577),
                    true
            );

            avatar.setGravity(Gravity.CENTER);
            avatar.setBackground(fondoRedondeado(
                    colorTema(com.google.android.material.R.attr.colorPrimaryContainer, 0xFFE6D9F8),
                    dp(50)
            ));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(dp(42), dp(42));
            params.setMarginEnd(dp(12));
            fila.addView(avatar, params);
        }

        LinearLayout informacion = new LinearLayout(this);
        informacion.setOrientation(LinearLayout.VERTICAL);
        fila.addView(informacion, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        informacion.addView(crearTexto(elemento.nombre, 14, colorTexto(), true));
        informacion.addView(crearTexto(
                esLibro ? "ISBN: " + elemento.id : "Matrícula: " + elemento.id,
                11,
                colorTextoSecundario(),
                false
        ));

        LinearProgressIndicator barra = new LinearProgressIndicator(this);
        barra.setIndeterminate(false);
        barra.setTrackThickness(dp(5));
        barra.setTrackCornerRadius(dp(3));
        barra.setMax(Math.max(1, maximo));
        barra.setIndicatorColor(graficaBarras.colorDevueltos());
        barra.setTrackColor(colorTema(com.google.android.material.R.attr.colorOutlineVariant, 0xFFDAD1E5));

        LinearLayout.LayoutParams parametrosBarra = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        parametrosBarra.topMargin = dp(8);
        informacion.addView(barra, parametrosBarra);
        barra.setProgress(elemento.cantidad);

        TextView cantidad = crearTexto(String.valueOf(elemento.cantidad), 20, graficaBarras.colorDevueltos(), true);
        cantidad.setGravity(Gravity.CENTER);

        LinearLayout.LayoutParams parametrosCantidad = new LinearLayout.LayoutParams(
                dp(38),
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        parametrosCantidad.setMarginStart(dp(8));
        fila.addView(cantidad, parametrosCantidad);

        return fila;
    }

    private String inicial(String nombre)
    {
        if (nombre == null || nombre.trim().isEmpty())
        {
            return "?";
        }
        return nombre.trim().substring(0, 1).toUpperCase(Locale.ROOT);
    }

    private TextView crearTexto(String texto, float tamano, int color, boolean negrita)
    {
        TextView vista = new TextView(this);
        vista.setText(texto);
        vista.setTextSize(tamano);
        vista.setTextColor(color);

        if (negrita)
        {
            vista.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        }

        return vista;
    }

    private GradientDrawable fondoRedondeado(int color, float radio)
    {
        GradientDrawable fondo = new GradientDrawable();
        fondo.setColor(color);
        fondo.setCornerRadius(radio);
        return fondo;
    }

    private int colorTema(int atributo, int predeterminado)
    {
        return MaterialColors.getColor(this, atributo, predeterminado);
    }

    private int colorTexto()
    {
        return colorTema(com.google.android.material.R.attr.colorOnSurface, 0xFF333333);
    }

    private int colorTextoSecundario()
    {
        return colorTema(com.google.android.material.R.attr.colorOnSurfaceVariant, 0xFF777777);
    }

    private int dp(float valor)
    {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onResume()
    {
        super.onResume();
        if (sesion == null)
        {
            return;
        }

        if (!sesion.haySesion() || !sesion.esAdministrador())
        {
            finish();
            return;
        }

        if (datosCargados)
        {
            actualizarPantalla();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle outState)
    {
        outState.putInt("anio", anioSeleccionado);
        outState.putInt("mes", mesSeleccionado);
        super.onSaveInstanceState(outState);
    }
}
