package com.example.biblioteca_alexj.datos.remoto.dto;

public class SolicitudPrestamo
{
    public String idSolicitud;

    public String claveUsuario;

    public String nombreUsuario;

    public String isbn;

    public String titulo;

    public String estado;

    public String fechaSolicitud;

    public String fechaResolucion;

    public String idPrestamo;

    public String motivo;

    public String resueltoPor;

    public boolean estaPendiente()
    {
        return "pendiente".equals(estado);
    }

    public boolean estaProcesando()
    {
        return "procesando".equals(estado);
    }

    public boolean estaAprobada()
    {
        return "aprobada".equals(estado);
    }

    public boolean puedeAprobarse()
    {
        return estaPendiente() || estaProcesando();
    }

    public String estadoVisible()
    {
        switch (estado == null ? "" : estado)
        {
            case "pendiente":
                return "Pendiente de aprobación";

            case "procesando":
                return "Procesando aprobación";

            case "aprobada":
                return "Préstamo aprobado";

            case "rechazada":
                return "Solicitud rechazada";

            case "cancelada":
                return "Solicitud cancelada";

            default:
                return "Estado desconocido";
        }
    }
}