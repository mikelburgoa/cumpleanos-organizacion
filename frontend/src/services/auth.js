import { api, ApiError } from './api'

// El token se guarda en sessionStorage: sobrevive a recargar la página pero se borra
// al cerrar la pestaña. Es un equilibrio razonable para un panel de una sola persona;
// la clave es que la web no tenga fallos XSS (Vue escapa todo el texto por defecto).
const CLAVE = 'sesionAdmin'

function leer() {
  try { return JSON.parse(sessionStorage.getItem(CLAVE)) } catch { return null }
}

export function sesionActual() {
  const s = leer()
  if (!s || !s.token || new Date(s.expiraEn) <= new Date()) return null
  return s
}

/**
 * Identificador aleatorio de este navegador (no dice nada de ti). El servidor guarda su hash y,
 * si alguien entra desde un navegador que no lo tiene, te avisa por email.
 */
function idDispositivo() {
  try {
    let id = localStorage.getItem('dispositivoPanel')
    if (!id) { id = crypto.randomUUID(); localStorage.setItem('dispositivoPanel', id) }
    return id
  } catch {
    return null // modo privado o almacenamiento bloqueado: el servidor usará el navegador como pista
  }
}

export async function iniciarSesion(email, password) {
  const sesion = await api('/auth/login', { method: 'POST', body: JSON.stringify({ email, password, dispositivo: idDispositivo() }) })
  sessionStorage.setItem(CLAVE, JSON.stringify(sesion))
  return sesion
}

/** Cambia la contraseña y guarda la sesión nueva que devuelve el servidor (las anteriores dejan de valer). */
export async function cambiarPassword(actual, nueva) {
  const sesion = await adminApi('/cuenta/password', { method: 'POST', body: JSON.stringify({ actual, nueva }) })
  sessionStorage.setItem(CLAVE, JSON.stringify(sesion))
  return sesion
}

/** "¿Has olvidado la contraseña?": la respuesta es la misma exista o no el email. */
export function solicitarRecuperacion(email) {
  return api('/auth/recuperar', { method: 'POST', body: JSON.stringify({ email }) })
}

/** Cambia la contraseña con el enlace recibido por email (no inicia sesión). */
export function restablecerPassword(token, nueva) {
  return api('/auth/restablecer', { method: 'POST', body: JSON.stringify({ token, nueva }) })
}

export function cerrarSesion() {
  try { sessionStorage.removeItem(CLAVE) } catch { /* nada */ }
}

/** Llamada a la API de administración con el token. Si caduca (401), se cierra la sesión. */
export async function adminApi(path, options = {}) {
  const s = sesionActual()
  if (!s) throw new ApiError(401, null)
  try {
    return await api(`/admin${path}`, {
      ...options,
      headers: { Authorization: `Bearer ${s.token}`, ...options.headers }
    })
  } catch (e) {
    if (e.status === 401) cerrarSesion()
    throw e
  }
}
