import { reactive } from 'vue'
import { adminApi } from '../services/auth'

/** Números del menú lateral del panel (solicitudes nuevas y opiniones por revisar). */
export const contadores = reactive({ nuevas: 0, opiniones: 0 })

export async function refrescarContadores() {
  try {
    const [resumen, opiniones] = await Promise.all([adminApi('/solicitudes/resumen'), adminApi('/opiniones')])
    contadores.nuevas = resumen.NUEVA ?? 0
    contadores.opiniones = opiniones.filter((o) => o.estado === 'PENDIENTE').length
  } catch {
    // Si falla (sin conexión, sesión caducada), la pantalla ya muestra su propio aviso
  }
}
