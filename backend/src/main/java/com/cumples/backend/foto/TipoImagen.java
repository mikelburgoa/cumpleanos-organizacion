package com.cumples.backend.foto;

import java.util.Optional;

/**
 * Reconoce el tipo de imagen por sus primeros bytes (la "firma"), no por la extensión
 * ni por el Content-Type, que los pone quien sube el archivo y se pueden falsificar.
 * Solo admitimos formatos de foto; nada de SVG (puede llevar JavaScript) ni otros.
 */
public enum TipoImagen {
    JPEG("jpg"), PNG("png"), WEBP("webp"), HEIC("heic");

    private final String extension;

    TipoImagen(String extension) { this.extension = extension; }

    public String extension() { return extension; }

    public static Optional<TipoImagen> detectar(byte[] b) {
        if (b == null || b.length < 12) return Optional.empty();
        if ((b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) return Optional.of(JPEG);
        if ((b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') return Optional.of(PNG);
        if (b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F' && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return Optional.of(WEBP);
        }
        // HEIC/HEIF (fotos de iPhone): "ftyp" en el byte 4 y una marca heic/heix/mif1
        if (b[4] == 'f' && b[5] == 't' && b[6] == 'y' && b[7] == 'p') {
            String marca = new String(b, 8, 4, java.nio.charset.StandardCharsets.US_ASCII);
            if (marca.equals("heic") || marca.equals("heix") || marca.equals("mif1") || marca.equals("msf1")) {
                return Optional.of(HEIC);
            }
        }
        return Optional.empty();
    }
}
