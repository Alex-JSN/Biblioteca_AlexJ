package com.example.biblioteca_alexj.ui.estadisticas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import com.google.android.material.color.MaterialColors;

public class GraficaPrestamos extends View
{
    private final Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);

    private String[] etiquetas = new String[0];
    private int[] devueltos = new int[0];
    private int[] pendientes = new int[0];

    private int totalDevueltos;
    private int totalPendientes;
    private boolean circular;

    public GraficaPrestamos(Context contexto)
    {
        super(contexto);
    }

    public GraficaPrestamos(Context contexto, AttributeSet atributos)
    {
        super(contexto, atributos);
    }

    public GraficaPrestamos(Context contexto, AttributeSet atributos, int estilo)
    {
        super(contexto, atributos, estilo);
    }

    public void establecerBarras(String[] etiquetas, int[] devueltos, int[] pendientes)
    {
        if (etiquetas.length != devueltos.length || etiquetas.length != pendientes.length)
        {
            throw new IllegalArgumentException("Los datos de la gráfica no coinciden.");
        }

        this.etiquetas = etiquetas.clone();
        this.devueltos = devueltos.clone();
        this.pendientes = pendientes.clone();
        circular = false;

        StringBuilder descripcion = new StringBuilder("Préstamos por mes. ");
        for (int i = 0; i < etiquetas.length; i++)
        {
            descripcion.append(etiquetas[i])
                    .append(": ")
                    .append(devueltos[i] + pendientes[i])
                    .append(" préstamos, ")
                    .append(devueltos[i])
                    .append(" devueltos, ")
                    .append(pendientes[i])
                    .append(" sin devolver. ");
        }

        setContentDescription(descripcion.toString());
        invalidate();
    }

    public void establecerCircular(int devueltos, int pendientes)
    {
        totalDevueltos = Math.max(0, devueltos);
        totalPendientes = Math.max(0, pendientes);
        circular = true;

        setContentDescription(
                totalDevueltos + " devueltos y " + totalPendientes + " sin devolver"
        );
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas)
    {
        super.onDraw(canvas);
        if (circular)
        {
            dibujarCircular(canvas);
        }
        else
        {
            dibujarBarras(canvas);
        }
    }

    private void dibujarBarras(Canvas canvas)
    {
        if (etiquetas.length == 0)
        {
            return;
        }

        float izquierda = dp(36);
        float derecha = getWidth() - dp(12);
        float arriba = dp(28);
        float abajo = getHeight() - dp(34);

        float ancho = derecha - izquierda;
        float alto = abajo - arriba;

        if (ancho <= 0 || alto <= 0)
        {
            return;
        }

        int maximo = 0;
        for (int i = 0; i < etiquetas.length; i++)
        {
            maximo = Math.max(maximo, devueltos[i] + pendientes[i]);
        }

        int intervalo = Math.max(1, (int) Math.ceil(maximo / 4.0));
        int limite = intervalo * 4;

        pincel.setStyle(Paint.Style.FILL);
        pincel.setTypeface(Typeface.DEFAULT);
        pincel.setTextSize(sp(10));

        for (int i = 0; i <= 4; i++)
        {
            float y = abajo - alto * i / 4f;

            pincel.setColor(colorBorde());
            pincel.setStrokeWidth(dp(1));
            canvas.drawLine(izquierda, y, derecha, y, pincel);

            pincel.setColor(colorSecundario());
            pincel.setTextAlign(Paint.Align.RIGHT);
            canvas.drawText(
                    String.valueOf(intervalo * i),
                    izquierda - dp(7),
                    y + dp(4),
                    pincel
            );
        }

        float espacio = ancho / etiquetas.length;
        float anchoBarra = Math.min(dp(44), espacio * 0.62f);

        for (int i = 0; i < etiquetas.length; i++)
        {
            float centro = izquierda + espacio * i + espacio / 2f;
            float x1 = centro - anchoBarra / 2f;
            float x2 = centro + anchoBarra / 2f;

            int total = devueltos[i] + pendientes[i];
            float alturaDevueltos = alto * devueltos[i] / limite;
            float alturaPendientes = alto * pendientes[i] / limite;
            float yDevueltos = abajo - alturaDevueltos;
            float yTotal = yDevueltos - alturaPendientes;

            if (devueltos[i] > 0)
            {
                pincel.setColor(colorDevueltos());
                canvas.drawRect(x1, yDevueltos, x2, abajo, pincel);
            }

            if (pendientes[i] > 0)
            {
                pincel.setColor(colorPendientes());
                canvas.drawRect(x1, yTotal, x2, yDevueltos, pincel);
            }

            pincel.setColor(colorTexto());
            pincel.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
            pincel.setTextSize(sp(12));
            pincel.setTextAlign(Paint.Align.CENTER);

            canvas.drawText(String.valueOf(total), centro, yTotal - dp(7), pincel);

            pincel.setTypeface(Typeface.DEFAULT);
            pincel.setTextSize(sp(11));
            pincel.setColor(colorSecundario());
            canvas.drawText(etiquetas[i], centro, abajo + dp(20), pincel);
        }
    }

    private void dibujarCircular(Canvas canvas)
    {
        float centroX = getWidth() / 2f;
        float centroY = getHeight() / 2f;
        float grosor = dp(21);

        float radio = Math.min(getWidth(), getHeight()) / 2f - grosor / 2f - dp(8);
        if (radio <= 0)
        {
            return;
        }

        RectF circulo = new RectF(
                centroX - radio,
                centroY - radio,
                centroX + radio,
                centroY + radio
        );

        int total = totalDevueltos + totalPendientes;

        pincel.setStyle(Paint.Style.STROKE);
        pincel.setStrokeWidth(grosor);
        pincel.setStrokeCap(Paint.Cap.BUTT);
        pincel.setColor(colorBorde());

        canvas.drawCircle(centroX, centroY, radio, pincel);

        if (total > 0)
        {
            float anguloDevueltos = 360f * totalDevueltos / total;

            if (totalDevueltos > 0)
            {
                pincel.setColor(colorDevueltos());
                canvas.drawArc(circulo, -90, anguloDevueltos, false, pincel);
            }

            if (totalPendientes > 0)
            {
                pincel.setColor(colorPendientes());
                canvas.drawArc(circulo, -90 + anguloDevueltos, 360f - anguloDevueltos, false, pincel);
            }
        }

        pincel.setStyle(Paint.Style.FILL);
        pincel.setColor(colorTexto());
        pincel.setTextAlign(Paint.Align.CENTER);
        pincel.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        pincel.setTextSize(sp(27));

        canvas.drawText(String.valueOf(total), centroX, centroY + dp(1), pincel);

        pincel.setTypeface(Typeface.DEFAULT);
        pincel.setTextSize(sp(11));
        pincel.setColor(colorSecundario());
        canvas.drawText("Préstamos", centroX, centroY + dp(19), pincel);
    }

    public int colorDevueltos()
    {
        return MaterialColors.getColor(
                this,
                androidx.appcompat.R.attr.colorPrimary,
                0xFF7955B5
        );
    }

    public int colorPendientes()
    {
        boolean oscuro =
                (getResources().getConfiguration().uiMode
                        & android.content.res.Configuration.UI_MODE_NIGHT_MASK)
                        == android.content.res.Configuration.UI_MODE_NIGHT_YES;

        return oscuro ? 0xFFE5B66C : 0xFFC28A39;
    }

    private int colorTexto()
    {
        return MaterialColors.getColor(
                this,
                com.google.android.material.R.attr.colorOnSurface,
                0xFF333333
        );
    }

    private int colorSecundario()
    {
        return MaterialColors.getColor(
                this,
                com.google.android.material.R.attr.colorOnSurfaceVariant,
                0xFF777777
        );
    }

    private int colorBorde()
    {
        return MaterialColors.getColor(
                this,
                com.google.android.material.R.attr.colorOutlineVariant,
                0xFFD8D0E0
        );
    }

    private float dp(float valor)
    {
        return valor * getResources().getDisplayMetrics().density;
    }

    private float sp(float valor)
    {
        return android.util.TypedValue.applyDimension(
                android.util.TypedValue.COMPLEX_UNIT_SP,
                valor,
                getResources().getDisplayMetrics()
        );
    }
}
