<script setup>
import { ref, computed, watch, onMounted } from 'vue'
import { adminApi, sesionActual } from '../../services/auth'
import AdminMarco from '../../components/admin/AdminMarco.vue'
import { contadores, solicitudesEnDirecto } from '../../composables/panel'
import { useNoIndexar } from './noIndexar'
import { FRANJAS, fechaBloque, fechaSinAnio, haceCuanto, hoyIso, diasDesde, useAvisos } from './utilidades'

useNoIndexar()
const { aviso, avisoError, manejar } = useAvisos('/admin')
const solicitudes = ref([])
const opiniones = ref([])
const cargando = ref(true)

const hora = new Date().getHours()
const saludo = `${hora < 14 ? 'Buenos días' : hora < 21 ? 'Buenas tardes' : 'Buenas noches'}, ${sesionActual()?.nombre ?? ''}`
const hoyTexto = fechaSinAnio(hoyIso()).toUpperCase()

const nuevas = computed(() => solicitudes.value.filter((s) => s.estado === 'NUEVA'))
const proximas = computed(() => solicitudes.value
  .filter((s) => s.estado === 'CONFIRMADA' && s.fecha >= hoyIso())
  .sort((a, b) => a.fecha.localeCompare(b.fecha)))
const porRevisar = computed(() => opiniones.value.filter((o) => o.estado === 'PENDIENTE'))
// Fiestas de los últimos 30 días a las que aún no se ha pedido opinión (y se les puede escribir)
const sinOpinion = computed(() => solicitudes.value.filter((s) =>
  s.estado === 'REALIZADA' && !s.opinionPedidaEn && (s.telefono || s.email) && diasDesde(s.fecha) <= 30))

const masAntigua = computed(() => nuevas.value.reduce((a, s) => (!a || s.creadaEn < a ? s.creadaEn : a), null))
const describir = (s) => `${FRANJAS[s.franja]} · ${s.idioma === 'ca' ? 'en catalán' : 'castellano'}`

const tareas = computed(() => [
  ...nuevas.value.map((s) => ({ clave: `n${s.id}`, tipo: 'NUEVA', clase: 'tipo-nueva', titulo: `${s.nombre} · ${fechaSinAnio(s.fecha)}`,
    detalle: `${describir(s)} · recibida ${haceCuanto(s.creadaEn)}`, accion: 'Responder', to: { path: '/admin/solicitudes', query: { id: s.id } } })),
  ...sinOpinion.value.map((s) => ({ clave: `o${s.id}`, tipo: 'OPINIÓN', clase: 'tipo-opinion', titulo: `${s.nombre} · fiesta del ${fechaSinAnio(s.fecha).toLowerCase()}`,
    detalle: 'Aún no le has pedido opinión', accion: 'Pedir opinión', to: { path: '/admin/solicitudes', query: { id: s.id } } })),
  ...porRevisar.value.map((o) => ({ clave: `r${o.id}`, tipo: 'REVISAR', clase: 'tipo-revisar', titulo: `Opinión de ${o.autor || o.nombreInvitado} · ${o.estrellas} estrellas`,
    detalle: 'No se publica hasta que la revises', accion: 'Revisar', to: '/admin/opiniones' }))
])

async function cargar() {
  try {
    const [s, o] = await Promise.all([adminApi('/solicitudes'), adminApi('/opiniones')])
    solicitudes.value = s
    opiniones.value = o
    contadores.nuevas = s.filter((x) => x.estado === 'NUEVA').length
    contadores.opiniones = o.filter((x) => x.estado === 'PENDIENTE').length
  } catch (e) {
    await manejar(e, 'No se ha podido cargar el resumen.')
  } finally {
    cargando.value = false
  }
}
onMounted(cargar)
// Si entra una solicitud mientras se mira esta pantalla, se recarga sola
watch(solicitudesEnDirecto, cargar)
</script>

