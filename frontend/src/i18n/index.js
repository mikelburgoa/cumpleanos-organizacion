import { createI18n } from 'vue-i18n'
import es from './locales/es.json'
import ca from './locales/ca.json'

export const IDIOMAS = ['es', 'ca']
const CLAVE = 'idioma'

// 1º lo que eligió el visitante, 2º el idioma del dispositivo, 3º castellano
function idiomaInicial() {
  try {
    const guardado = localStorage.getItem(CLAVE)
    if (IDIOMAS.includes(guardado)) return guardado
  } catch { /* navegación privada o almacenamiento bloqueado */ }
  const delNavegador = (navigator.languages?.[0] || navigator.language || 'es').toLowerCase()
  return delNavegador.startsWith('ca') ? 'ca' : 'es'
}

const i18n = createI18n({
  legacy: false,
  locale: idiomaInicial(),
  fallbackLocale: 'es',
  messages: { es, ca }
})

export function cambiarIdioma(idioma) {
  if (!IDIOMAS.includes(idioma)) return
  i18n.global.locale.value = idioma
  document.documentElement.lang = idioma
  try { localStorage.setItem(CLAVE, idioma) } catch { /* sin almacenamiento */ }
}

document.documentElement.lang = i18n.global.locale.value
export default i18n
