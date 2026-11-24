// En local: '' -> las peticiones van a /api y Vite las pasa a localhost:8080
// En producción: VITE_API_URL apunta al backend en Render
const BASE = import.meta.env.VITE_API_URL ?? ''

export class ApiError extends Error {
  constructor(status, datos) {
    super(`Error ${status}`)
    this.status = status
    this.datos = datos
  }
}

export async function api(path, options = {}) {
  const res = await fetch(`${BASE}/api${path}`, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...options.headers }
  })
  let datos = null
  if (res.status !== 204) {
    try { datos = await res.json() } catch { datos = null }
  }
  if (!res.ok) throw new ApiError(res.status, datos)
  return datos
}
