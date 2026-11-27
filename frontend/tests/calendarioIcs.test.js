import { describe, it, expect } from 'vitest'
import { generarIcs, enlaceGoogleCalendar } from '../src/services/calendarioIcs'

const fiesta = { id: 7, fecha: '2026-12-31', franja: 'TARDE', nombre: 'Laura', telefono: '600111222', email: null, idioma: 'es', mensaje: 'Cumple, 6 años; piratas', notas: null }

describe('exportar fiestas a calendario', () => {
  const ics = generarIcs([fiesta], new Date('2026-11-27T10:00:00Z'))

  it('es un iCalendar válido con un evento de día completo', () => {
    expect(ics.startsWith('BEGIN:VCALENDAR\r\n')).toBe(true)
    expect(ics).toContain('DTSTART;VALUE=DATE:20261231')
    expect(ics).toContain('DTEND;VALUE=DATE:20270101') // cambia de año bien
    expect(ics).toContain('UID:solicitud-7@festes-illes')
  })

  it('escapa comas, punto y coma y saltos de línea', () => {
    expect(ics).toContain('Cumple\\, 6 años\\; piratas')
    expect(ics).not.toMatch(/[^\r]\n/) // todas las líneas terminan en CRLF
  })

  it('el enlace de Google Calendar lleva el día y el título', () => {
    const url = new URL(enlaceGoogleCalendar(fiesta))
    expect(url.hostname).toBe('calendar.google.com')
    expect(url.searchParams.get('dates')).toBe('20261231/20270101')
    expect(url.searchParams.get('text')).toBe('Fiesta · Laura (tarde)')
  })
})
