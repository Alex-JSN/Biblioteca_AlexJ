package com.example.biblioteca_alexj.util;

import android.text.Editable;
import android.text.TextWatcher;

import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.Observer;

import com.google.android.material.textfield.TextInputEditText;

import java.util.Collections;
import java.util.List;

public class ControladorBusqueda<T>
        implements TextWatcher, DefaultLifecycleObserver
{
    private final LifecycleOwner propietario;
    private final TextInputEditText etBuscar;
    private final Consulta<T> consulta;
    private final Resultado<T> resultado;

    private LiveData<List<T>> fuente;
    private Observer<List<T>> observador;
    private boolean cerrado;

    @FunctionalInterface
    public interface Consulta<T>
    {
        LiveData<List<T>> buscar(String texto);
    }

    @FunctionalInterface
    public interface Resultado<T>
    {
        void recibir(List<T> lista, String texto);
    }

    public ControladorBusqueda(
            LifecycleOwner propietario,
            TextInputEditText etBuscar,
            Consulta<T> consulta,
            Resultado<T> resultado)
    {
        this.propietario = propietario;
        this.etBuscar = etBuscar;
        this.consulta = consulta;
        this.resultado = resultado;

        propietario.getLifecycle().addObserver(this);
        etBuscar.addTextChangedListener(this);

        cargar(etBuscar.getText() == null
                ? ""
                : etBuscar.getText().toString());
    }

    public void cargar(String texto)
    {
        if (cerrado)
        {
            return;
        }

        String busqueda = texto == null ? "" : texto.trim();

        retirarObservador();

        fuente = consulta.buscar(busqueda);

        observador = lista -> resultado.recibir(
                lista == null ? Collections.emptyList() : lista,
                busqueda
        );

        fuente.observe(propietario, observador);
    }

    private void retirarObservador()
    {
        if (fuente != null && observador != null)
        {
            fuente.removeObserver(observador);
        }

        fuente = null;
        observador = null;
    }

    @Override
    public void beforeTextChanged(
            CharSequence s, int start, int count, int after)
    {
    }

    @Override
    public void onTextChanged(
            CharSequence s, int start, int before, int count)
    {
        cargar(s.toString());
    }

    @Override
    public void afterTextChanged(Editable s)
    {
    }

    public void cerrar()
    {
        if (cerrado)
        {
            return;
        }

        cerrado = true;

        etBuscar.removeTextChangedListener(this);
        retirarObservador();

        propietario.getLifecycle().removeObserver(this);
    }

    @Override
    public void onDestroy(LifecycleOwner owner)
    {
        cerrar();
    }
}