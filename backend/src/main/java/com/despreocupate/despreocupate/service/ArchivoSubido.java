package com.despreocupate.despreocupate.service;

import java.util.Base64;
import java.util.List;

// Archivo en formato data URL (el que da FileReader), pasado a bytes
public record ArchivoSubido(String tipo, byte[] contenido) {

    public static ArchivoSubido desdeDataUrl(String dataUrl, List<String> tiposPermitidos, int maximoBytes) {
        if (dataUrl == null || !dataUrl.startsWith("data:") || !dataUrl.contains(";base64,")) {
            throw new IllegalArgumentException("El archivo no tiene un formato válido.");
        }
        int separador = dataUrl.indexOf(";base64,");
        String tipo = dataUrl.substring(5, separador).toLowerCase();
        if (!tiposPermitidos.contains(tipo)) {
            throw new IllegalArgumentException("Tipo de archivo no permitido.");
        }

        byte[] contenido;
        try {
            contenido = Base64.getDecoder().decode(dataUrl.substring(separador + 8));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("El archivo está dañado.");
        }
        if (contenido.length == 0) {
            throw new IllegalArgumentException("El archivo está vacío.");
        }
        if (contenido.length > maximoBytes) {
            throw new IllegalArgumentException("El archivo es demasiado grande (máximo " + (maximoBytes / (1024 * 1024)) + " MB).");
        }
        return new ArchivoSubido(tipo, contenido);
    }
}
