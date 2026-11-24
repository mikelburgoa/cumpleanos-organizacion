package com.cumples.backend.foto;

/**
 * Dónde se guardan los archivos de las fotos. Hoy Cloudinary; si mañana es S3, R2 o un
 * servidor propio, se escribe otra implementación y el resto del código no cambia.
 */
public interface AlmacenFotos {

    boolean configurado();

    FotoSubida subir(byte[] contenido, String nombreArchivo);

    void borrar(String idPublico);

    /** URL de la foto redimensionada a ese ancho, optimizada y sin metadatos. */
    String url(String idPublico, int ancho);

    /**
     * URL de la foto recortada a ese tamaño exacto, centrando el recorte en lo importante
     * (caras, personas) en vez de en el centro geométrico.
     */
    String urlRecortada(String idPublico, int ancho, int alto);

    record FotoSubida(String idPublico, int ancho, int alto) { }
}
