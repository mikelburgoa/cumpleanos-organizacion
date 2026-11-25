import { watch } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { URL_SITIO } from '../data/sitio'

function etiqueta(selector, crear) {
  let el = document.head.querySelector(selector)
  if (!el) { el = crear(); document.head.appendChild(el) }
  return el
}

/**
 * Descripción y URL canónica de cada página, en el idioma activo. Google ejecuta JavaScript y
 * las lee; WhatsApp y compañía no, por eso index.html lleva además unas genéricas.
 * Las páginas sin meta.seo (panel, opiniones) no tienen canónica: no deben indexarse.
 */
export function useSeo() {
  const route = useRoute()
  const { t, locale } = useI18n()

  watch([() => route.path, locale], () => {
    const clave = route.meta.seo
    const descripcion = etiqueta('meta[name="description"]', () => Object.assign(document.createElement('meta'), { name: 'description' }))
    const canonica = document.head.querySelector('link[rel="canonical"]')
    if (!clave) { canonica?.remove(); return }
    descripcion.content = t(`seo.${clave}`)
    const url = URL_SITIO + (route.path === '/' ? '/' : route.path)
    etiqueta('link[rel="canonical"]', () => Object.assign(document.createElement('link'), { rel: 'canonical' })).href = url
  }, { immediate: true })
}
