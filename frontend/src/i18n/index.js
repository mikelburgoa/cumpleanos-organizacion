import { createI18n } from 'vue-i18n'
import es from './locales/es.json'
import ca from './locales/ca.json'
import { IDIOMAS, idiomaDeRuta } from '../router/paginas'

export { IDIOMAS }
const CLAVE = 'idioma'

/** Lo que eligió el visitante con el selector; si no, el idioma del dispositivo. */
export function idiomaPreferido() {
  try {
    const guardado = localStorage.getItem(CLAVE)
    if (IDIOMAS.includes(guardado)) return guardado
  } catch { /* navegación privada o almacenamiento bloqueado */ }
  const delNavegador = (navigator.languages?.[0] || navigator.language || 'es').toLowerCase()
  return delNavegador.startsWith('ca') ? 'ca' : 'es'
}

// Al arrancar: si la URL es de una página pública con idioma, manda la URL
function idiomaInicial() {
  const path = window.location.pathname
  const esPrivada = path.startsWith('/admin') || path.startsWith('/opinion/')
  return esPrivada ? idiomaPreferido() : idiomaDeRuta(path)
}

const i18n = createI18n({
  legacy: false,
  locale: idiomaInicial(),
  fallbackLocale: 'es',
  messages: { es, ca }
})

/** Cambia el idioma de la interfaz sin guardarlo como preferencia (lo usa el router). */
export function aplicarIdioma(idioma) {
  if (!IDIOMAS.includes(idioma)) return
  i18n.global.locale.value = idioma
  document.documentElement.lang = idioma
}

/** Cambio elegido por el visitante con el selector: se recuerda para próximas visitas. */
export function cambiarIdioma(idioma) {
  if (!IDIOMAS.includes(idioma)) return
  aplicarIdioma(idioma)
  try { localStorage.setItem(CLAVE, idioma) } catch { /* sin almacenamiento */ }
}

document.documentElement.lang = i18n.global.locale.value
export default i18n
