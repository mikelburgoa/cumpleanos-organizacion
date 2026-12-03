import { reactive, ref } from 'vue'
import { adminApi } from '../services/auth'
import { escucharPanel } from '../services/eventosPanel'

/** Números del menú lateral del panel (solicitudes nuevas y opiniones por revisar). */
export const contadores = reactive({ nuevas: 0, opiniones: 0 })

/** Sube en 1 cada vez que llega una solicitud en directo: las pantallas lo vigilan para recargar. */
export const solicitudesEnDirecto = ref(0)

export async function refrescarContadores() {
  try {
    const [resumen, opiniones] = await Promise.all([adminApi('/solicitudes/resumen'), adminApi('/opiniones')])
    contadores.nuevas = resumen.NUEVA ?? 0
    contadores.opiniones = opiniones.filter((o) => o.estado === 'PENDIENTE').length
  } catch {
    // Si falla (sin conexión, sesión caducada), la pantalla ya muestra su propio aviso
  }
}

let parar = null
let usos = 0
let cierrePendiente = null

/** Abre la conexión en directo (una sola, aunque se llame varias veces) mientras haya alguna pantalla del panel abierta. */
export function activarTiempoReal() {
  usos++
  clearTimeout(cierrePendiente)
  if (parar) return
  parar = escucharPanel((evento) => {
    if (evento.tipo === 'solicitud') {
      solicitudesEnDirecto.value++
      refrescarContadores()
    }
  })
}

/**
 * Al cambiar de pantalla, el marco del panel se desmonta y se vuelve a montar enseguida:
 * se espera un momento antes de cerrar para no reconectar en cada navegación.
 */
export function desactivarTiempoReal() {
  usos = Math.max(usos - 1, 0)
  if (usos > 0) return
  clearTimeout(cierrePendiente)
  cierrePendiente = setTimeout(() => {
    if (usos === 0 && parar) {
      parar()
      parar = null
    }
  }, 3000)
}
