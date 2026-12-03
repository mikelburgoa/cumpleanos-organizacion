import { sesionActual } from './auth'

const BASE = import.meta.env.VITE_API_URL ?? ''

/**
 * Trocea el texto recibido por la conexión en directo (formato Server-Sent Events) en eventos
 * { tipo, datos }. Devuelve los eventos completos y el trozo que aún no ha terminado de llegar.
 * Los comentarios (líneas que empiezan por ":", como el latido) se ignoran.
 */
export function trocearEventos(texto) {
  const bloques = texto.split(/\r?\n\r?\n/)
  const resto = bloques.pop()
  const eventos = []
  for (const bloque of bloques) {
    let tipo = null
    const datos = []
    for (const linea of bloque.split(/\r?\n/)) {
      if (linea.startsWith('event:')) tipo = linea.slice(6).trim()
      else if (linea.startsWith('data:')) datos.push(linea.slice(5).replace(/^ /, ''))
    }
    if (tipo || datos.length) eventos.push({ tipo: tipo ?? 'message', datos: datos.join('\n') })
  }
  return { eventos, resto }
}

/**
 * Escucha los avisos en directo del panel. Usa fetch (y no EventSource) porque hace falta enviar
 * el token en la cabecera Authorization: en la URL quedaría en los logs.
 * Si la conexión se corta, reconecta sola esperando cada vez más (5 s, 10 s… hasta 1 min).
 * Sin sesión o con el token rechazado (401), deja de intentarlo.
 * Devuelve una función para cerrar la conexión.
 */
export function escucharPanel(alEvento, { espera = 5000, esperaMaxima = 60000 } = {}) {
  let parado = false
  let controlador = null
  let temporizador = null
  let pausa = espera

  async function conectar() {
    const sesion = sesionActual()
    if (parado || !sesion) return
    controlador = new AbortController()
    try {
      const res = await fetch(`${BASE}/api/admin/eventos`, {
        headers: { Authorization: `Bearer ${sesion.token}`, Accept: 'text/event-stream' },
        signal: controlador.signal
      })
      if (res.status === 401 || res.status === 403) return
      if (!res.ok || !res.body) throw new Error(`HTTP ${res.status}`)
      pausa = espera
      const lector = res.body.pipeThrough(new TextDecoderStream()).getReader()
      let pendiente = ''
      for (;;) {
        const { value, done } = await lector.read()
        if (done) break
        const { eventos, resto } = trocearEventos(pendiente + value)
        pendiente = resto
        eventos.forEach(alEvento)
      }
    } catch {
      // Sin conexión, servidor reiniciándose o cerrada por nosotros: se decide abajo
    }
    if (parado) return
    temporizador = setTimeout(conectar, pausa)
    pausa = Math.min(pausa * 2, esperaMaxima)
  }

  conectar()
  return () => {
    parado = true
    clearTimeout(temporizador)
    controlador?.abort()
  }
}
