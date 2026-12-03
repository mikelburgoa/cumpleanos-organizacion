/**
 * La solicitud que esta familia envió desde este navegador: la fecha y el recibo secreto que dio el
 * servidor. Con el recibo se pregunta si sigue en pie (ver consultarSolicitud), así que el día solo se
 * marca como «pendiente» mientras la organizadora no la descarte ni la elimine.
 */
const CLAVE = 'solicitudPendiente'
const ANTIGUA = 'fechaPendiente' // formato anterior, sin recibo: no se puede comprobar y se descarta

export function leerPendiente() {
  try {
    localStorage.removeItem(ANTIGUA)
    const p = JSON.parse(localStorage.getItem(CLAVE))
    return p && p.fecha && p.recibo ? p : null
  } catch {
    return null
  }
}

export function guardarPendiente(fecha, recibo) {
  try { localStorage.setItem(CLAVE, JSON.stringify({ fecha, recibo })) } catch { /* sin almacenamiento */ }
}

export function olvidarPendiente() {
  try { localStorage.removeItem(CLAVE) } catch { /* sin almacenamiento */ }
}
