import { watch } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { URL_SITIO } from '../data/sitio'
import { PAGINAS, IDIOMAS, IDIOMA_POR_DEFECTO } from '../router/paginas'

const MARCA = 'data-seo' // marca las etiquetas que crea este archivo, para poder quitarlas

function crear(tag, atributos) {
  const el = document.createElement(tag)
  Object.assign(el, atributos)
  el.setAttribute(MARCA, '')
  document.head.appendChild(el)
}

/**
 * Por página e idioma:
 * - descripción (el texto bajo el título en Google),
 * - URL canónica (la "oficial" de esa página),
 * - hreflang: le dice a Google que /presupuesto y /ca/pressupost son la misma página traducida.
 * Google ejecuta JavaScript y las lee. Las páginas privadas y la 404 no llevan canónica ni hreflang.
 */
export function useSeo() {
  const route = useRoute()
  const { t, locale } = useI18n()

  watch([() => route.path, locale], () => {
    document.head.querySelectorAll(`[${MARCA}]`).forEach((el) => el.remove())

    let descripcion = document.head.querySelector('meta[name="description"]')
    if (!descripcion) { descripcion = document.createElement('meta'); descripcion.name = 'description'; document.head.appendChild(descripcion) }
    if (route.meta.seo) descripcion.content = t(`seo.${route.meta.seo}`)

    const rutas = PAGINAS[route.meta.pagina]
    if (!rutas) return
    crear('link', { rel: 'canonical', href: URL_SITIO + rutas[route.meta.idioma] })
    for (const idioma of IDIOMAS) crear('link', { rel: 'alternate', hreflang: idioma, href: URL_SITIO + rutas[idioma] })
    crear('link', { rel: 'alternate', hreflang: 'x-default', href: URL_SITIO + rutas[IDIOMA_POR_DEFECTO] })
  }, { immediate: true })
}
