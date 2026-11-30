// Prueba de carga con k6 (https://k6.io) contra PREPRODUCCIÓN.
// Simula familias entrando en la web: la portada pide sábados libres, precios, preguntas,
// opiniones y fotos, y luego miran el calendario de este mes y del siguiente.
// SOLO lecturas (GET): no crea solicitudes (gastaría los emails de Resend) ni toca el login.
//
// Ejecutar desde la raíz del repo:   k6 run pruebas-carga/carga.js
// Prueba fuerte:                     k6 run -e PERFIL=estres pruebas-carga/carga.js
// Otra URL (nunca producción):        k6 run -e BASE_URL=https://... pruebas-carga/carga.js

import http from 'k6/http'
import { check, sleep, group, fail } from 'k6'

const BASE = (__ENV.BASE_URL || 'https://festes-api-pre.onrender.com').replace(/\/$/, '')
const PRODUCCION = 'festes-api.onrender.com'

// Dos perfiles:  normal (por defecto) → hasta 100 usuarios
//                estres  (k6 run -e PERFIL=estres …) → hasta 300, para ver dónde empieza a romperse
const ESTRES = __ENV.PERFIL === 'estres'

export const options = {
  setupTimeout: '3m', // despertar Render puede tardar más de 1 minuto
  stages: ESTRES
    ? [
        { duration: '1m', target: 100 },
        { duration: '2m', target: 200 },
        { duration: '2m', target: 300 },  // pico fuerte
        { duration: '1m', target: 300 },
        { duration: '1m', target: 0 }
      ]
    : [ // subida gradual (≈ 8 minutos en total)
        { duration: '1m', target: 10 },   // calentamiento
        { duration: '2m', target: 50 },
        { duration: '2m', target: 100 },  // pico
        { duration: '2m', target: 100 },  // aguantar el pico
        { duration: '1m', target: 0 }     // bajada
      ],
  // Aprobado: menos de un 1 % de errores y el 95 % de respuestas en menos de 1,5 s.
  // Freno de seguridad: si fallan más del 10 % de las peticiones, la prueba se para sola
  // (ya sabemos dónde rompe y no tiene sentido seguir castigando el plan gratis).
  thresholds: {
    http_req_failed: ['rate<0.01', { threshold: 'rate<0.10', abortOnFail: true, delayAbortEval: '20s' }],
    http_req_duration: ['p(95)<1500'],
    checks: ['rate>0.99']
  }
}

function mes(desplazamiento) {
  const d = new Date()
  d.setUTCDate(1)
  d.setUTCMonth(d.getUTCMonth() + desplazamiento)
  return d.toISOString().slice(0, 7) // AAAA-MM
}

// Antes de empezar: no atacar producción y despertar el backend (Render gratis se duerme)
export function setup() {
  if (BASE.includes(PRODUCCION)) fail('Esta prueba no se lanza contra producción.')
  for (let i = 0; i < 12; i++) {
    const r = http.get(`${BASE}/api/health`, { timeout: '30s' })
    if (r.status === 200) return
    console.log(`Despertando el backend… intento ${i + 1}: estado ${r.status} ${String(r.body || r.error || '').slice(0, 120)}`)
    sleep(5)
  }
  fail('El backend de pre no responde: ábrelo en el navegador y vuelve a probar.')
}

const ok = (r) => r.status === 200

export default function () {
  group('portada', () => {
    const respuestas = http.batch([
      ['GET', `${BASE}/api/public/disponibilidad/sabados`, null, { tags: { name: 'sabados' } }],
      ['GET', `${BASE}/api/public/precios`, null, { tags: { name: 'precios' } }],
      ['GET', `${BASE}/api/public/preguntas`, null, { tags: { name: 'preguntas' } }],
      ['GET', `${BASE}/api/public/opiniones`, null, { tags: { name: 'opiniones' } }],
      ['GET', `${BASE}/api/public/fotos`, null, { tags: { name: 'fotos' } }]
    ])
    respuestas.forEach((r) => check(r, { 'portada 200': ok }))
  })
  sleep(1 + Math.random() * 3) // leyendo la portada

  group('calendario', () => {
    for (const m of [mes(0), mes(1)]) {
      const r = http.get(`${BASE}/api/public/disponibilidad?mes=${m}`, { tags: { name: 'disponibilidad' } })
      check(r, { 'calendario 200': ok })
      sleep(1 + Math.random() * 2) // pasa al mes siguiente
    }
  })
  sleep(2 + Math.random() * 3)
}
