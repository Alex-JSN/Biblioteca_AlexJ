package com.example.biblioteca_alexj.ui.catalogo;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.biblioteca_alexj.R;
import com.example.biblioteca_alexj.datos.remoto.dto.LibroCatalogo;
import com.example.biblioteca_alexj.util.SesionUsuario;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.List;

public class CatalogoActivity extends AppCompatActivity
{
    private static final long RETRASO_BUSQUEDA = 180;
    private static final int MENU_SOLICITUDES = 1001;
    private static final int MENU_ACTUALIZAR = 1002;

    private final Handler handlerBusqueda = new Handler(Looper.getMainLooper());
    private Runnable tareaBusqueda;

    private RecyclerView rvCatalogo;
    private TextInputEditText etBuscar;
    private TextView tvResultados;
    private TextView tvEstado;
    private ImageView ivEstado;
    private LinearLayout contenedorEstado;
    private CircularProgressIndicator progreso;
    private MaterialButton btnReintentar;

    private CatalogoAdaptador adaptador;
    private CatalogoViewModel viewModel;
    private SolicitudesDialogo solicitudesDialogo;

    @Override
    protected void onCreate(Bundle savedInstanceState)
    {
        super.onCreate(savedInstanceState);

        SesionUsuario sesion = new SesionUsuario(this);
        if (!sesion.haySesion())
        {
            finish();
            return;
        }

        setContentView(R.layout.activity_catalogo);

        viewModel = new ViewModelProvider(this).get(CatalogoViewModel.class);
        solicitudesDialogo = new SolicitudesDialogo(this);

        enlazarVistas();
        configurarToolbar();
        configurarRecyclerView();
        configurarBusqueda();
        configurarObservadores();

        btnReintentar.setOnClickListener(v -> viewModel.cargar(true));
        viewModel.cargar(false);
    }

    private void enlazarVistas()
    {
        rvCatalogo = findViewById(R.id.rvCatalogo);
        etBuscar = findViewById(R.id.etBuscar);
        tvResultados = findViewById(R.id.tvResultadosCatalogo);
        tvEstado = findViewById(R.id.tvEstadoCatalogo);
        ivEstado = findViewById(R.id.ivEstadoCatalogo);
        contenedorEstado = findViewById(R.id.contenedorEstadoCatalogo);
        progreso = findViewById(R.id.progresoCatalogo);
        btnReintentar = findViewById(R.id.btnReintentarCatalogo);
    }

