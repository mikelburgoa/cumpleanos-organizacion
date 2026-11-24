const CLAVE = 'fechaPendiente'

export function leerPendiente() {
  try { return localStorage.getItem(CLAVE) } catch { return null }
}

export function guardarPendiente(fecha) {
  try { localStorage.setItem(CLAVE, fecha) } catch { /* sin almacenamiento */ }
}
