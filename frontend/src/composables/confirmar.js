import { reactive } from 'vue'

/**
 * Diálogo de confirmación propio (sustituye a window.confirm).
 *   if (!(await confirmar({ titulo: '¿Eliminar…?', mensaje: '…', aceptar: 'Eliminar' }))) return
 * Lo pinta <DialogoConfirmar>, montado una sola vez en App.vue.
 */
export const estadoDialogo = reactive({ abierto: false, titulo: '', mensaje: '', aceptar: 'Aceptar', cancelar: 'Cancelar', peligro: true })
let resolver = null

export function confirmar({ titulo, mensaje = '', aceptar = 'Eliminar', cancelar = 'Cancelar', peligro = true }) {
  resolver?.(false) // si había otro abierto, cuenta como cancelado
  Object.assign(estadoDialogo, { abierto: true, titulo, mensaje, aceptar, cancelar, peligro })
  const { promise, resolve } = Promise.withResolvers()
  resolver = resolve
  return promise
}

export function responder(valor) {
  estadoDialogo.abierto = false
  const r = resolver
  resolver = null
  r?.(valor)
}
