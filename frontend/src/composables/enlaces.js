import { useI18n } from 'vue-i18n'
import { rutaDe, anclaDe } from '../router/paginas'

/**
 * Enlaces en el idioma actual:
 *   enlace('presupuesto')         -> /presupuesto o /ca/pressupost
 *   enlace('portada', 'queHago')  -> /#que-hago  o /ca#que-faig
 *   ancla('contacto')             -> 'contacto'  o 'contacte' (para el id de la sección)
 */
export function useEnlaces() {
  const { locale } = useI18n()
  const ancla = (clave) => anclaDe(clave, locale.value)
  return {
    enlace: (pagina, claveAncla = '') => rutaDe(pagina, locale.value, claveAncla ? `#${ancla(claveAncla)}` : ''),
    ancla
  }
}
