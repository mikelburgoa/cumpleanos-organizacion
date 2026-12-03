import { api } from './api'

/** Días ocupados de un mes ('2026-12') y la fecha de hoy según el servidor. */
export function obtenerDisponibilidad(mes) {
  return api(`/public/disponibilidad?mes=${encodeURIComponent(mes)}`)
}

const FRANJAS = { manana: 'MANANA', tarde: 'TARDE', completo: 'DIA_COMPLETO' }

/** Traduce el formulario al formato que espera el backend. */
export function enviarSolicitud({ fecha, franja, descripcion, nombre, contacto, privacidad, idioma, web, ninos = null, servicios = [] }) {
  const c = contacto.trim()
  const esEmail = c.includes('@')
  return api('/public/solicitudes', {
    method: 'POST',
    body: JSON.stringify({
      fecha,
      franja: FRANJAS[franja],
      mensaje: descripcion.trim(),
      nombre: nombre.trim(),
      email: esEmail ? c : null,
      telefono: esEmail ? null : c,
      aceptaPrivacidad: privacidad,
      idioma,
      web,
      // Presupuesto aproximado: el servidor recalcula el precio con sus tarifas
      ninos: ninos || null,
      servicios
    })
  })
}

/** ¿Sigue en pie la solicitud de este recibo? Por POST: el recibo no va en la URL. */
export async function consultarSolicitud(recibo) {
  const { activa } = await api('/public/solicitudes/estado', { method: 'POST', body: JSON.stringify({ recibo }) })
  return activa === true
}

/** Campo del backend -> campo del formulario, para colocar cada error en su sitio. */
export const CAMPO_FORMULARIO = {
  fecha: 'fecha',
  franja: 'franja',
  mensaje: 'descripcion',
  nombre: 'nombre',
  email: 'contacto',
  telefono: 'contacto',
  contacto: 'contacto',
  aceptaPrivacidad: 'privacidad'
}
