<script setup>
// Solicitudes del panel: lista agrupada por estado (con filtro y búsqueda) y detalle de la elegida.
// Desde el detalle se cambia el estado (confirmar bloquea el día en la web), se guardan notas internas,
// se ve el presupuesto orientativo, se pide opinión (email o WhatsApp), se exporta la fiesta a
// Google Calendar o .ics y se elimina (derecho de supresión). ?estado= y ?id= en la URL abren un filtro o una solicitud.
import { ref, computed, watch, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { adminApi, sesionActual } from '../../services/auth'
import AdminMarco from '../../components/admin/AdminMarco.vue'
import { confirmar } from '../../composables/confirmar'
import { contadores, solicitudesEnDirecto } from '../../composables/panel'
import { useNoIndexar } from './noIndexar'
import { enlaceGoogleCalendar, descargarIcs } from '../../services/calendarioIcs'
import { ESTADOS, ORDEN_ESTADOS, FRANJAS, fechaBloque, fechaLarga, haceCuanto, enlaceWhatsapp, useAvisos } from './utilidades'

useNoIndexar()
const route = useRoute()
const router = useRouter()
const { aviso, avisoError, mostrar, manejar } = useAvisos('/admin/solicitudes')
const CODIGOS = {
  dia_ocupado: 'Ese día ya está ocupado por otra fiesta confirmada.',
  email_no_enviado: 'No se ha podido enviar el email. Mientras no tengas dominio propio, Resend solo puede enviar a tu propio correo: usa WhatsApp.',
  solicitud_no_realizada: 'Solo se puede pedir opinión cuando la fiesta está marcada como realizada.'
}

const solicitudes = ref([])
const cargando = ref(true)
const filtro = ref(ORDEN_ESTADOS.includes(route.query.estado) ? route.query.estado : 'TODAS')
const busqueda = ref('')
const selId = ref(route.query.id ? Number(route.query.id) : null)
const detalle = ref(null)

const cuenta = (k) => solicitudes.value.filter((s) => s.estado === k).length
const filtradas = computed(() => {
  const q = busqueda.value.trim().toLowerCase()
  if (!q) return solicitudes.value
  return solicitudes.value.filter((s) => [s.nombre, s.email, s.telefono, s.mensaje, s.notas].some((v) => v?.toLowerCase().includes(q)))
})
const grupos = computed(() => ORDEN_ESTADOS
  .filter((k) => filtro.value === 'TODAS' || filtro.value === k)
  .map((k) => {
    const items = filtradas.value.filter((s) => s.estado === k)
    // Las pasadas (realizadas, descartadas), de la más reciente a la más antigua
    if (k === 'REALIZADA' || k === 'DESCARTADA') items.sort((a, b) => b.fecha.localeCompare(a.fecha))
    return { estado: k, titulo: ESTADOS[k].plural, items }
  })
  .filter((g) => g.items.length))
const visibles = computed(() => grupos.value.flatMap((g) => g.items))
const sel = computed(() => visibles.value.find((s) => s.id === selId.value) ?? visibles.value[0] ?? null)

const primeraLinea = (t) => (t || '').split('\n')[0]

function elegirFiltro(k) {
  filtro.value = k
  router.replace({ query: { ...route.query, estado: k === 'TODAS' ? undefined : k } })
}
async function elegir(s) {
  selId.value = s.id
  router.replace({ query: { ...route.query, id: s.id } })
  // En el móvil el detalle queda debajo de la lista: lo traemos a la vista
  if (window.innerWidth < 900) { await nextTick(); detalle.value?.scrollIntoView({ behavior: 'smooth', block: 'start' }) }
}

async function cargar() {
  try {
    solicitudes.value = await adminApi('/solicitudes')
    contadores.nuevas = cuenta('NUEVA')
  } catch (e) {
    await manejar(e, 'No se han podido cargar las solicitudes.')
  } finally {
    cargando.value = false
  }
}

const firma = sesionActual()?.nombre ?? 'Festes Illes'
const whatsapp = (s) => enlaceWhatsapp(s.telefono, s.idioma === 'ca'
  ? `Hola ${s.nombre}, sóc ${firma} de Festes Illes. T'escric per la teva sol·licitud d'aniversari.`
  : `Hola ${s.nombre}, soy ${firma} de Festes Illes. Te escribo por tu solicitud de cumpleaños.`)

async function cambiarEstado(s, nuevo) {
  if (nuevo === s.estado) return
  try {
    const r = await adminApi(`/solicitudes/${s.id}/estado`, { method: 'PATCH', body: JSON.stringify({ estado: nuevo }) })
    Object.assign(s, r)
    contadores.nuevas = cuenta('NUEVA')
    mostrar(nuevo === 'CONFIRMADA'
      ? `Confirmada. El ${fechaLarga(s.fecha).toLowerCase()} ya aparece como ocupado en la web.`
      : `Solicitud de ${s.nombre} marcada como ${ESTADOS[nuevo].singular.toLowerCase()}.`)
  } catch (e) {
    await manejar(e, 'No se ha podido cambiar el estado.', CODIGOS)
    await cargar()
  }
}

async function eliminar(s) {
  if (!(await confirmar({ titulo: `¿Eliminar la solicitud de ${s.nombre}?`, mensaje: `Fiesta del ${fechaLarga(s.fecha).toLowerCase()}. Se borrarán sus datos y, si estaba confirmada, el día quedará libre. No se puede deshacer.` }))) return
  try {
    await adminApi(`/solicitudes/${s.id}`, { method: 'DELETE' })
    solicitudes.value = solicitudes.value.filter((x) => x.id !== s.id)
    selId.value = null
    contadores.nuevas = cuenta('NUEVA')
    mostrar('Solicitud eliminada.')
  } catch (e) {
    await manejar(e, 'No se ha podido eliminar la solicitud.')
  }
}

// Notas internas: se guardan al pulsar el botón (que solo se activa si han cambiado)
const notas = ref('')
const guardandoNotas = ref(false)
watch(sel, (s) => { notas.value = s?.notas ?? '' }, { immediate: true })
const notasCambiadas = computed(() => sel.value && (notas.value.trim() || null) !== (sel.value.notas ?? null))
async function guardarNotas(s) {
  guardandoNotas.value = true
  try {
    const r = await adminApi(`/solicitudes/${s.id}/notas`, { method: 'PUT', body: JSON.stringify({ notas: notas.value }) })
    Object.assign(s, r)
    notas.value = s.notas ?? ''
    mostrar('Notas guardadas.')
  } catch (e) {
    await manejar(e, 'No se han podido guardar las notas.')
  } finally {
    guardandoNotas.value = false
  }
}

// Pedir opinión: el enlace no se muestra; por email lo envía el servidor y por WhatsApp se abre el chat con el mensaje escrito
const pidiendo = ref(null)
const CANALES = { EMAIL: 'email', WHATSAPP: 'WhatsApp' }
async function pedirOpinion(s, canal) {
  if (s.opinionPedidaEn && !(await confirmar({ titulo: `¿Volver a pedirle opinión a ${s.nombre}?`, mensaje: 'Ya se la pediste antes. El enlace anterior dejará de funcionar.', aceptar: 'Volver a pedir', peligro: false }))) return
  const ventana = canal === 'WHATSAPP' ? window.open('', '_blank') : null // dentro del clic, para que no la bloquee el navegador
  pidiendo.value = s.id
  try {
    const r = await adminApi(`/solicitudes/${s.id}/pedir-opinion`, { method: 'POST', body: JSON.stringify({ canal }) })
    s.opinionPedidaEn = r.opinionPedidaEn
    s.opinionCanal = r.opinionCanal
    if (r.whatsapp) {
      if (ventana) { ventana.opener = null; ventana.location.href = r.whatsapp } else window.location.href = r.whatsapp
      mostrar(`WhatsApp abierto con el mensaje para ${s.nombre}: solo te falta pulsar enviar.`)
    } else {
      mostrar(`Email enviado a ${s.nombre}. El enlace caduca en 30 días.`)
    }
  } catch (e) {
    ventana?.close()
    await manejar(e, 'No se ha podido pedir la opinión.', CODIGOS)
  } finally {
    pidiendo.value = null
  }
}

onMounted(cargar)
// Si entra una solicitud mientras se mira esta pantalla, se recarga sola
watch(solicitudesEnDirecto, cargar)
</script>

<template>
  <AdminMarco eyebrow="SOLICITUDES" titulo="Solicitudes"
    :subtitulo="cargando ? '' : `${cuenta('NUEVA')} nuevas · ${solicitudes.length} en total`">
    <template #acciones>
      <label class="buscar">Buscar
        <input v-model="busqueda" type="search" placeholder="Nombre, email, teléfono…" />
      </label>
    </template>

    <p v-if="aviso" :class="['aviso', { 'aviso-error': avisoError }]" role="status">
      {{ aviso }} <button type="button" aria-label="Cerrar aviso" @click="aviso = ''">×</button>
    </p>

    <div class="filtros" role="group" aria-label="Filtrar por estado">
      <button type="button" :aria-pressed="filtro === 'TODAS'" @click="elegirFiltro('TODAS')">Todas <span>{{ solicitudes.length }}</span></button>
      <button v-for="k in ORDEN_ESTADOS" :key="k" type="button" :aria-pressed="filtro === k" @click="elegirFiltro(k)">
        {{ ESTADOS[k].plural }} <span>{{ cuenta(k) }}</span>
      </button>
    </div>

    <p v-if="cargando" class="vacio">Cargando…</p>
    <div v-else-if="!visibles.length" class="bloque">
      <p class="vacio sin-margen">{{ busqueda ? 'Ninguna solicitud coincide con la búsqueda.' : 'No hay solicitudes en este estado.' }}</p>
    </div>

    <div v-else class="zona">
      <div class="grupos">
        <section v-for="g in grupos" :key="g.estado" class="grupo" :aria-labelledby="`g-${g.estado}`">
          <h2 :id="`g-${g.estado}`"><span :class="['punto', `punto-${g.estado.toLowerCase()}`]" aria-hidden="true"></span>{{ g.titulo.toUpperCase() }} <span class="grupo-n">{{ g.items.length }}</span></h2>
          <ul>
            <li v-for="s in g.items" :key="s.id">
              <button type="button" class="fila" :aria-pressed="sel?.id === s.id" @click="elegir(s)">
                <span class="fecha"><span class="fecha-dia">{{ fechaBloque(s.fecha).dia }}</span><span class="fecha-mes">{{ fechaBloque(s.fecha).mes }}</span></span>
                <span class="fila-texto">
                  <span class="fila-nombre">{{ s.nombre }}<span v-if="s.precioAproximado !== null && s.precioAproximado !== undefined" class="fila-precio">≈ {{ s.precioAproximado }} €</span><span v-if="s.notas" class="con-notas" title="Tiene notas internas">· nota</span></span>
                  <span class="fila-resumen">{{ primeraLinea(s.mensaje) || FRANJAS[s.franja] }}</span>
                </span>
                <span class="fila-cuando">{{ s.estado === 'NUEVA' ? haceCuanto(s.creadaEn) : FRANJAS[s.franja] }}</span>
              </button>
            </li>
          </ul>
        </section>
      </div>

      <aside v-if="sel" ref="detalle" class="bloque detalle" aria-labelledby="detalle-nombre">
        <div class="detalle-cabecera">
          <div>
            <p class="detalle-fecha">{{ fechaLarga(sel.fecha).toUpperCase() }}</p>
            <h2 id="detalle-nombre">{{ sel.nombre }}</h2>
            <p class="detalle-meta">{{ FRANJAS[sel.franja] }} · {{ sel.idioma === 'ca' ? 'Català' : 'Castellano' }} · recibida {{ haceCuanto(sel.creadaEn) }}</p>
          </div>
          <span :class="['estado', `estado-${sel.estado.toLowerCase()}`]">{{ ESTADOS[sel.estado].singular }}</span>
        </div>

        <div v-if="sel.ninos || sel.servicios || sel.precioAproximado !== null" class="presupuesto">
          <p class="presupuesto-titulo">LO QUE HA MARCADO</p>
          <ul class="presupuesto-datos">
            <li v-if="sel.ninos"><strong>{{ sel.ninos }}</strong> {{ sel.ninos === 1 ? 'niño' : 'niños' }}</li>
            <li v-for="sv in (sel.servicios ? sel.servicios.split(', ') : [])" :key="sv">{{ sv }}</li>
          </ul>
          <p v-if="sel.precioAproximado !== null && sel.precioAproximado !== undefined" class="presupuesto-precio">Precio aproximado: <strong>{{ sel.precioAproximado }} €</strong></p>
        </div>

        <!-- El mensaje se muestra como texto: Vue lo escapa, así que no puede inyectar HTML -->
        <p v-if="sel.mensaje" class="mensaje">{{ sel.mensaje }}</p>

        <div v-if="sel.telefono || sel.email" class="contacto">
          <a v-if="sel.telefono" :href="whatsapp(sel)" target="_blank" rel="noopener noreferrer">WhatsApp</a>
          <a v-if="sel.telefono" :href="`tel:${sel.telefono.replace(/[^+0-9]/g, '')}`">Llamar · {{ sel.telefono }}</a>
          <a v-if="sel.email" :href="`mailto:${sel.email}`">Email · {{ sel.email }}</a>
        </div>

        <div v-if="sel.estado === 'CONFIRMADA'" class="al-calendario">
          <span>Añadir al calendario:</span>
          <a :href="enlaceGoogleCalendar(sel)" target="_blank" rel="noopener noreferrer">Google Calendar ↗</a>
          <button type="button" @click="descargarIcs([sel], `fiesta-${sel.fecha}.ics`)">Archivo .ics</button>
        </div>

        <label class="campo-detalle">Estado
          <select :value="sel.estado" @change="cambiarEstado(sel, $event.target.value)">
            <option v-for="k in ORDEN_ESTADOS" :key="k" :value="k">{{ ESTADOS[k].singular }}</option>
          </select>
        </label>

        <div v-if="sel.estado === 'REALIZADA' && (sel.telefono || sel.email)" class="opinion">
          <p class="opinion-estado">
            <template v-if="sel.opinionPedidaEn">✓ Opinión pedida {{ haceCuanto(sel.opinionPedidaEn) }} por {{ CANALES[sel.opinionCanal] }}</template>
            <template v-else>Aún no le has pedido opinión</template>
          </p>
          <div class="opinion-botones" role="group" :aria-label="sel.opinionPedidaEn ? 'Volver a pedir opinión' : 'Pedir opinión'">
            <button v-if="sel.telefono" type="button" class="boton-sol" :disabled="pidiendo === sel.id" @click="pedirOpinion(sel, 'WHATSAPP')">Enviar por WhatsApp</button>
            <button v-if="sel.email" type="button" class="boton-sec" :disabled="pidiendo === sel.id" @click="pedirOpinion(sel, 'EMAIL')">{{ pidiendo === sel.id ? 'Enviando…' : 'Enviar por email' }}</button>
          </div>
        </div>

        <div class="campo-detalle">
          <label for="notas">Notas internas <span class="nota-ayuda">Solo las ves tú</span></label>
          <textarea id="notas" v-model="notas" rows="3" maxlength="2000" placeholder="Ej.: llamada el 28/11, quiere tarta sin gluten"></textarea>
          <button v-if="notasCambiadas" type="button" class="boton-sec guardar-notas" :disabled="guardandoNotas" @click="guardarNotas(sel)">{{ guardandoNotas ? 'Guardando…' : 'Guardar notas' }}</button>
        </div>

        <div class="detalle-pie">
          <span>Recibida {{ haceCuanto(sel.creadaEn) }}</span>
          <button type="button" class="boton-peligro" @click="eliminar(sel)">Eliminar solicitud</button>
        </div>
      </aside>
    </div>
  </AdminMarco>
</template>

<style scoped>
.sin-margen { margin: 0; padding: 0; }
.buscar { display: flex; flex-direction: column; gap: 6px; font-size: 12px; font-weight: 600; flex: 0 1 300px; }
.buscar input { min-height: 44px; padding: 0 12px; border: 1px solid rgba(11,46,79,.22); border-radius: 3px; font: 15px 'Onest', sans-serif; color: var(--navy); background: #fff; }

.filtros { display: flex; flex-wrap: wrap; gap: 8px; }
.filtros button { min-height: 40px; padding: 0 14px; border: 1px solid rgba(11,46,79,.2); border-radius: 20px; background: #fff; color: var(--navy); font: 500 14px 'Onest', sans-serif; cursor: pointer; display: inline-flex; gap: 6px; align-items: center; }
.filtros button span { font-weight: 700; opacity: .75; }
.filtros button[aria-pressed='true'] { background: var(--night); border-color: var(--night); color: var(--cream); }

.zona { display: grid; grid-template-columns: minmax(0, 3fr) minmax(0, 2fr); gap: 24px; align-items: start; }
.grupos { display: flex; flex-direction: column; gap: 20px; }
.grupo { background: #fff; border: 1px solid rgba(11,46,79,.08); border-radius: 6px; overflow: hidden; }
.grupo h2 { margin: 0; display: flex; align-items: center; gap: 10px; padding: 14px 18px; background: var(--cream); border-bottom: 1px solid rgba(11,46,79,.08); font: 700 13px 'Onest', sans-serif; letter-spacing: .06em; }
.grupo-n { font-weight: 500; color: var(--muted); letter-spacing: 0; }
.punto { width: 10px; height: 10px; border-radius: 5px; }
.punto-nueva { background: var(--yellow); }
.punto-contactada { background: var(--aqua); }
.punto-confirmada { background: var(--night); }
.punto-realizada { background: #1e5b33; }
.punto-descartada { background: #a9b4bf; }
.grupo ul { list-style: none; margin: 0; padding: 0; }
.fila { display: flex; align-items: center; gap: 16px; width: 100%; padding: 12px 18px; border: 0; border-top: 1px solid rgba(11,46,79,.06); background: #fff; color: var(--navy); font: inherit; text-align: left; cursor: pointer; }
.grupo li:first-child .fila { border-top: 0; }
.fila:hover { background: #fbf8f2; }
.fila[aria-pressed='true'] { background: #f3eee5; }
.fecha { flex: 0 0 48px; display: flex; flex-direction: column; align-items: center; }
.fecha-dia { font: 400 22px/1 'Young Serif', serif; }
.fecha-mes { font-size: 10px; font-weight: 700; letter-spacing: .12em; color: var(--teal); margin-top: 3px; }
.fila-texto { flex: 1 1 auto; min-width: 0; display: flex; flex-direction: column; }
.fila-nombre { font-size: 15px; font-weight: 600; }
.fila-precio { margin-left: 8px; padding: 1px 6px; border-radius: 2px; background: #e4f1ec; color: var(--navy); font-size: 12px; font-weight: 600; }
.presupuesto { padding: 12px 14px; border: 1px solid rgba(26,127,134,.25); border-radius: 4px; background: #f4faf8; display: flex; flex-direction: column; gap: 8px; }
.presupuesto-titulo { margin: 0; font-size: 11px; font-weight: 700; letter-spacing: .14em; color: var(--teal); }
.presupuesto-datos { list-style: none; margin: 0; padding: 0; display: flex; flex-wrap: wrap; gap: 6px; }
.presupuesto-datos li { padding: 3px 8px; border-radius: 2px; background: #fff; border: 1px solid rgba(11,46,79,.12); font-size: 13px; }
.presupuesto-precio { margin: 0; font-size: 14px; }
.presupuesto-precio strong { font: 400 20px 'Young Serif', serif; }
.con-notas { margin-left: 6px; font-size: 12px; font-weight: 500; color: var(--teal); }
.fila-resumen { font-size: 13px; color: var(--muted); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.fila-cuando { flex: 0 0 auto; font-size: 12px; color: var(--muted); }

.detalle { position: sticky; top: 24px; display: flex; flex-direction: column; gap: 18px; }
.detalle-cabecera { display: flex; justify-content: space-between; gap: 12px; align-items: flex-start; }
.detalle-fecha { margin: 0; font-size: 11px; font-weight: 700; letter-spacing: .14em; color: var(--teal); }
.detalle h2 { margin: 6px 0 0; font: 400 26px/1.15 'Young Serif', serif; letter-spacing: -.02em; }
.detalle-meta { margin: 4px 0 0; font-size: 13px; color: var(--muted); }
.estado { flex: 0 0 auto; padding: 4px 8px; border-radius: 2px; font-size: 12px; font-weight: 700; }
.estado-nueva { background: var(--yellow); color: var(--night); }
.estado-contactada { background: #e4f1ec; color: var(--navy); }
.estado-confirmada { background: var(--night); color: var(--cream); }
.estado-realizada { background: #ddf2e3; color: #1e5b33; }
.estado-descartada { background: #ece9e2; color: #4b4a45; }
.mensaje { margin: 0; padding: 14px 16px; background: #f3eee5; border-radius: 4px; font-size: 14px; line-height: 1.6; white-space: pre-line; overflow-wrap: anywhere; }
.contacto { display: flex; flex-wrap: wrap; gap: 8px; }
.contacto a { min-height: 40px; display: inline-flex; align-items: center; padding: 0 14px; border: 1px solid rgba(11,46,79,.22); border-radius: 2px; background: #fff; color: var(--navy); font-size: 13px; font-weight: 600; text-decoration: none; overflow-wrap: anywhere; }
.contacto a:first-child { background: #ddf2e3; border-color: #ddf2e3; color: #1e5b33; }
.al-calendario { display: flex; flex-wrap: wrap; align-items: center; gap: 6px 12px; font-size: 13px; color: var(--muted); }
.al-calendario a, .al-calendario button { min-height: 36px; display: inline-flex; align-items: center; padding: 0; border: 0; background: none; color: var(--teal); font: 700 13px 'Onest', sans-serif; text-decoration: none; cursor: pointer; }
.al-calendario a:hover, .al-calendario button:hover { text-decoration: underline; }
.campo-detalle { display: flex; flex-direction: column; gap: 6px; font-size: 12px; font-weight: 600; }
.campo-detalle label { font-size: 12px; font-weight: 600; }
.campo-detalle select, .campo-detalle textarea { padding: 10px 12px; border: 1px solid rgba(11,46,79,.22); border-radius: 3px; font: 14px/1.5 'Onest', sans-serif; color: var(--navy); background: #fff; }
.campo-detalle select { min-height: 44px; padding: 0 10px; }
.campo-detalle textarea { resize: vertical; }
.nota-ayuda { font-weight: 400; color: var(--muted); margin-left: 6px; }
.guardar-notas { align-self: flex-start; }
.opinion { padding: 14px 16px; border-radius: 4px; background: #e4f1ec; display: flex; flex-direction: column; gap: 10px; }
.opinion-estado { margin: 0; font-size: 14px; font-weight: 600; }
.opinion-botones { display: flex; flex-wrap: wrap; gap: 8px; }
.boton-sol { min-height: 44px; padding: 0 16px; border: 0; border-radius: 2px; background: var(--yellow); color: var(--night); font: 700 14px 'Onest', sans-serif; cursor: pointer; }
.boton-sol:hover { background: #f7ce68; }
.opinion .boton-sec { min-height: 44px; }
.boton-sol:disabled, .opinion .boton-sec:disabled { opacity: .6; cursor: wait; }
.detalle-pie { display: flex; justify-content: space-between; align-items: center; gap: 12px; padding-top: 14px; border-top: 1px solid rgba(11,46,79,.08); font-size: 12px; color: var(--muted); }

.fila:focus-visible, .filtros button:focus-visible, .contacto a:focus-visible { outline: 3px solid var(--teal); outline-offset: -3px; }
@media (max-width: 900px) {
  .zona { grid-template-columns: 1fr; }
  .detalle { position: static; }
  .buscar { flex: 1 1 100%; }
}
</style>
