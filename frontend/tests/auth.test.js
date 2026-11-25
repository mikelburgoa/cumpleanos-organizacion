import { describe, it, expect, vi, beforeEach } from 'vitest'
import { sesionActual, adminApi, cerrarSesion } from '../src/services/auth'

const guardar = (expiraEn) =>
  sessionStorage.setItem('sesionAdmin', JSON.stringify({ token: 'abc', expiraEn, nombre: 'Marta' }))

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
    expect(sesionActual()?.nombre).toBe('Marta')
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