<template>
  <AdminMarco :eyebrow="hoyTexto" :titulo="saludo"
    :subtitulo="cargando ? '' : (tareas.length ? `Tienes ${tareas.length} ${tareas.length === 1 ? 'cosa pendiente' : 'cosas pendientes'}.` : 'Lo tienes todo al día.')">
    <p v-if="aviso" :class="['aviso', { 'aviso-error': avisoError }]" role="status">
      {{ aviso }} <button type="button" aria-label="Cerrar aviso" @click="aviso = ''">×</button>
    </p>

    <div class="cifras">
      <RouterLink :to="{ path: '/admin/solicitudes', query: { estado: 'NUEVA' } }" class="cifra destacada">
        <span class="cifra-eyebrow">SOLICITUDES NUEVAS</span>
        <span class="cifra-num">{{ nuevas.length }}</span>
        <span class="cifra-texto">{{ nuevas.length ? `Sin responder. La más antigua, ${haceCuanto(masAntigua)}.` : 'Ninguna pendiente de responder.' }}</span>
        <span class="cifra-enlace">{{ nuevas.length ? 'Responder ↗' : 'Ver solicitudes ↗' }}</span>
      </RouterLink>
      <RouterLink to="/admin/calendario" class="cifra">
        <span class="cifra-eyebrow">PRÓXIMA FIESTA</span>
        <template v-if="proximas.length">
          <span class="cifra-num">{{ fechaBloque(proximas[0].fecha).dia }} {{ fechaBloque(proximas[0].fecha).mes.toLowerCase() }}</span>
          <span class="cifra-texto">{{ FRANJAS[proximas[0].franja] }} · {{ proximas[0].nombre }}</span>
        </template>
        <template v-else>
          <span class="cifra-num">—</span>
          <span class="cifra-texto">No hay fiestas confirmadas próximas.</span>
        </template>
        <span class="cifra-enlace">Ver el calendario ↗</span>
      </RouterLink>
      <RouterLink to="/admin/opiniones" class="cifra">
        <span class="cifra-eyebrow">OPINIONES</span>
        <span class="cifra-num">{{ porRevisar.length }}</span>
        <span class="cifra-texto">{{ porRevisar.length ? 'Por revisar antes de publicarlas en la web.' : 'Ninguna por revisar.' }}</span>
        <span class="cifra-enlace">{{ porRevisar.length ? 'Revisar ↗' : 'Ver opiniones ↗' }}</span>
      </RouterLink>
      <RouterLink :to="{ path: '/admin/solicitudes', query: { estado: 'REALIZADA' } }" class="cifra">
        <span class="cifra-eyebrow">PEDIR OPINIÓN</span>
        <span class="cifra-num">{{ sinOpinion.length }}</span>
        <span class="cifra-texto">{{ sinOpinion.length ? (sinOpinion.length === 1 ? 'Fiesta reciente a la que aún no se la has pedido.' : 'Fiestas recientes a las que aún no se la has pedido.') : 'Al día con las fiestas recientes.' }}</span>
        <span class="cifra-enlace">Ver realizadas ↗</span>
      </RouterLink>
    </div>

    <div class="columnas">
      <section class="bloque pendientes" aria-labelledby="t-pendientes">
        <div class="bloque-titulo"><h2 id="t-pendientes">Por hacer</h2><span>{{ tareas.length }} {{ tareas.length === 1 ? 'tarea' : 'tareas' }}</span></div>
        <p v-if="cargando" class="vacio">Cargando…</p>
        <p v-else-if="!tareas.length" class="vacio al-dia">✓ Nada pendiente. Cuando llegue una solicitud o una opinión, aparecerá aquí.</p>
        <ul v-else class="tareas">
          <li v-for="t in tareas" :key="t.clave">
            <span :class="['tipo', t.clase]">{{ t.tipo }}</span>
            <div class="tarea-texto"><p class="tarea-titulo">{{ t.titulo }}</p><p class="tarea-detalle">{{ t.detalle }}</p></div>
            <RouterLink :to="t.to" class="boton-sec enlace-boton">{{ t.accion }}</RouterLink>
          </li>
        </ul>
      </section>

      <section class="bloque" aria-labelledby="t-proximas">
        <div class="bloque-titulo"><h2 id="t-proximas">Próximas fiestas</h2><RouterLink to="/admin/calendario" class="enlace-fuerte">Calendario ↗</RouterLink></div>
        <p v-if="!cargando && !proximas.length" class="vacio">No hay fiestas confirmadas próximas.</p>
        <ul class="fiestas">
          <li v-for="s in proximas.slice(0, 4)" :key="s.id">
            <RouterLink :to="{ path: '/admin/solicitudes', query: { id: s.id } }">
              <span class="fecha-bloque"><span class="fecha-dia">{{ fechaBloque(s.fecha).dia }}</span><span class="fecha-mes">{{ fechaBloque(s.fecha).mes }}</span></span>
              <span class="fiesta-texto"><span class="fiesta-nombre">{{ s.nombre }}</span><span class="fiesta-detalle">{{ fechaSinAnio(s.fecha).split(' ')[0] }} · {{ describir(s) }}</span></span>
            </RouterLink>
          </li>
        </ul>
      </section>
    </div>
  </AdminMarco>
