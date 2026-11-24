// En local: '' -> las peticiones van a /api y Vite las pasa a localhost:8080
// En producción: VITE_API_URL apunta al backend en Render
const BASE = import.meta.env.VITE_API_URL ?? ''

export async function api(path, options = {}) {
  const res = await fetch(`${BASE}/api${path}`, {
    headers: { 'Content-Type': 'application/json', ...options.headers },
    ...options
  })
  if (!res.ok) throw new Error(`Error ${res.status}`)
  return res.status === 204 ? null : res.json()
}
