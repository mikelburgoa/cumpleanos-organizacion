package com.cumples.backend.foto;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.cumples.backend.comun.NoEncontradoException;
import com.cumples.backend.comun.PeticionInvalidaException;

/**
 * Galería de fotos. Al subir: como mucho 10 MB, tipo comprobado por los bytes ({@link TipoImagen}),
 * nombre generado por el servidor y archivo enviado a {@link AlmacenFotos}. En la base de datos quedan
 * el id del archivo, las medidas, los textos en castellano y catalán, el orden y si es visible.
 */
@Service
public class FotoService {

    private static final Logger log = LoggerFactory.getLogger(FotoService.class);
    static final long TAMANO_MAXIMO = 10L * 1024 * 1024; // 10 MB (límite del plan gratuito de Cloudinary)

    private final FotoRepository fotos;
    private final AlmacenFotos almacen;
    private final Clock reloj;

    public FotoService(FotoRepository fotos, AlmacenFotos almacen, Clock reloj) {
        this.fotos = fotos;
        this.almacen = almacen;
        this.reloj = reloj;
    }

    public boolean configurado() {
        return almacen.configurado();
    }

    @Transactional
    public FotoAdminDto subir(MultipartFile archivo, Foto.Textos textos, String adminId) {
        if (archivo == null || archivo.isEmpty()) throw new PeticionInvalidaException("archivo_vacio");
        if (archivo.getSize() > TAMANO_MAXIMO) throw new PeticionInvalidaException("archivo_demasiado_grande");
        byte[] contenido;
        try {
            contenido = archivo.getBytes();
        } catch (IOException e) {
            throw new PeticionInvalidaException("archivo_ilegible");
        }
        TipoImagen tipo = TipoImagen.detectar(contenido).orElseThrow(() -> new PeticionInvalidaException("formato_no_permitido"));

        // Nombre generado por nosotros: nunca usamos el nombre que trae el archivo
        AlmacenFotos.FotoSubida subida = almacen.subir(contenido, "foto." + tipo.extension());
        Foto f = fotos.save(new Foto(subida.idPublico(), subida.ancho(), subida.alto(), limpiar(textos),
                fotos.ordenMaximo() + 1, Instant.now(reloj)));
        log.info("Admin {} subió la foto {}", adminId, f.getId());
        return FotoAdminDto.de(f, almacen);
    }

    @Transactional(readOnly = true)
    public List<FotoAdminDto> listarTodas() {
        return fotos.findAllByOrderByOrdenAscCreadaEnDesc().stream().map(f -> FotoAdminDto.de(f, almacen)).toList();
    }

    @Transactional(readOnly = true)
    public List<FotoPublicaDto> publicas() {
        if (!almacen.configurado()) return List.of();
        return fotos.findByVisibleTrueOrderByOrdenAscCreadaEnDesc(Limit.of(12))
                .stream().map(f -> FotoPublicaDto.de(f, almacen)).toList();
    }

    @Transactional
    public FotoAdminDto editar(Long id, Foto.Textos textos, Boolean visible, Integer orden, String adminId) {
        Foto f = fotos.findById(id).orElseThrow(() -> new NoEncontradoException("foto_no_encontrada"));
        if (textos != null) f.actualizar(limpiar(textos));
        if (visible != null) f.setVisible(visible);
        if (orden != null) f.setOrden(orden);
        log.info("Admin {} editó la foto {}", adminId, id);
        return FotoAdminDto.de(f, almacen);
    }

    @Transactional
    public void eliminar(Long id, String adminId) {
        Foto f = fotos.findById(id).orElseThrow(() -> new NoEncontradoException("foto_no_encontrada"));
        fotos.delete(f);
        almacen.borrar(f.getIdPublico());
        log.info("Admin {} eliminó la foto {}", adminId, id);
    }

    private static Foto.Textos limpiar(Foto.Textos t) {
        return new Foto.Textos(t.altEs().strip(), t.altCa().strip(), vacioANull(t.pieEs()), vacioANull(t.pieCa()));
    }

    private static String vacioANull(String s) {
        return s == null || s.isBlank() ? null : s.strip();
    }

    /** Las tarjetas de la galería son verticales 4:5, el formato habitual de las fotos de móvil. */
    static final int ANCHO_TARJETA = 600;
    static final int ALTO_TARJETA = 750;

    public record FotoAdminDto(Long id, String miniatura, String altEs, String altCa, String pieEs, String pieCa,
                               int orden, boolean visible) {
        static FotoAdminDto de(Foto f, AlmacenFotos a) {
            return new FotoAdminDto(f.getId(), a.urlRecortada(f.getIdPublico(), 400, 500), f.getAltEs(), f.getAltCa(),
                    f.getPieEs(), f.getPieCa(), f.getOrden(), f.isVisible());
        }
    }

    /** Dos tamaños: el navegador elige el adecuado (srcset) y en móvil descarga el pequeño. */
    public record FotoPublicaDto(String url, String url2x, int ancho, int alto, String altEs, String altCa,
                                 String pieEs, String pieCa) {
        static FotoPublicaDto de(Foto f, AlmacenFotos a) {
            return new FotoPublicaDto(a.urlRecortada(f.getIdPublico(), ANCHO_TARJETA, ALTO_TARJETA),
                    a.urlRecortada(f.getIdPublico(), ANCHO_TARJETA * 2, ALTO_TARJETA * 2), ANCHO_TARJETA, ALTO_TARJETA,
                    f.getAltEs(), f.getAltCa(), f.getPieEs(), f.getPieCa());
        }
    }
}
