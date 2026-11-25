import { describe, it, expect, vi } from 'vitest'
import { api, ApiError } from '../src/services/api'

describe('api', () => {
  it('devuelve el JSON si todo va bien', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => new Response('{"ok":true}', { status: 200 })))
    await expect(api('/public/fotos')).resolves.toEqual({ ok: true })
  })

  it('lanza ApiError con el estado y el código de error del backend', async () => {
    vi.stubGlobal('fetch', vi.fn(async () => new Response('{"error":"dia_ocupado"}', { status: 409 })))
    const error = await api('/public/solicitudes').catch((e) => e)
    expect(error).toBeInstanceOf(ApiError)
    expect(error.status).toBe(409)
    expect(error.datos).toEqual({ error: 'dia_ocupado' })
  })

  it('con JSON pone Content-Type; con archivos (FormData) deja que lo ponga el navegador', async () => {
    const llamadas = []
    vi.stubGlobal('fetch', vi.fn(async (url, o) => { llamadas.push(o); return new Response('{}', { status: 200 }) }))
    await api('/x', { method: 'POST', body: '{}' })
    await api('/x', { method: 'POST', body: new FormData() })
    expect(llamadas[0].headers['Content-Type']).toBe('application/json')
    expect(llamadas[1].headers['Content-Type']).toBeUndefined()
  })
})
