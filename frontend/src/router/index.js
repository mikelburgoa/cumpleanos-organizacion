import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'

export default createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/', name: 'home', component: HomeView },
    // Carga diferida: el código de estas páginas solo se descarga al visitarlas
    { path: '/presupuesto', name: 'presupuesto', component: () => import('../views/PresupuestoView.vue') },
    { path: '/privacidad', name: 'privacidad', component: () => import('../views/PrivacidadView.vue') },
    // Cualquier otra ruta, a la portada
    { path: '/:pathMatch(.*)*', redirect: '/' }
  ],
  scrollBehavior(to, from, guardada) {
    if (guardada) return guardada
    if (to.hash) return { el: to.hash, behavior: 'smooth', top: 0 }
    return { top: 0 }
  }
})