    private void configurarToolbar()
    {
        MaterialToolbar toolbar = findViewById(R.id.toolbarCatalogo);
        toolbar.setNavigationOnClickListener(v -> finish());

        Menu menu = toolbar.getMenu();
        SesionUsuario sesion = new SesionUsuario(this);

        if (!sesion.esAdministrador())
        {
            MenuItem solicitudes = menu.add(Menu.NONE, MENU_SOLICITUDES, 0, "Mis solicitudes");
            solicitudes.setIcon(R.drawable.ic_prestamos);
            solicitudes.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
        }

        MenuItem actualizar = menu.add(Menu.NONE, MENU_ACTUALIZAR, 1, "Actualizar catálogo");
        actualizar.setIcon(R.drawable.ic_sincronizar);
        actualizar.setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);

        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == MENU_SOLICITUDES)
            {
                solicitudesDialogo.mostrarHistorial();
                return true;
            }
            if (item.getItemId() == MENU_ACTUALIZAR)
            {
                viewModel.cargar(true);
                return true;
            }
            return false;
        });
    }

    private void configurarRecyclerView()
    {
        adaptador = new CatalogoAdaptador(this::mostrarDetalle);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setItemPrefetchEnabled(true);
        rvCatalogo.setLayoutManager(layoutManager);
        rvCatalogo.setHasFixedSize(true);
        rvCatalogo.setItemAnimator(null);
        rvCatalogo.setAdapter(adaptador);
    }

    private void configurarBusqueda()
    {
        TextInputLayout tilBuscar = findViewById(R.id.tilBuscar);
        tilBuscar.setHint("Buscar título o ISBN");

        etBuscar.setText(viewModel.obtenerConsultaActual());
        etBuscar.addTextChangedListener(new TextWatcher()
        {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after)
            {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count)
            {
                programarBusqueda(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s)
            {
            }
        });
    }

    private void programarBusqueda(String consulta)
    {
        if (tareaBusqueda != null)
        {
            handlerBusqueda.removeCallbacks(tareaBusqueda);
        }

        tareaBusqueda = () -> {
            if (!isFinishing() && !isDestroyed() && viewModel != null)
            {
                viewModel.buscar(consulta);
            }
            tareaBusqueda = null;
        };

        handlerBusqueda.postDelayed(tareaBusqueda, RETRASO_BUSQUEDA);
    }

    private void configurarObservadores()
    {
        viewModel.obtenerEstado().observe(this, estado -> {
            if (estado == null || isFinishing() || isDestroyed())
            {
                return;
            }

            switch (estado)
            {
                case INICIAL:
                    break;
                case CARGANDO:
                    mostrarCarga();
                    break;
                case CARGADO:
                    mostrarResultados(viewModel.obtenerResultados().getValue());
                    break;
                case ERROR:
                    mostrarError(viewModel.obtenerMensajeError().getValue());
                    break;
            }
        });

        viewModel.obtenerResultados().observe(this, libros -> {
            if (isFinishing() || isDestroyed())
            {
                return;
            }

            CatalogoViewModel.Estado estado = viewModel.obtenerEstado().getValue();
            if (estado == CatalogoViewModel.Estado.CARGADO)
            {
                mostrarResultados(libros);
            }
        });
    }

    private void mostrarCarga()
    {
        progreso.setVisibility(View.VISIBLE);
        contenedorEstado.setVisibility(View.GONE);
        rvCatalogo.setVisibility(View.GONE);
        etBuscar.setEnabled(false);
        tvResultados.setText("Cargando catálogo...");
    }

    private void mostrarResultados(List<LibroCatalogo> libros)
    {
        if (isFinishing() || isDestroyed())
        {
            return;
        }

        if (!viewModel.sesionVigente())
        {
            finish();
            return;
        }

        progreso.setVisibility(View.GONE);
        etBuscar.setEnabled(true);
        adaptador.submitList(libros);

        int cantidad = libros == null ? 0 : libros.size();
        tvResultados.setText(cantidad == 1 ? "1 libro encontrado" : cantidad + " libros encontrados");

        if (cantidad == 0)
        {
            rvCatalogo.setVisibility(View.GONE);
            contenedorEstado.setVisibility(View.VISIBLE);
            ivEstado.setImageResource(R.drawable.ic_catalogo);

            boolean busquedaVacia = viewModel.obtenerConsultaActual().trim().isEmpty();
            tvEstado.setText(
                    busquedaVacia
                            ? "No hay libros disponibles."
                            : "No se encontraron libros con esa búsqueda."
            );
            btnReintentar.setVisibility(View.GONE);
        }
        else
        {
            contenedorEstado.setVisibility(View.GONE);
            rvCatalogo.setVisibility(View.VISIBLE);
        }
    }

    private void mostrarError(String mensaje)
    {
        progreso.setVisibility(View.GONE);
        rvCatalogo.setVisibility(View.GONE);
        etBuscar.setEnabled(false);
        contenedorEstado.setVisibility(View.VISIBLE);
        ivEstado.setImageResource(R.drawable.ic_wifi_desconectado);
        tvResultados.setText("Catálogo no disponible");
        tvEstado.setText(
                mensaje == null || mensaje.trim().isEmpty()
                        ? "No se pudo cargar el catálogo."
                        : mensaje
        );
        btnReintentar.setVisibility(View.VISIBLE);
    }

    private void mostrarDetalle(LibroCatalogo libro)
    {
        if (isFinishing() || isDestroyed() || libro == null)
        {
            return;
        }

        if (!viewModel.sesionVigente())
        {
            finish();
            return;
        }

        SesionUsuario sesion = new SesionUsuario(this);
        if (sesion.esAdministrador())
        {
            new MaterialAlertDialogBuilder(this)
                    .setTitle(libro.titulo)
                    .setMessage(
                            "ISBN: " + libro.isbn
                                    + "\nEditorial: " + (libro.editorial == null ? "" : libro.editorial)
                    )
                    .setPositiveButton("Cerrar", null)
                    .show();
            return;
        }

        solicitudesDialogo.mostrarLibro(libro);
    }

    @Override
    protected void onResume()
    {
        super.onResume();
        if (viewModel != null && !viewModel.sesionVigente())
        {
            finish();
        }
    }

    @Override
    protected void onPause()
    {
        if (tareaBusqueda != null)
        {
            handlerBusqueda.removeCallbacks(tareaBusqueda);
            tareaBusqueda = null;

            if (!isFinishing() && viewModel != null && etBuscar != null && etBuscar.getText() != null)
            {
                viewModel.buscar(etBuscar.getText().toString());
            }
        }
        super.onPause();
    }

    @Override
    protected void onDestroy()
    {
        handlerBusqueda.removeCallbacksAndMessages(null);
        tareaBusqueda = null;
        super.onDestroy();
    }
}
