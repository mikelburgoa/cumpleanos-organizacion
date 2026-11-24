import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'
import { sesionActual } from '../services/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: HomeView },
    // Carga diferida: el código de estas páginas solo se descarga al visitarlas
    { path: '/presupuesto', name: 'presupuesto', component: () => import('../views/PresupuestoView.vue') },
    { path: '/privacidad', name: 'privacidad', component: () => import('../views/TextoLegalView.vue'), meta: { textos: 'privacidad' } },
    { path: '/aviso-legal', name: 'aviso-legal', component: () => import('../views/TextoLegalView.vue'), meta: { textos: 'avisoLegal' } },
    { path: '/opinion/:token', name: 'opinion', component: () => import('../views/OpinionView.vue') },
    // Panel de administración
    { path: '/admin/login', name: 'admin-login', component: () => import('../views/admin/AdminLoginView.vue') },
    { path: '/admin', name: 'admin', component: () => import('../views/admin/AdminPanelView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/opiniones', name: 'admin-opiniones', component: () => import('../views/admin/AdminOpinionesView.vue'), meta: { requiereAdmin: true } },
    { path: '/admin/fotos', name: 'admin-fotos', component: () => import('../views/admin/AdminFotosView.vue'), meta: { requiereAdmin: true } },
    // Cualquier otra ruta, a la portada
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ],
  scrollBehavior(to, from, guardada) {
    if (guardada) return guardada
    if (to.hash) return { el: to.hash, behavior: 'smooth', top: 0 }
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
