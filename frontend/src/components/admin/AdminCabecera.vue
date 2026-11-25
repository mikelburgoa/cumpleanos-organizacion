<script setup>
import { useRouter } from 'vue-router'
import { cerrarSesion, sesionActual } from '../../services/auth'

defineProps({ subtitulo: { type: String, default: '' } })
const router = useRouter()
const sesion = sesionActual()

function salir() {
  cerrarSesion()
  router.replace('/admin/login')
}
</script>

<template>
  <header class="panel-cabecera">
    <div>
      <p class="eyebrow aqua">PANEL PRIVADO</p>
      <h1>Hola, {{ sesion?.nombre }}</h1>
      <p v-if="subtitulo" class="panel-sub">{{ subtitulo }}</p>
    </div>
    <div class="panel-derecha">
      <nav class="panel-secciones" aria-label="Secciones del panel">
        <RouterLink to="/admin" exact-active-class="activa">Solicitudes</RouterLink>
        <RouterLink to="/admin/opiniones" active-class="activa">Opiniones</RouterLink>
        <RouterLink to="/admin/fotos" active-class="activa">Fotos</RouterLink>
        <RouterLink to="/admin/cuenta" active-class="activa">Mi cuenta</RouterLink>
      </nav>
      <div class="panel-acciones">
        <RouterLink to="/" target="_blank" rel="noopener noreferrer">Ver web ↗</RouterLink>
        <button type="button" @click="salir">Cerrar sesión</button>
      </div>
    </div>
  </header>
</template>

<style scoped>
.panel-cabecera { background: var(--night); color: var(--cream); padding: 32px max(5vw, 20px) 0; display: flex; flex-wrap: wrap; justify-content: space-between; align-items: end; gap: 20px; }
.panel-cabecera .eyebrow { margin: 0 0 10px; }
h1 { margin: 0; font: 400 clamp(34px, 5vw, 52px)/1 'Young Serif', serif; letter-spacing: -.04em; }
.panel-sub { margin: 10px 0 0; color: rgba(253,252,249,.75); font-size: 14px; }
.panel-cabecera > div:first-child { padding-bottom: 24px; }
.panel-derecha { display: flex; flex-direction: column; align-items: flex-end; gap: 18px; }
.panel-acciones { display: flex; flex-wrap: wrap; gap: 14px; align-items: center; font-size: 13px; order: -1; }
.panel-acciones a { color: var(--cream); text-decoration: underline; text-underline-offset: 3px; }
.panel-acciones button { min-height: 40px; padding: 0 16px; border: 1px solid rgba(253,252,249,.5); background: transparent; color: var(--cream); border-radius: 3px; cursor: pointer; font: inherit; }
.panel-secciones { display: flex; gap: 4px; }
.panel-secciones a { padding: 12px 18px; color: rgba(253,252,249,.75); font-size: 14px; font-weight: 600; border-radius: 4px 4px 0 0; }
.panel-secciones a.activa { background: #f6f4ee; color: var(--navy); }
a:focus-visible, button:focus-visible { outline: 3px solid var(--aqua); outline-offset: 2px; }
@media (max-width: 640px) { .panel-derecha { align-items: stretch; width: 100%; } .panel-acciones { order: 0; } }
</style>
