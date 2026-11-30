import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import { sesionActual } from '../services/auth'
import i18n, { aplicarIdioma, idiomaPreferido } from '../i18n'
import { PAGINAS, IDIOMAS, rutaDe, traducirHash } from './paginas'

// Carga diferida: el código de estas páginas solo se descarga al visitarlas
const COMPONENTES = {
  portada: HomeView,
  presupuesto: () => import('../views/PresupuestoView.vue'),
  privacidad: () => import('../views/TextoLegalView.vue'),
  avisoLegal: () => import('../views/TextoLegalView.vue')
}
// Las páginas legales comparten vista: meta.textos dice qué bloque de traducciones mostrar
const TEXTOS = { privacidad: 'privacidad', avisoLegal: 'avisoLegal' }

// Cada página pública existe una vez por idioma (portada-es, portada-ca, …)
const publicas = Object.keys(PAGINAS).flatMap((pagina) =>
  IDIOMAS.map((idioma) => ({
    path: PAGINAS[pagina][idioma],
    name: `${pagina}-${idioma}`,
    component: COMPONENTES[pagina],
    meta: { pagina, idioma, seo: pagina, textos: TEXTOS[pagina] }
  }))
)

const NoEncontrado = () => import('../views/NoEncontradoView.vue')

const router = createRouter({
  history: createWebHistory(),
  routes: [
    ...publicas,
    // Sin idioma en la URL: siguen el idioma elegido (no se indexan)
    { path: '/opinion/:token', name: 'opinion', component: () => import('../views/OpinionView.vue') },
    { path: '/ca/opinio/:token', name: 'opinion-ca', component: () => import('../views/OpinionView.vue'), meta: { idioma: 'ca' } },
    // Panel de administración
    { path: '/admin/login', name: 'admin-login', component: () => import('../views/admin/AdminLoginView.vue') },
    { path: '/admin/recuperar', name: 'admin-recuperar', component: () => import('../views/admin/AdminRecuperarView.vue') },
    { path: '/admin/restablecer', name: 'admin-restablecer', component: () => import('../views/admin/AdminRestablecerView.vue') },
    { path: '/admin', name: 'admin', component: () => import('../views/admin/AdminInicioView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/solicitudes', name: 'admin-solicitudes', component: () => import('../views/admin/AdminSolicitudesView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/estadisticas', name: 'admin-estadisticas', component: () => import('../views/admin/AdminEstadisticasView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/precios', name: 'admin-precios', component: () => import('../views/admin/AdminPreciosView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/preguntas', name: 'admin-preguntas', component: () => import('../views/admin/AdminPreguntasView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/calendario', name: 'admin-calendario', component: () => import('../views/admin/AdminCalendarioView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/opiniones', name: 'admin-opiniones', component: () => import('../views/admin/AdminOpinionesView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/fotos', name: 'admin-fotos', component: () => import('../views/admin/AdminFotosView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/seguridad', name: 'admin-seguridad', component: () => import('../views/admin/AdminSeguridadView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/cuenta', name: 'admin-cuenta', component: () => import('../views/admin/AdminCuentaView.vue'), meta: { requiereAdmin: true } },
    // Cualquier otra ruta: página de error 404, en el idioma de la URL
    { path: '/ca/:pathMatch(.*)*', name: 'no-encontrado-ca', component: NoEncontrado, meta: { idioma: 'ca', seo: 'noEncontrado' } },
    { path: '/:pathMatch(.*)*', name: 'no-encontrado', component: NoEncontrado, meta: { idioma: 'es', seo: 'noEncontrado' } }
  ],
  scrollBehavior(to, from, guardada) {
    if (guardada) return guardada
    if (to.hash) {
      // top: hueco para que la cabecera fija no tape el título de la sección
      const destino = { el: to.hash, behavior: 'smooth', top: 76 }
      // Si venimos de otra página, esperamos a que la portada se pinte (algunas secciones cargan datos)
      if (from.path !== to.path) return new Promise((ok) => setTimeout(() => ok(destino), 350))
      return destino
    }
    // Al cambiar de idioma en la misma página, no saltar arriba
    if (from.meta.pagina && from.meta.pagina === to.meta.pagina) return false
    return { top: 0 }
  }
})

router.beforeEach((to, from) => {
  // Primera visita a la portada en castellano de alguien que prefiere catalán
  // (lo eligió antes o su dispositivo está en catalán): a la portada en catalán.
  // Solo en la portada y solo al entrar, para no sorprender a quien llega por un enlace concreto.
  const esEntrada = from.matched.length === 0
  if (esEntrada && to.name === 'portada-es' && idiomaPreferido() === 'ca') {
    return { ...rutaDe('portada', 'ca', traducirHash(to.hash, 'ca')), replace: true }
  }

  // Sin sesión válida no se entra al panel. Ojo: esto es solo comodidad;
  // la protección de verdad está en el backend, que rechaza peticiones sin token.
  if (to.meta.requiereAdmin && !sesionActual()) {
    return { path: '/admin/login', query: { volver: to.fullPath } }
  }
  if (to.name === 'admin-login' && sesionActual()) return { path: '/admin' }

  // En las páginas públicas, la URL manda el idioma
  if (to.meta.idioma && i18n.global.locale.value !== to.meta.idioma) aplicarIdioma(to.meta.idioma)
})

export default router
