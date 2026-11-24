package com.cumples.backend.foto;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.Test;

class TipoImagenTest {

    private static byte[] conRelleno(byte... inicio) {
        return Arrays.copyOf(inicio, 32);
    }

    @Test
    void reconoceJpegPngWebpYHeic() {
        assertThat(TipoImagen.detectar(conRelleno((byte) 0xFF, (byte) 0xD8, (byte) 0xFF))).contains(TipoImagen.JPEG);
        assertThat(TipoImagen.detectar(conRelleno((byte) 0x89, (byte) 'P', (byte) 'N', (byte) 'G'))).contains(TipoImagen.PNG);
        assertThat(TipoImagen.detectar(Arrays.copyOf("RIFF\0\0\0\0WEBPVP8 ".getBytes(StandardCharsets.US_ASCII), 32))).contains(TipoImagen.WEBP);
        assertThat(TipoImagen.detectar(Arrays.copyOf("\0\0\0\u0018ftypheic".getBytes(StandardCharsets.US_ASCII), 32))).contains(TipoImagen.HEIC);
    }

    @Test
    void rechazaSvgEjecutablesYArchivosDisfrazados() {
        assertThat(TipoImagen.detectar("<svg onload=alert(1)>".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(TipoImagen.detectar(conRelleno((byte) 'M', (byte) 'Z'))).isEmpty(); // ejecutable de Windows
        assertThat(TipoImagen.detectar("<?php system($_GET['c']); ?>".getBytes(StandardCharsets.UTF_8))).isEmpty();
        assertThat(TipoImagen.detectar(new byte[3])).isEmpty();
    }
}
