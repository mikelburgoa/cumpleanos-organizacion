# Tareas

Lista viva. Marcar con `[x]` cuando esté hecho.

## Arquitectura (revisión del 2026-12-02)

- [ ] **Candidato 1: límite de peticiones por IP** (recomendado). Decidir la forma del módulo antes de tocar código.
- [ ] Revisar `FiltroLimiteSolicitudesTest`, `LimitadorPeticionesTest` e `IpClienteTest` para ver qué sobrevive a un cambio de interfaz.
- [ ] **Candidato 2: navegadores conocidos.** Confirmar con la autora que la diferencia de identidad (id aleatorio frente a User-Agent) es deliberada antes de unificarla. Quitar la dependencia `auth → opinion` (`TokenInvitacion.hash`).
- [ ] **Candidato 3: captura de errores de logs.** Solo si se toca el paquete `seguridad` por otra razón.
- [ ] Revisar `PresupuestoView.vue` (473 líneas, muy cambiada) y `AdminSolicitudesView.vue` (345 líneas). Aún no están analizados.

## Documentación

- [x] `CONTEXT.md`: contexto, términos, estructura y operación.
- [x] `TAREAS.md`: esta lista.
- [ ] Crear `GLOSSARY.md` y `docs/adr/` si se quiere registrar el vocabulario y las decisiones de arquitectura.

## Producto

- [ ] Sustituir los datos de contacto inventados por los reales antes de dar la web por lanzada en producción.
- [ ] Dominio propio (p. ej. administrador@festesilles.com): aplazado.
- [ ] Logo y marca "Festes Illes" ya elegidos; falta revisar que los textos legales usen los datos reales del titular.
