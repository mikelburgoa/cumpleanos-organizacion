<script setup>
import { ref, watch, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { cerrarSesion } from '../../services/auth'
import { contadores, refrescarContadores, solicitudesEnDirecto, activarTiempoReal, desactivarTiempoReal } from '../../composables/panel'

defineProps({
  eyebrow: { type: String, default: '' },
  titulo: { type: String, required: true },
  subtitulo: { type: String, default: '' }
})
const router = useRouter()

const ICONO = {
  inicio: 'M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6h-6v6H4a1 1 0 0 1-1-1z',
  solicitudes: 'M4 4h16v16H4zM4 13h4l2 3h4l2-3h4',
  calendario: 'M4 5h16v16H4zM4 10h16M8 3v4M16 3v4',
  opiniones: 'M12 3l2.7 5.6 6.1.9-4.4 4.3 1 6.1L12 17l-5.4 2.9 1-6.1L3.2 9.5l6.1-.9z',
  estadisticas: 'M4 20V10M10 20V4M16 20v-7M3 20h18',
  precios: 'M20 12l-8 8-9-9V3h8zM7.5 7.5h.01',
  preguntas: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM9.5 9a2.5 2.5 0 1 1 3.5 2.3c-.6.3-1 .8-1 1.5V14M12 17.5h.01',
  fotos: 'M3 4h18v16H3zM21 17l-5-5-9 8M9 8a2 2 0 1 0 0 4 2 2 0 0 0 0-4z',
  seguridad: 'M12 3l8 3v6c0 4.6-3.3 8.3-8 9-4.7-.7-8-4.4-8-9V6zM9 12l2 2 4-4',
  cuenta: 'M12 4a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM4 21c1.5-4 4.5-6 8-6s6.5 2 8 6'
}
// Agrupado por para qué se usa: lo de cada día arriba; lo que se toca de vez en cuando, debajo.
// "Mi cuenta" va abajo del todo, con "Cerrar sesión".
const GRUPOS = [
  { titulo: '', items: [{ to: '/admin', texto: 'Inicio', icono: ICONO.inicio }] },
  {
    titulo: 'Día a día',
    items: [
      { to: '/admin/solicitudes', texto: 'Solicitudes', icono: ICONO.solicitudes, contador: 'nuevas' },
      { to: '/admin/calendario', texto: 'Calendario', icono: ICONO.calendario },
      { to: '/admin/opiniones', texto: 'Opiniones', icono: ICONO.opiniones, contador: 'opiniones' }
    ]
  },
  {
    titulo: 'Contenido de la web',
    items: [
      { to: '/admin/precios', texto: 'Precios', icono: ICONO.precios },
      { to: '/admin/preguntas', texto: 'Preguntas', icono: ICONO.preguntas },
      { to: '/admin/fotos', texto: 'Fotos', icono: ICONO.fotos }
    ]
  },
  {
    titulo: 'Control',
    items: [
      { to: '/admin/estadisticas', texto: 'Estadísticas', icono: ICONO.estadisticas },
      { to: '/admin/seguridad', texto: 'Seguridad', icono: ICONO.seguridad }
    ]
  }
]

function salir() {
  cerrarSesion()
  router.replace('/admin/login')
}

// Mientras se ve el panel, la página no se desplaza: solo la zona central (ver panel.css)
onMounted(() => {
  document.documentElement.classList.add('modo-panel')
  refrescarContadores()
  activarTiempoReal()
})
onUnmounted(() => {
  document.documentElement.classList.remove('modo-panel')
  desactivarTiempoReal()
  clearTimeout(ocultarAviso)
})

// Aviso discreto cuando entra una solicitud mientras el panel está abierto
const avisoNueva = ref(false)
let ocultarAviso = null
watch(solicitudesEnDirecto, () => {
  avisoNueva.value = true
  clearTimeout(ocultarAviso)
  ocultarAviso = setTimeout(() => { avisoNueva.value = false }, 8000)
})
</script>

<template>
  <div class="panel marco">
    <a class="saltar" href="#contenido">Saltar al contenido</a>
    <nav class="lateral" aria-label="Panel de administración">
      <div class="lateral-dentro">
        <RouterLink to="/admin" class="marca" aria-label="Festes Illes · Inicio del panel">
          <svg width="40" height="40" viewBox="0 0 48 48" aria-hidden="true">
            <rect width="48" height="48" rx="10" fill="#0B2E4F" />
            <path d="M13 11h6l-3 5zM21 11h6l-3 5zM29 11h6l-3 5z" fill="#FDFCF9" />
            <path d="M14 31a10 10 0 0 1 20 0z" fill="#F2C14E" />
            <rect x="10" y="33" width="28" height="3" fill="#5EC4C9" />
            <rect x="16" y="38" width="16" height="3" fill="#5EC4C9" />
          </svg>
          <span><span class="marca-nombre">Festes Illes</span><span class="marca-sub">PANEL</span></span>
        </RouterLink>
        <div class="grupos">
          <div v-for="(g, n) in GRUPOS" :key="n" class="grupo" :role="g.titulo ? 'group' : undefined" :aria-labelledby="g.titulo ? `grupo-${n}` : undefined">
            <p v-if="g.titulo" :id="`grupo-${n}`" class="grupo-titulo">{{ g.titulo }}</p>
            <ul class="menu">
              <li v-for="m in g.items" :key="m.to">
                <RouterLink :to="m.to" active-class="activa">
                  <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true"><path :d="m.icono" /></svg>
                  {{ m.texto }}
                  <span v-if="m.contador && contadores[m.contador]" class="insignia" :aria-label="`${contadores[m.contador]} pendientes`">{{ contadores[m.contador] }}</span>
                </RouterLink>
              </li>
            </ul>
          </div>
        </div>
        <div class="lateral-pie">
          <RouterLink to="/admin/cuenta" active-class="activa" class="cuenta">
            <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linejoin="round" stroke-linecap="round" aria-hidden="true"><path :d="ICONO.cuenta" /></svg>
            Mi cuenta
          </RouterLink>
          <a href="/" target="_blank" rel="noopener noreferrer" class="ver-web">Ver la web ↗</a>
          <button type="button" @click="salir">Cerrar sesión</button>
        </div>
      </div>
    </nav>

    <main id="contenido" class="contenido" tabindex="-1">
      <div class="contenido-dentro">
        <header class="cabecera-pagina">
          <div>
            <p v-if="eyebrow" class="pagina-eyebrow">{{ eyebrow }}</p>
            <h1>{{ titulo }}</h1>
            <p v-if="subtitulo" class="pagina-sub">{{ subtitulo }}</p>
          </div>
          <slot name="acciones" />
        </header>
        <slot />
      </div>
    </main>

    <div class="aviso-directo" role="status" aria-live="polite">
      <p v-if="avisoNueva">
        Ha llegado una solicitud nueva.
        <RouterLink to="/admin/solicitudes" @click="avisoNueva = false">Ver</RouterLink>
        <button type="button" aria-label="Cerrar aviso" @click="avisoNueva = false">×</button>
      </p>
    </div>
  </div>
</template>

<style scoped>
.marco { display: grid; grid-template-columns: 248px minmax(0, 1fr); min-height: 100vh; background: #f6f4ee; }
/* En escritorio, como una aplicación: la página no se mueve; el menú queda fijo y solo se desplaza el contenido */
@media (min-width: 901px) {
  .marco { height: 100dvh; overflow: hidden; }
  .contenido { height: 100dvh; overflow-y: auto; overscroll-behavior: contain; scrollbar-gutter: stable; }
}
.saltar { position: absolute; left: -999px; top: 8px; z-index: 10; padding: 10px 14px; background: var(--yellow); color: var(--night); font-weight: 700; }
.saltar:focus { left: 8px; }

.lateral { background: var(--night); color: var(--cream); }
.lateral-dentro { height: 100dvh; box-sizing: border-box; padding: 24px 16px; display: flex; flex-direction: column; gap: 22px; overflow-y: auto; }
.grupos { display: flex; flex-direction: column; gap: 18px; }
.grupo-titulo { margin: 0 0 6px; padding: 0 12px; font-size: 10.5px; font-weight: 700; letter-spacing: .16em; text-transform: uppercase; color: rgba(253,252,249,.42); }
.marca { display: flex; align-items: center; gap: 12px; padding: 0 8px; color: var(--cream); text-decoration: none; }
.marca > span { display: flex; flex-direction: column; }
.marca-nombre { font-weight: 600; font-size: 19px; letter-spacing: -.03em; }
.marca-sub { font-size: 11px; font-weight: 700; letter-spacing: .2em; color: var(--aqua); }
.menu { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 2px; }
.menu a { display: flex; align-items: center; gap: 12px; min-height: 40px; padding: 0 12px; border-radius: 4px; color: rgba(253,252,249,.72); text-decoration: none; font-size: 15px; font-weight: 500; white-space: nowrap; }
.menu a:hover { background: rgba(253,252,249,.06); color: var(--cream); }
.menu a.activa { background: var(--navy); color: var(--cream); }
.insignia { margin-left: auto; min-width: 22px; height: 22px; padding: 0 7px; box-sizing: border-box; border-radius: 11px; background: var(--yellow); color: var(--night); font-size: 12px; font-weight: 700; display: inline-flex; align-items: center; justify-content: center; }
.lateral-pie { margin-top: auto; display: flex; flex-direction: column; gap: 4px; padding-top: 16px; border-top: 1px solid rgba(253,252,249,.12); }
.lateral-pie a, .lateral-pie button { min-height: 40px; display: flex; align-items: center; padding: 0 12px; font: 14px 'Onest', sans-serif; text-decoration: none; border: 0; background: none; cursor: pointer; text-align: left; border-radius: 4px; }
.lateral-pie .cuenta { gap: 10px; color: rgba(253,252,249,.72); }
.lateral-pie .cuenta:hover { color: var(--cream); background: rgba(253,252,249,.06); }
.lateral-pie .cuenta.activa { background: var(--navy); color: var(--cream); }
.ver-web { color: var(--aqua); }
.lateral-pie button { color: rgba(253,252,249,.72); }
.lateral-pie button:hover { color: var(--cream); background: rgba(253,252,249,.06); }
.lateral a:focus-visible, .lateral button:focus-visible { outline: 3px solid var(--aqua); outline-offset: 2px; }

.contenido { padding: 28px clamp(16px, 3vw, 48px) 48px; min-width: 0; box-sizing: border-box; outline: none; }
.contenido-dentro { max-width: 1160px; margin: 0 auto; display: flex; flex-direction: column; gap: 20px; }
.cabecera-pagina { display: flex; flex-wrap: wrap; gap: 16px; align-items: flex-end; justify-content: space-between; }
.pagina-eyebrow { margin: 0 0 8px; font-size: 11px; font-weight: 700; letter-spacing: .18em; color: var(--teal); }
h1 { margin: 0; font: 400 clamp(30px, 4vw, 38px)/1.1 'Young Serif', serif; letter-spacing: -.04em; color: var(--navy); }
.pagina-sub { margin: 10px 0 0; font-size: 15px; color: var(--muted); }

.aviso-directo { position: fixed; right: 24px; bottom: 24px; z-index: 20; }
.aviso-directo p { display: flex; align-items: center; gap: 14px; margin: 0; padding: 14px 16px 14px 18px; border-radius: 5px; background: var(--night); color: var(--cream); font-size: 14px; box-shadow: 0 10px 30px rgba(7,33,58,.28); }
.aviso-directo a { color: var(--yellow); font-weight: 600; }
.aviso-directo button { border: 0; background: none; color: rgba(253,252,249,.7); font-size: 20px; line-height: 1; cursor: pointer; padding: 0 2px; }
.aviso-directo a:focus-visible, .aviso-directo button:focus-visible { outline: 3px solid var(--aqua); outline-offset: 2px; }

/* Dentro del marco, los bloques de cada pantalla no llevan márgenes propios */
.marco :deep(.aviso) { margin: 0; }
.marco :deep(.cuerpo) { padding: 0; }

@media (max-width: 900px) {
  .marco { grid-template-columns: 1fr; }
  .lateral-dentro { position: static; height: auto; padding: 14px 16px 10px; gap: 12px; flex-direction: row; flex-wrap: wrap; align-items: center; }
  .marca { flex: 1 1 auto; padding: 0; }
  .lateral-pie { order: 2; margin: 0; padding: 0; border: 0; flex-direction: row; }
  .ver-web { display: none !important; }
  /* En el móvil: una sola fila deslizable, sin títulos de grupo */
  .grupos { order: 3; flex: 1 1 100%; flex-direction: row; gap: 0; overflow-x: auto; padding-bottom: 4px; }
  .grupo-titulo { display: none; }
  .menu { flex-direction: row; }
  .lateral-pie .cuenta svg { display: none; }
  .menu a { min-height: 40px; padding: 0 12px; font-size: 14px; }
  .menu svg { display: none; }
  .insignia { margin-left: 6px; }
  .contenido { padding-top: 24px; }
}
</style>
