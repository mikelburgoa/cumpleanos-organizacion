package com.cumples.backend.foto;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.cumples.backend.comun.PeticionInvalidaException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Fotos: galería pública y gestión en el panel (subir, editar textos, orden y visibilidad, y borrar). */
@RestController
public class FotoController {

    private final FotoService servicio;
    private final com.cumples.backend.auditoria.RegistroActividad registro;

    public FotoController(FotoService servicio, com.cumples.backend.auditoria.RegistroActividad registro) {
        this.servicio = servicio;
        this.registro = registro;
    }

    @GetMapping("/api/public/fotos")
    public List<FotoService.FotoPublicaDto> publicas() {
        return servicio.publicas();
    }

    @GetMapping("/api/admin/fotos")
    public Map<String, Object> listar() {
        return Map.of("configurado", servicio.configurado(), "fotos", servicio.listarTodas());
    }

    @PostMapping(value = "/api/admin/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FotoService.FotoAdminDto subir(@RequestParam("archivo") MultipartFile archivo,
                                          @RequestParam String altEs, @RequestParam String altCa,
                                          @RequestParam(required = false) String pieEs,
                                          @RequestParam(required = false) String pieCa,
                                          @AuthenticationPrincipal Jwt jwt) {
        validarTextos(altEs, altCa, pieEs, pieCa);
        var r = servicio.subir(archivo, new Foto.Textos(altEs, altCa, pieEs, pieCa), jwt.getSubject());
        registro.registrar(jwt, "FOTO_SUBIDA", "Foto #" + r.id());
        return r;
    }

    @PatchMapping("/api/admin/fotos/{id}")
    public FotoService.FotoAdminDto editar(@PathVariable Long id, @Valid @RequestBody Edicion e,
                                           @AuthenticationPrincipal Jwt jwt) {
        Foto.Textos textos = null;
        if (e.altEs() != null || e.altCa() != null) {
            validarTextos(e.altEs(), e.altCa(), e.pieEs(), e.pieCa());
            textos = new Foto.Textos(e.altEs(), e.altCa(), e.pieEs(), e.pieCa());
        }
        var r = servicio.editar(id, textos, e.visible(), e.orden(), jwt.getSubject());
        registro.registrar(jwt, "FOTO_EDITADA", "Foto #" + id);
        return r;
    }

    @DeleteMapping("/api/admin/fotos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, @AuthenticationPrincipal Jwt jwt) {
        servicio.eliminar(id, jwt.getSubject());
        registro.registrar(jwt, "FOTO_ELIMINADA", "Foto #" + id);
    }

    private static void validarTextos(String altEs, String altCa, String pieEs, String pieCa) {
        if (altEs == null || altEs.isBlank() || altCa == null || altCa.isBlank()) throw new PeticionInvalidaException("alt_obligatorio");
        if (altEs.length() > 200 || altCa.length() > 200) throw new PeticionInvalidaException("alt_demasiado_largo");
        if ((pieEs != null && pieEs.length() > 150) || (pieCa != null && pieCa.length() > 150)) {
            throw new PeticionInvalidaException("pie_demasiado_largo");
        }
    }

    public record Edicion(@Size(max = 200) String altEs, @Size(max = 200) String altCa,
                          @Size(max = 150) String pieEs, @Size(max = 150) String pieCa,
                          Boolean visible, Integer orden) { }
}
