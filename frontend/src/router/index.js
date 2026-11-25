import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import { sesionActual } from '../services/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: HomeView, meta: { seo: 'portada' } },
    // Carga diferida: el código de estas páginas solo se descarga al visitarlas
    { path: '/presupuesto', name: 'presupuesto', component: () => import('../views/PresupuestoView.vue'), meta: { seo: 'presupuesto' } },
    { path: '/privacidad', name: 'privacidad', component: () => import('../views/TextoLegalView.vue'), meta: { textos: 'privacidad', seo: 'privacidad' } },
    { path: '/aviso-legal', name: 'aviso-legal', component: () => import('../views/TextoLegalView.vue'), meta: { textos: 'avisoLegal', seo: 'avisoLegal' } },
    { path: '/opinion/:token', name: 'opinion', component: () => import('../views/OpinionView.vue') },
    // Panel de administración
    { path: '/admin/login', name: 'admin-login', component: () => import('../views/admin/AdminLoginView.vue') },
    { path: '/admin', name: 'admin', component: () => import('../views/admin/AdminPanelView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/opiniones', name: 'admin-opiniones', component: () => import('../views/admin/AdminOpinionesView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/fotos', name: 'admin-fotos', component: () => import('../views/admin/AdminFotosView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/cuenta', name: 'admin-cuenta', component: () => import('../views/admin/AdminCuentaView.vue'), meta: { requiereAdmin: true } },
    // Cualquier otra ruta: página de error 404
    { path: '/:pathMatch(.*)*', name: 'no-encontrado', component: () => import('../views/NoEncontradoView.vue'), meta: { seo: 'noEncontrado' } }
  ],
  scrollBehavior(to, from, guardada) {
    if (guardada) return guardada
    if (to.hash) {
      // top: hueco para que la cabecera fija no tape el título de la sección
      const destino = { el: to.hash, behavior: 'smooth', top: 84 }
      // Si venimos de otra página, esperamos a que la portada se pinte (algunas secciones cargan datos)
      if (from.path !== to.path) return new Promise((ok) => setTimeout(() => ok(destino), 350))
      return destino
    }
    return { top: 0 }
  }
})

// Sin sesión válida no se entra al panel. Ojo: esto es solo comodidad;
// la protección de verdad está en el backend, que rechaza peticiones sin token.
router.beforeEach((to) => {
  if (to.meta.requiereAdmin && !sesionActual()) {
    return { path: '/admin/login', query: { volver: to.fullPath } }
  }
  if (to.name === 'admin-login' && sesionActual()) return { path: '/admin' }
})

export default router