</template>

<style scoped>
.cifras { display: grid; grid-template-columns: repeat(auto-fit, minmax(220px, 1fr)); gap: 16px; }
.cifra { display: flex; flex-direction: column; gap: 6px; min-height: 150px; padding: 20px 22px; box-sizing: border-box; border-radius: 6px; background: #fff; border: 1px solid rgba(11,46,79,.08); color: var(--navy); text-decoration: none; transition: border-color .15s; }
.cifra:hover { border-color: var(--teal); }
.cifra-eyebrow { font-size: 11px; font-weight: 700; letter-spacing: .18em; color: var(--teal); }
.cifra-num { margin-top: 4px; font: 400 40px/1 'Young Serif', serif; letter-spacing: -.04em; }
.cifra-texto { font-size: 14px; line-height: 1.45; color: var(--muted); }
.cifra-enlace { margin-top: auto; font-size: 13px; font-weight: 700; color: var(--teal); }
.cifra.destacada { background: var(--night); border-color: var(--night); color: var(--cream); }
.destacada .cifra-eyebrow { color: var(--aqua); }
.destacada .cifra-num { color: var(--yellow); }
.destacada .cifra-texto { color: rgba(253,252,249,.8); }
.destacada .cifra-enlace { color: var(--yellow); }

.columnas { display: grid; grid-template-columns: minmax(0, 3fr) minmax(0, 2fr); gap: 24px; align-items: start; }
.bloque-titulo { display: flex; justify-content: space-between; align-items: baseline; gap: 12px; margin-bottom: 12px; }
.bloque-titulo h2 { margin: 0; font-size: 22px; }
.bloque-titulo span { font-size: 13px; color: var(--muted); }
.enlace-fuerte { font-size: 13px; font-weight: 700; color: var(--teal); text-decoration: none; }
.al-dia { color: #1e5b33; }

.tareas { list-style: none; margin: 0; padding: 0; }
.tareas li { display: flex; flex-wrap: wrap; align-items: center; gap: 14px; padding: 14px 0; border-top: 1px solid rgba(11,46,79,.08); }
.tipo { flex: 0 0 auto; padding: 4px 8px; border-radius: 2px; font-size: 11px; font-weight: 700; letter-spacing: .06em; }
.tipo-nueva { background: var(--yellow); color: var(--night); }
.tipo-opinion { background: #e4f1ec; color: #1e5b33; }
.tipo-revisar { background: var(--sand); color: var(--navy); }
.tarea-texto { flex: 1 1 220px; min-width: 0; }
.tarea-titulo { margin: 0; font-size: 15px; font-weight: 600; }
.tarea-detalle { margin: 2px 0 0; font-size: 13px; color: var(--muted); }
.enlace-boton { display: inline-flex; align-items: center; text-decoration: none; }

.fiestas { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 10px; }
.fiestas a { display: flex; align-items: center; gap: 14px; padding: 10px; border-radius: 4px; background: #f3eee5; color: var(--navy); text-decoration: none; }
.fiestas a:hover { background: var(--sand); }
.fecha-bloque { flex: 0 0 56px; height: 56px; border-radius: 4px; background: var(--night); color: var(--cream); display: flex; flex-direction: column; align-items: center; justify-content: center; }
.fecha-dia { font: 400 22px/1 'Young Serif', serif; }
.fecha-mes { font-size: 10px; font-weight: 700; letter-spacing: .12em; color: var(--aqua); margin-top: 3px; }
.fiesta-texto { display: flex; flex-direction: column; min-width: 0; }
.fiesta-nombre { font-size: 15px; font-weight: 600; }
.fiesta-detalle { font-size: 13px; color: var(--muted); }

.cifra:focus-visible, .fiestas a:focus-visible, .enlace-fuerte:focus-visible { outline: 3px solid var(--teal); outline-offset: 2px; }
@media (max-width: 900px) { .columnas { grid-template-columns: 1fr; } }
</style>
