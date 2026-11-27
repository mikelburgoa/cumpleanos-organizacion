// Exportar fiestas a calendarios (Google Calendar, el del móvil, Outlook…).
// Las fiestas van como eventos de día completo: la hora exacta se acuerda con cada familia.

const FRANJAS = { MANANA: 'mañana', TARDE: 'tarde', DIA_COMPLETO: 'día completo' }
const compacta = (iso) => iso.replaceAll('-', '')
const diaSiguiente = (iso) => {
  const [a, m, d] = iso.split('-').map(Number)
  const f = new Date(Date.UTC(a, m - 1, d + 1))
  return f.toISOString().slice(0, 10)
}

export const tituloFiesta = (s) => `Fiesta · ${s.nombre} (${FRANJAS[s.franja] ?? s.franja})`

export function detalleFiesta(s) {
  return [
    s.telefono && `Teléfono: ${s.telefono}`,
    s.email && `Email: ${s.email}`,
    s.idioma === 'ca' ? 'Idioma: català' : null,
    s.mensaje && `\nMensaje:\n${s.mensaje}`,
    s.notas && `\nNotas:\n${s.notas}`
  ].filter(Boolean).join('\n')
}

/** Texto seguro para iCalendar: escapa \ ; , y los saltos de línea. */
const escapar = (t) => String(t ?? '').replace(/\\/g, '\\\\').replace(/;/g, '\\;').replace(/,/g, '\\,').replace(/\r?\n/g, '\\n')

/** Las líneas de más de 75 caracteres se parten (continúan con un espacio), como pide el estándar. */
function plegar(linea) {
  const trozos = []
  let resto = linea
  while (resto.length > 74) { trozos.push(resto.slice(0, 74)); resto = ' ' + resto.slice(74) }
  trozos.push(resto)
  return trozos.join('\r\n')
}

export function generarIcs(solicitudes, ahora = new Date()) {
  const sello = ahora.toISOString().replace(/[-:]/g, '').replace(/\.\d{3}/, '')
  const eventos = solicitudes.map((s) => [
    'BEGIN:VEVENT',
    `UID:solicitud-${s.id}@festes-illes`,
    `DTSTAMP:${sello}`,
    `DTSTART;VALUE=DATE:${compacta(s.fecha)}`,
    `DTEND;VALUE=DATE:${compacta(diaSiguiente(s.fecha))}`,
    `SUMMARY:${escapar(tituloFiesta(s))}`,
    `DESCRIPTION:${escapar(detalleFiesta(s))}`,
    'END:VEVENT'
  ])
  return [
    'BEGIN:VCALENDAR', 'VERSION:2.0', 'PRODID:-//Festes Illes//Panel//ES', 'CALSCALE:GREGORIAN', 'X-WR-CALNAME:Festes Illes',
    ...eventos.flat(), 'END:VCALENDAR'
  ].map(plegar).join('\r\n') + '\r\n'
}

export function descargarIcs(solicitudes, nombre = 'festes-illes-fiestas.ics') {
  const url = URL.createObjectURL(new Blob([generarIcs(solicitudes)], { type: 'text/calendar;charset=utf-8' }))
  const a = document.createElement('a')
  a.href = url
  a.download = nombre
  a.click()
  setTimeout(() => URL.revokeObjectURL(url), 1000)
}

/** Enlace que abre Google Calendar con el evento ya rellenado (no se guarda hasta que pulsas Guardar). */
export function enlaceGoogleCalendar(s) {
  const p = new URLSearchParams({
    action: 'TEMPLATE',
    text: tituloFiesta(s),
    dates: `${compacta(s.fecha)}/${compacta(diaSiguiente(s.fecha))}`,
    details: detalleFiesta(s)
  })
  return `https://calendar.google.com/calendar/render?${p}`
}
