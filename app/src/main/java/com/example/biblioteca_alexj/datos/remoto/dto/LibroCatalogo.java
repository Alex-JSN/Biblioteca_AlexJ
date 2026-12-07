package com.example.biblioteca_alexj.datos.remoto.dto;

import com.google.gson.annotations.SerializedName;

public class LibroCatalogo
{
    @SerializedName("ISBN")
    public String isbn;

    @SerializedName("Titulo")
    public String titulo;

    @SerializedName("Edicion")
    public String edicion;

    @SerializedName("Portada")
    public String portada;

    @SerializedName("Editorial")
    public String editorial;

    @SerializedName("Estado")
    public String estado;

    @SerializedName("IdSolicitud")
    public String idSolicitud;

    @SerializedName("FechaVencimiento")
    public String fechaVencimiento;

    @SerializedName("Motivo")
    public String motivo;

    public boolean estaDisponible()
    {
        return "disponible".equals(estado);
    }

    public boolean tienePrestamoVigente()
    {
        return "vigente".equals(estado);
    }

    public boolean tieneSolicitudPendiente()
    {
        return "pendiente".equals(estado);
    }

    public boolean estaProcesando()
    {
        return "procesando".equals(estado);
    }

    public boolean estaRechazada()
    {
        return "rechazada".equals(estado);
    }

    public boolean estaCancelada()
    {
        return "cancelada".equals(estado);
    }

    public boolean estaFinalizada()
    {
        return "finalizado".equals(estado);
    }

    public boolean puedeSolicitarse()
    {
        return estaDisponible() ||
                estaRechazada() ||
                estaCancelada() ||
                estaFinalizada();
    }

    public String estadoVisible()
    {
        switch (estado == null ? "" : estado)
        {
            case "disponible":
                return "Disponible para solicitar";
            case "vigente":
                return "Préstamo vigente";
            case "pendiente":
                return "Solicitud pendiente";
            case "procesando":
                return "Procesando aprobación";
            case "rechazada":
                return "Solicitud rechazada";
            case "cancelada":
                return "Solicitud cancelada";
            case "finalizado":
                return "Préstamo finalizado";
            default:
                return "Estado no disponible";
        }
    }
}
