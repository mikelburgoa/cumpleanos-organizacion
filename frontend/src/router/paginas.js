/**
 * Páginas públicas y su dirección en cada idioma. El idioma lo decide la URL:
 * castellano sin prefijo y catalán bajo /ca, con las palabras traducidas.
 * Así Google indexa las dos versiones por separado.
 */
export const IDIOMAS = ['es', 'ca']
export const IDIOMA_POR_DEFECTO = 'es'

export const PAGINAS = {
  portada: { es: '/', ca: '/ca' },
  presupuesto: { es: '/presupuesto', ca: '/ca/pressupost' },
  privacidad: { es: '/privacidad', ca: '/ca/privadesa' },
  avisoLegal: { es: '/aviso-legal', ca: '/ca/avis-legal' }
}

/** Secciones de la portada: el ancla de la URL también se traduce (#que-hago / #que-faig). */
export const ANCLAS = {
  inicio: { es: 'inicio', ca: 'inici' },
  queHago: { es: 'que-hago', ca: 'que-faig' },
  sobreMi: { es: 'sobre-mi', ca: 'sobre-mi' },
  tuFiesta: { es: 'tu-fiesta', ca: 'la-teva-festa' },
  opiniones: { es: 'opiniones', ca: 'opinions' },
  preguntas: { es: 'preguntas', ca: 'preguntes' },
  contacto: { es: 'contacto', ca: 'contacte' }
}

/** id de una sección en un idioma: anclaDe('queHago', 'ca') -> 'que-faig'. */
export function anclaDe(clave, idioma) {
  const ancla = ANCLAS[clave]
  if (!ancla) throw new Error(`Ancla desconocida: ${clave}`)
  return ancla[idioma] ?? ancla[IDIOMA_POR_DEFECTO]
}

/** Traduce un hash de la URL al otro idioma ('#que-hago' -> '#que-faig'); si no es una sección conocida, lo deja igual. */
export function traducirHash(hash, idioma) {
  if (!hash) return ''
  const id = hash.replace(/^#/, '')
  const clave = Object.keys(ANCLAS).find((k) => Object.values(ANCLAS[k]).includes(id))
  return clave ? `#${anclaDe(clave, idioma)}` : hash
}

/** Dirección de una página en un idioma, opcionalmente con ancla (#contacto). */
export function rutaDe(pagina, idioma, hash = '') {
  const rutas = PAGINAS[pagina]
  if (!rutas) throw new Error(`Página desconocida: ${pagina}`)
  const path = rutas[idioma] ?? rutas[IDIOMA_POR_DEFECTO]
  return hash ? { path, hash } : { path }
}

/** Idioma de una dirección: /ca y /ca/... son catalán; el resto, castellano. */
export function idiomaDeRuta(path) {
  return path === '/ca' || path.startsWith('/ca/') ? 'ca' : 'es'
}
