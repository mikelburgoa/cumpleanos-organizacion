import { api } from './api'

export const obtenerFotos = () => api('/public/fotos')
export const obtenerOpiniones = () => api('/public/opiniones')
export const obtenerPrecios = () => api('/public/precios')
export const obtenerPreguntas = () => api('/public/preguntas')
export const comprobarInvitacion = (token) => api(`/public/opiniones/invitacion/${encodeURIComponent(token)}`)
export const enviarOpinion = (token, datos) =>
  api(`/public/opiniones/invitacion/${encodeURIComponent(token)}`, { method: 'POST', body: JSON.stringify(datos) })
