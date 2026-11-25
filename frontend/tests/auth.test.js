import { describe, it, expect, vi, beforeEach } from 'vitest'
import { sesionActual, adminApi, cerrarSesion, solicitarRecuperacion, restablecerPassword } from '../src/services/auth'

const guardar = (expiraEn) =>
  sessionStorage.setItem('sesionAdmin', JSON.stringify({ token: 'abc', expiraEn, nombre: 'Mikel' }))

beforeEach(() => cerrarSesion())

describe('sesión del panel', () => {
  it('sin sesión guardada no hay sesión', () => {
    expect(sesionActual()).toBeNull()
  })

  it('una sesión caducada no vale', () => {
    guardar(new Date(Date.now() - 1000).toISOString())
    expect(sesionActual()).toBeNull()
  })

  it('una sesión vigente sí vale', () => {
    guardar(new Date(Date.now() + 3600_000).toISOString())
    expect(sesionActual()?.nombre).toBe('Mikel')
  })

  it('las llamadas del panel llevan el token', async () => {
    guardar(new Date(Date.now() + 3600_000).toISOString())
    const fetch = vi.fn(async () => new Response('[]', { status: 200 }))
    vi.stubGlobal('fetch', fetch)
    await adminApi('/solicitudes')
    expect(fetch.mock.calls[0][0]).toBe('/api/admin/solicitudes')
    expect(fetch.mock.calls[0][1].headers.Authorization).toBe('Bearer abc')
  })

  it('si el servidor responde 401 (token caducado o revocado) se cierra la sesión', async () => {
    guardar(new Date(Date.now() + 3600_000).toISOString())
    vi.stubGlobal('fetch', vi.fn(async () => new Response('', { status: 401 })))
    await expect(adminApi('/solicitudes')).rejects.toMatchObject({ status: 401 })
    expect(sesionActual()).toBeNull()
  })
})

describe('recuperar la contraseña', () => {
  it('pide el enlace sin necesitar sesión', async () => {
    const fetch = vi.fn(async () => new Response('{"estado":"enviado_si_existe"}', { status: 202 }))
    vi.stubGlobal('fetch', fetch)
    await solicitarRecuperacion('mikel@ejemplo.com')
    expect(fetch.mock.calls[0][0]).toBe('/api/auth/recuperar')
    expect(fetch.mock.calls[0][1].headers.Authorization).toBeUndefined()
    expect(JSON.parse(fetch.mock.calls[0][1].body)).toEqual({ email: 'mikel@ejemplo.com' })
  })

  it('un enlace caducado llega como error con su código', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => new Response('{"error":"enlace_caducado"}', { status: 400 })))
    await expect(restablecerPassword('x'.repeat(43), 'una contraseña larga')).rejects.toMatchObject({ status: 400, datos: { error: 'enlace_caducado' } })
  })
})
