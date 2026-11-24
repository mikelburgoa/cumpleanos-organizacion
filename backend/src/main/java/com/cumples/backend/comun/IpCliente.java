package com.cumples.backend.comun;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Averigua la IP real del visitante para el límite antispam.
 *
 * <p>En Render las peticiones llegan a través de Cloudflare y del proxy de Render, así que
 * getRemoteAddr() es la IP del proxy (todos los visitantes parecerían el mismo). La cabecera
 * X-Forwarded-For NO sirve: Render no la limpia, solo añade, así que un atacante podría
 * inventarse una IP distinta en cada petición y saltarse el límite.
 *
 * <p>Cloudflare pone siempre la cabecera True-Client-IP con la IP que él ve y sobrescribe la
 * que mande el cliente, así que esa sí es fiable. Se configura con CABECERA_IP_CLIENTE; en
 * local se deja vacía y se usa la IP de la conexión.
 */
@Component
public class IpCliente {

    private final String cabecera;

    public IpCliente(@Value("${app.proxy.cabecera-ip-cliente:}") String cabecera) {
        this.cabecera = cabecera == null || cabecera.isBlank() ? null : cabecera.strip();
    }

    public String de(HttpServletRequest req) {
        if (cabecera != null) {
            String valor = req.getHeader(cabecera);
            if (valor != null && !valor.isBlank()) return valor.strip();
        }
        return req.getRemoteAddr();
    }
}
