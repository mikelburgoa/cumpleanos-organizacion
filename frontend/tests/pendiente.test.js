import { describe, it, expect, vi, beforeEach } from 'vitest'
import { leerPendiente, guardarPendiente, olvidarPendiente } from '../src/services/pendiente'
import { consultarSolicitud } from '../src/services/reservas'

beforeEach(() => localStorage.clear())

describe('solicitud pendiente de esta familia', () => {
  it('guarda la fecha y el recibo y los vuelve a leer', () => {
    guardarPendiente('2027-05-15', 'abc')
    expect(leerPendiente()).toEqual({ fecha: '2027-05-15', recibo: 'abc' })
    olvidarPendiente()
    expect(leerPendiente()).toBeNull()
  })

  it('descarta el formato antiguo sin recibo, que no se puede comprobar', () => {
    localStorage.setItem('fechaPendiente', '2027-05-15')
    expect(leerPendiente()).toBeNull()
    expect(localStorage.getItem('fechaPendiente')).toBeNull()
  })

  it('pregunta al servidor por POST, sin poner el recibo en la URL', async () => {
    const fetch = vi.fn(async () => new Response(JSON.stringify({ activa: false }), { status: 200 }))
    vi.stubGlobal('fetch', fetch)
    expect(await consultarSolicitud('secreto')).toBe(false)
    const [url, opciones] = fetch.mock.calls[0]
    expect(url).toBe('/api/public/solicitudes/estado')
    expect(url).not.toContain('secreto')
    expect(opciones.method).toBe('POST')
    expect(JSON.parse(opciones.body)).toEqual({ recibo: 'secreto' })
  })
})
