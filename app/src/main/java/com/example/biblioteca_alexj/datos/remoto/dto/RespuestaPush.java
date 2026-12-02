package com.example.biblioteca_alexj.datos.remoto.dto;

import java.util.List;
import java.util.Map;

public class RespuestaPush {

    // tabla -> lista de identificadores que el servidor aceptó
    public Map<String, List<String>> aceptados;
    public List<Rechazo> rechazados;

    public static class Rechazo {
        public String tabla;
        public String id;
        public String error;
    }
}