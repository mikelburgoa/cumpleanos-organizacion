// Utilidades compartidas por las pantallas del panel.
import { ref } from 'vue'
import { useRouter } from 'vue-router'

export const dosCifras = (n) => String(n).padStart(2, '0')
export const isoDe = (d) => `${d.getFullYear()}-${dosCifras(d.getMonth() + 1)}-${dosCifras(d.getDate())}`
export const deIso = (iso) => { const [a, m, d] = iso.split('-').map(Number); return new Date(a, m - 1, d, 12) }
export const hoyIso = () => isoDe(new Date())
const mayuscula = (t) => t.charAt(0).toUpperCase() + t.slice(1)

export const fechaLarga = (iso) =>
  mayuscula(new Intl.DateTimeFormat('es-ES', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' }).format(deIso(iso)).replace(',', ''))
export const fechaSinAnio = (iso) =>
  mayuscula(new Intl.DateTimeFormat('es-ES', { weekday: 'long', day: 'numeric', month: 'long' }).format(deIso(iso)).replace(',', ''))
/** { dia: '5', mes: 'DIC' } para los bloques de fecha */
export const fechaBloque = (iso) => {
  const d = deIso(iso)
  return { dia: String(d.getDate()), mes: new Intl.DateTimeFormat('es-ES', { month: 'short' }).format(d).replace('.', '').toUpperCase() }
}
export const haceCuanto = (instante) => {
  const min = Math.round((Date.now() - new Date(instante)) / 60000)
  if (min < 60) return `hace ${Math.max(min, 1)} min`
  const h = Math.round(min / 60)
  if (h < 48) return `hace ${h} h`
  return `hace ${Math.round(h / 24)} días`
}
export const diasDesde = (iso) => Math.round((deIso(hoyIso()) - deIso(iso)) / 86400000)

export const FRANJAS = { MANANA: 'Mañana', TARDE: 'Tarde', DIA_COMPLETO: 'Día completo' }
export const ESTADOS = {
  NUEVA: { plural: 'Nuevas', singular: 'Nueva' },
  CONTACTADA: { plural: 'Contactadas', singular: 'Contactada' },
  CONFIRMADA: { plural: 'Confirmadas', singular: 'Confirmada' },
  REALIZADA: { plural: 'Realizadas', singular: 'Realizada' },
  DESCARTADA: { plural: 'Descartadas', singular: 'Descartada' }
}
export const ORDEN_ESTADOS = Object.keys(ESTADOS)

/** Enlace de WhatsApp a partir del teléfono (si son 9 cifras, se asume España). */
export function enlaceWhatsapp(telefono, texto) {
  let cifras = telefono.replace(/\D/g, '')
  if (cifras.length === 9) cifras = `34${cifras}`
  return `https://wa.me/${cifras}?text=${encodeURIComponent(texto)}`
}

/** Avisos de la pantalla (éxito o error) y manejo común de errores de la API. */
export function useAvisos(rutaVolver) {
  const router = useRouter()
  const aviso = ref('')
  const avisoError = ref(false)
  function mostrar(texto, esError = false) { aviso.value = texto; avisoError.value = esError }
  async function manejar(e, porDefecto, codigos = {}) {
    if (e.status === 401) { router.replace({ path: '/admin/login', query: { volver: rutaVolver } }); return }
    if (e.status === undefined) { mostrar('No se ha podido conectar con el servidor. Inténtalo de nuevo.', true); return }
    mostrar(codigos[e.datos?.error] ?? porDefecto, true)
  }
  return { aviso, avisoError, mostrar, manejar }
}
