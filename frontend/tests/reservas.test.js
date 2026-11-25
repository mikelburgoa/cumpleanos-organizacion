import { describe, it, expect, vi, beforeEach } from 'vitest'
import { enviarSolicitud } from '../src/services/reservas'

// Simulamos la API: guardamos lo que se enviaría al backend
let enviado
beforeEach(() => {
  enviado = null
  vi.stubGlobal('fetch', vi.fn(async (url, opciones) => {
    enviado = { url, ...opciones, cuerpo: JSON.parse(opciones.body) }
    return new Response(JSON.stringify({ estado: 'recibida' }), { status: 201 })
  }))
})

const formulario = (cambios = {}) => ({
  fecha: '2027-05-15', franja: 'tarde', descripcion: '  Cumple de 6 años  ', nombre: '  Laura  ',
  contacto: '600111222', privacidad: true, idioma: 'es', web: '', ...cambios
})

describe('enviarSolicitud', () => {
  it('traduce la franja al formato del backend', async () => {
    await enviarSolicitud(formulario({ franja: 'completo' }))
    expect(enviado.cuerpo.franja).toBe('DIA_COMPLETO')
  })

  it('si el contacto lleva @ lo manda como email', async () => {
    await enviarSolicitud(formulario({ contacto: ' laura@ejemplo.com ' }))
    expect(enviado.cuerpo).toMatchObject({ email: 'laura@ejemplo.com', telefono: null })
  })

  it('si no lleva @ lo manda como teléfono', async () => {
    await enviarSolicitud(formulario({ contacto: '600111222' }))
    expect(enviado.cuerpo).toMatchObject({ email: null, telefono: '600111222' })
  })

  it('quita los espacios sobrantes y envía al endpoint público', async () => {
    await enviarSolicitud(formulario())
    expect(enviado.url).toBe('/api/public/solicitudes')
    expect(enviado.method).toBe('POST')
    expect(enviado.cuerpo).toMatchObject({ nombre: 'Laura', mensaje: 'Cumple de 6 años', aceptaPrivacidad: true })
  })
})
