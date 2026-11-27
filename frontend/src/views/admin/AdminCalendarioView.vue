<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import { adminApi } from '../../services/auth'
import AdminMarco from '../../components/admin/AdminMarco.vue'
import { useNoIndexar } from './noIndexar'
import { FRANJAS, ESTADOS, isoDe, hoyIso, fechaLarga, fechaSinAnio, useAvisos } from './utilidades'

useNoIndexar()
const { aviso, avisoError, mostrar, manejar } = useAvisos('/admin/calendario')
const CODIGOS = {
  dia_ya_bloqueado: 'Ese día ya estaba bloqueado.',
  dia_de_fiesta_confirmada: 'Ese día lo ocupa una fiesta confirmada: cambia el estado de la solicitud para liberarlo.',
  fecha_pasada: 'No se puede bloquear un día pasado.',
  festivos_no_disponibles: 'No se han podido consultar los festivos oficiales ahora mismo. Inténtalo más tarde.'
}

const hoy = hoyIso()
const mes = ref(new Date(new Date().getFullYear(), new Date().getMonth(), 1))
const solicitudes = ref([])
const diasMes = ref([])      // días bloqueados del mes que se ve
const proximosBloqueos = ref([]) // bloqueos manuales de los próximos 12 meses
const selIso = ref(hoy)
const motivo = ref('')

// ---------- Festivos oficiales (nacionales y de Baleares) ----------
const festivos = reactive({}) // año -> [{ fecha, nombre }]
async function cargarFestivos(anio, { avisar = false } = {}) {
  if (festivos[anio]) return true
  try {
    festivos[anio] = await adminApi(`/festivos?anio=${anio}`)
    return true
  } catch (e) {
    if (avisar) await manejar(e, 'No se han podido cargar los festivos.', CODIGOS)
    return false // en el calendario, si no llegan, simplemente no se marcan
  }
}
const festivoDe = (iso) => festivos[iso.slice(0, 4)]?.find((f) => f.fecha === iso) ?? null

const tituloMes = computed(() => {
  const t = new Intl.DateTimeFormat('es-ES', { month: 'long', year: 'numeric' }).format(mes.value).replace(' de ', ' ')
  return t.charAt(0).toUpperCase() + t.slice(1)
})

// Rejilla de lunes a domingo que cubre el mes entero (5 o 6 semanas)
const celdas = computed(() => {
  const primero = mes.value
  const desplazamiento = (primero.getDay() + 6) % 7
  const inicio = new Date(primero.getFullYear(), primero.getMonth(), 1 - desplazamiento)
  const diasEnMes = new Date(primero.getFullYear(), primero.getMonth() + 1, 0).getDate()
  const total = Math.ceil((desplazamiento + diasEnMes) / 7) * 7
  return Array.from({ length: total }, (_, i) => {
    const d = new Date(inicio.getFullYear(), inicio.getMonth(), inicio.getDate() + i)
    const iso = isoDe(d)
    return { iso, n: d.getDate(), fuera: d.getMonth() !== primero.getMonth(), eventos: eventosDe(iso) }
  })
})
const rango = computed(() => ({ desde: celdas.value[0].iso, hasta: celdas.value[celdas.value.length - 1].iso }))

// Lo que pasa un día: fiestas y solicitudes (sin las descartadas) y bloqueos manuales
function eventosDe(iso) {
  const fiestas = solicitudes.value
    .filter((s) => s.fecha === iso && s.estado !== 'DESCARTADA')
    .map((s) => ({ clave: `s${s.id}`, tipo: ['CONFIRMADA', 'REALIZADA'].includes(s.estado) ? 'fiesta' : 'solicitud', texto: s.nombre, solicitud: s }))
  const bloqueo = diasMes.value.find((d) => d.fecha === iso && !d.solicitudId)
  const festivo = festivoDe(iso)
  return [
    ...(festivo ? [{ clave: `f${iso}`, tipo: 'festivo', texto: festivo.nombre }] : []),
    ...fiestas,
    ...(bloqueo ? [{ clave: `b${iso}`, tipo: 'bloqueo', texto: bloqueo.motivo || 'Bloqueado', bloqueo }] : [])
  ]
}
const seleccion = computed(() => ({ iso: selIso.value, eventos: eventosDe(selIso.value) }))
const ocupado = computed(() => seleccion.value.eventos.some((e) => e.tipo === 'fiesta' || e.tipo === 'bloqueo'))
// Si el día es festivo, el motivo del bloqueo se rellena con su nombre
watch(selIso, (iso) => { motivo.value = festivoDe(iso)?.nombre ?? '' })

async function cargarMes() {
  // Festivos de los años que cubre la rejilla (en diciembre se ve un trozo de enero)
  const anios = new Set([rango.value.desde.slice(0, 4), rango.value.hasta.slice(0, 4)])
  anios.forEach((a) => cargarFestivos(a))
  try {
    diasMes.value = await adminApi(`/dias-bloqueados?desde=${rango.value.desde}&hasta=${rango.value.hasta}`)
  } catch (e) { await manejar(e, 'No se ha podido cargar el calendario.') }
}
async function cargarBloqueos() {
  const fin = new Date(); fin.setFullYear(fin.getFullYear() + 1)
  try {
    proximosBloqueos.value = (await adminApi(`/dias-bloqueados?desde=${hoy}&hasta=${isoDe(fin)}`)).filter((d) => !d.solicitudId)
  } catch (e) { await manejar(e, 'No se han podido cargar los días bloqueados.') }
}
async function cargar() {
  try { solicitudes.value = await adminApi('/solicitudes') } catch (e) { await manejar(e, 'No se han podido cargar las solicitudes.') }
  await Promise.all([cargarMes(), cargarBloqueos()])
}

function moverMes(n) {
  mes.value = new Date(mes.value.getFullYear(), mes.value.getMonth() + n, 1)
  cargarMes()
}
function irAHoy() {
  mes.value = new Date(new Date().getFullYear(), new Date().getMonth(), 1)
  selIso.value = hoy
  cargarMes()
}

async function bloquear() {
  try {
    await adminApi('/dias-bloqueados', { method: 'POST', body: JSON.stringify({ fecha: selIso.value, motivo: motivo.value }) })
    mostrar(`${fechaLarga(selIso.value)} bloqueado.`)
    motivo.value = ''
    await Promise.all([cargarMes(), cargarBloqueos()])
  } catch (e) { await manejar(e, 'No se ha podido bloquear el día.', CODIGOS) }
}
async function liberar(fecha) {
  try {
    await adminApi(`/dias-bloqueados/${fecha}`, { method: 'DELETE' })
    mostrar(`${fechaLarga(fecha)} vuelve a estar libre.`)
    await Promise.all([cargarMes(), cargarBloqueos()])
  } catch (e) { await manejar(e, 'No se ha podido liberar el día.', CODIGOS) }
}

// ---------- Bloquear festivos de golpe ----------
const dialogoFestivos = ref(null)
const anioDialogo = ref(new Date().getFullYear())
const marcados = reactive({}) // fecha -> true/false
const bloqueando = ref(false)
const yaBloqueado = (fecha) => proximosBloqueos.value.some((d) => d.fecha === fecha)
  || solicitudes.value.some((s) => s.fecha === fecha && s.estado === 'CONFIRMADA')
const festivosDialogo = computed(() => (festivos[anioDialogo.value] ?? []).filter((f) => f.fecha >= hoy))
const aBloquear = computed(() => festivosDialogo.value.filter((f) => marcados[f.fecha] && !yaBloqueado(f.fecha)))

async function prepararDialogo(anio) {
  anioDialogo.value = anio
  if (!(await cargarFestivos(anio, { avisar: true }))) return false
  festivosDialogo.value.forEach((f) => { marcados[f.fecha] = !yaBloqueado(f.fecha) })
  return true
}
async function abrirFestivos() {
  if (await prepararDialogo(new Date().getFullYear())) dialogoFestivos.value.showModal()
}
async function bloquearFestivos() {
  bloqueando.value = true
  let hechos = 0
  for (const f of aBloquear.value) {
    try {
      await adminApi('/dias-bloqueados', { method: 'POST', body: JSON.stringify({ fecha: f.fecha, motivo: f.nombre }) })
      hechos++
    } catch (e) {
      if (e.status === 401) { await manejar(e, ''); break } // otros (ya bloqueado, ocupado) se saltan
    }
  }
  bloqueando.value = false
  dialogoFestivos.value.close()
  mostrar(hechos === 1 ? '1 festivo bloqueado.' : `${hechos} festivos bloqueados.`)
  await Promise.all([cargarMes(), cargarBloqueos()])
}

onMounted(cargar)
</script>

<template>
  <AdminMarco eyebrow="CALENDARIO" :titulo="tituloMes">
    <template #acciones>
      <div class="navegar">
        <button type="button" class="boton-sec" aria-label="Mes anterior" @click="moverMes(-1)">←</button>
        <button type="button" class="boton-sec" @click="irAHoy">Hoy</button>
        <button type="button" class="boton-sec" aria-label="Mes siguiente" @click="moverMes(1)">→</button>
      </div>
    </template>

    <p v-if="aviso" :class="['aviso', { 'aviso-error': avisoError }]" role="status">
      {{ aviso }} <button type="button" aria-label="Cerrar aviso" @click="aviso = ''">×</button>
    </p>

    <div class="zona">
      <section class="bloque mes" :aria-label="tituloMes">
        <div class="rejilla">
          <span v-for="d in ['LUN', 'MAR', 'MIÉ', 'JUE', 'VIE', 'SÁB', 'DOM']" :key="d" class="dia-semana" aria-hidden="true">{{ d }}</span>
          <button
            v-for="c in celdas" :key="c.iso" type="button"
            :class="['celda', { fuera: c.fuera, hoy: c.iso === hoy, pasado: c.iso < hoy }]"
            :aria-pressed="c.iso === selIso"
            :aria-label="`${fechaLarga(c.iso)}${c.eventos.length ? ': ' + c.eventos.map((e) => e.texto).join(', ') : ''}`"
            @click="selIso = c.iso"
          >
            <span class="celda-num">{{ c.n }}</span>
            <span v-for="e in c.eventos.slice(0, 2)" :key="e.clave" :class="['etiqueta', `etiqueta-${e.tipo}`]">{{ e.texto }}</span>
            <span v-if="c.eventos.length > 2" class="mas">+{{ c.eventos.length - 2 }}</span>
          </button>
        </div>
        <div class="leyenda">
          <span><i class="muestra etiqueta-fiesta"></i>Fiesta confirmada</span>
          <span><i class="muestra etiqueta-solicitud"></i>Solicitud pendiente</span>
          <span><i class="muestra etiqueta-bloqueo"></i>Día bloqueado</span>
          <span><i class="muestra etiqueta-festivo"></i>Festivo oficial</span>
        </div>
      </section>

      <aside class="lado">
        <section class="bloque" aria-labelledby="t-dia">
          <p class="mini-eyebrow">DÍA SELECCIONADO</p>
          <h2 id="t-dia">{{ fechaSinAnio(seleccion.iso) }}</h2>
          <ul v-if="seleccion.eventos.length" class="eventos">
            <li v-for="e in seleccion.eventos" :key="e.clave">
              <template v-if="e.tipo === 'festivo'">
                <span class="muestra etiqueta-festivo"></span>
                <span class="evento-texto"><strong>Festivo</strong> · {{ e.texto }}</span>
              </template>
              <template v-else-if="e.solicitud">
                <span :class="['muestra', `etiqueta-${e.tipo}`]"></span>
                <span class="evento-texto"><strong>{{ e.solicitud.nombre }}</strong> · {{ ESTADOS[e.solicitud.estado].singular }} · {{ FRANJAS[e.solicitud.franja].toLowerCase() }}</span>
                <RouterLink :to="{ path: '/admin/solicitudes', query: { id: e.solicitud.id } }" class="boton-sec enlace-boton">Ver ↗</RouterLink>
              </template>
              <template v-else>
                <span class="muestra etiqueta-bloqueo"></span>
                <span class="evento-texto"><strong>Bloqueado</strong>{{ e.bloqueo.motivo ? ` · ${e.bloqueo.motivo}` : '' }}</span>
                <button v-if="seleccion.iso >= hoy" type="button" class="boton-sec" @click="liberar(seleccion.iso)">Liberar</button>
              </template>
            </li>
          </ul>
          <p v-if="!ocupado && !seleccion.eventos.some((e) => e.solicitud)" class="libre">{{ seleccion.iso < hoy ? 'No hubo nada este día.' : 'Día libre: en la web aparece como disponible.' }}</p>

          <form v-if="!ocupado && seleccion.iso >= hoy" class="bloquear" @submit.prevent="bloquear">
            <label for="motivo">Motivo para bloquearlo <span>(opcional, solo lo ves tú)</span></label>
            <input id="motivo" v-model="motivo" type="text" maxlength="200" placeholder="Vacaciones" />
            <button type="submit" class="boton-sol">Bloquear este día</button>
          </form>
        </section>

        <section class="bloque" aria-labelledby="t-bloqueos">
          <h2 id="t-bloqueos" class="h2-pequeno">Días bloqueados</h2>
          <p class="ayuda-lado">Al confirmar una fiesta su día se bloquea solo. Para bloquear otro, púlsalo en el calendario.</p>
          <button type="button" class="boton-sec festivos-boton" @click="abrirFestivos">Bloquear festivos…</button>
          <p v-if="!proximosBloqueos.length" class="libre">No hay días bloqueados en los próximos 12 meses.</p>
          <ul v-else class="bloqueos">
            <li v-for="d in proximosBloqueos" :key="d.fecha">
              <span><strong>{{ fechaSinAnio(d.fecha) }}</strong>{{ d.motivo ? ` · ${d.motivo}` : '' }}</span>
              <button type="button" class="boton-sec" @click="liberar(d.fecha)">Liberar</button>
            </li>
          </ul>
        </section>
      </aside>
    </div>

    <dialog ref="dialogoFestivos" class="dialogo" aria-labelledby="t-festivos">
      <form class="dialogo-cuerpo" @submit.prevent="bloquearFestivos">
        <h2 id="t-festivos">Bloquear festivos</h2>
        <p class="ayuda-lado">Festivos nacionales y de Baleares. Los locales de cada pueblo bloquéalos a mano desde el calendario.</p>
        <div class="anios" role="group" aria-label="Año">
          <button v-for="a in [new Date().getFullYear(), new Date().getFullYear() + 1]" :key="a" type="button" class="boton-sec" :aria-pressed="anioDialogo === a" @click="prepararDialogo(a)">{{ a }}</button>
        </div>
        <p v-if="!festivosDialogo.length" class="libre">No quedan festivos este año.</p>
        <ul v-else class="lista-festivos">
          <li v-for="f in festivosDialogo" :key="f.fecha">
            <label :class="{ hecho: yaBloqueado(f.fecha) }">
              <input v-model="marcados[f.fecha]" type="checkbox" :disabled="yaBloqueado(f.fecha)" />
              <span><strong>{{ fechaSinAnio(f.fecha) }}</strong> · {{ f.nombre }}</span>
              <em v-if="yaBloqueado(f.fecha)">ya ocupado</em>
            </label>
          </li>
        </ul>
        <div class="dialogo-botones">
          <button type="button" class="boton-sec" @click="dialogoFestivos.close()">Cancelar</button>
          <button type="submit" class="boton-sol" :disabled="!aBloquear.length || bloqueando">{{ bloqueando ? 'Bloqueando…' : `Bloquear ${aBloquear.length} ${aBloquear.length === 1 ? 'día' : 'días'}` }}</button>
        </div>
      </form>
    </dialog>
  </AdminMarco>
</template>

<style scoped>
.navegar { display: flex; gap: 8px; }
.navegar .boton-sec { min-width: 44px; min-height: 44px; font-size: 15px; }
.zona { display: grid; grid-template-columns: minmax(0, 3fr) minmax(280px, 2fr); gap: 24px; align-items: start; }
.mes { padding: 16px; overflow-x: auto; }
.rejilla { display: grid; grid-template-columns: repeat(7, minmax(0, 1fr)); gap: 6px; min-width: 520px; }
.dia-semana { padding: 4px 8px 6px; font-size: 11px; font-weight: 700; letter-spacing: .12em; color: var(--muted); }
.celda { min-height: 92px; display: flex; flex-direction: column; align-items: stretch; gap: 4px; padding: 8px; border: 1px solid rgba(11,46,79,.08); border-radius: 4px; background: var(--cream); color: var(--navy); font: inherit; text-align: left; cursor: pointer; min-width: 0; }
.celda:hover { border-color: rgba(26,127,134,.5); }
.celda.fuera { background: transparent; color: #8a98a6; }
.celda.pasado:not(.fuera) .celda-num { color: #6b7d8e; }
.celda.hoy .celda-num { display: inline-flex; align-items: center; justify-content: center; width: 26px; height: 26px; margin: -3px 0 0 -3px; border-radius: 13px; background: var(--night); color: var(--cream); }
.celda[aria-pressed='true'] { border: 2px solid var(--teal); padding: 7px; }
.celda-num { font-size: 14px; font-weight: 600; align-self: flex-start; }
.etiqueta { padding: 3px 6px; border-radius: 2px; font-size: 11px; font-weight: 700; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.etiqueta-fiesta { background: var(--night); color: var(--cream); }
.etiqueta-solicitud { background: var(--yellow); color: var(--night); }
.etiqueta-bloqueo { background: var(--sand); color: var(--navy); }
.etiqueta-festivo { background: #e4f1ec; color: var(--navy); }
.mas { font-size: 11px; font-weight: 700; color: var(--muted); }
.leyenda { display: flex; flex-wrap: wrap; gap: 16px; padding: 14px 8px 4px; font-size: 12px; color: var(--muted); }
.leyenda span { display: inline-flex; align-items: center; gap: 6px; }
.muestra { flex: 0 0 12px; width: 12px; height: 12px; border-radius: 2px; display: inline-block; }
.muestra.etiqueta-bloqueo { border: 1px solid #d9c49b; box-sizing: border-box; }

.lado { display: flex; flex-direction: column; gap: 20px; }
.mini-eyebrow { margin: 0; font-size: 11px; font-weight: 700; letter-spacing: .18em; color: var(--teal); }
.lado h2 { margin: 6px 0 0; font-size: 22px; }
.h2-pequeno { font-size: 19px !important; margin: 0 !important; }
.eventos, .bloqueos { list-style: none; margin: 12px 0 0; padding: 0; display: flex; flex-direction: column; }
.eventos li, .bloqueos li { display: flex; align-items: center; gap: 10px; padding: 10px 0; border-top: 1px solid rgba(11,46,79,.08); font-size: 14px; }
.evento-texto, .bloqueos li > span { flex: 1 1 auto; min-width: 0; }
.enlace-boton { display: inline-flex; align-items: center; text-decoration: none; }
.libre { margin: 10px 0 0; font-size: 14px; color: var(--muted); }
.ayuda-lado { margin: 6px 0 4px; font-size: 13px; line-height: 1.5; color: var(--muted); }
.bloquear { margin-top: 14px; display: flex; flex-direction: column; gap: 8px; }
.bloquear label { font-size: 12px; font-weight: 600; }
.bloquear label span { font-weight: 400; color: var(--muted); }
.bloquear input { min-height: 44px; padding: 0 12px; border: 1px solid rgba(11,46,79,.22); border-radius: 3px; font: 15px 'Onest', sans-serif; color: var(--navy); }
.boton-sol { min-height: 44px; padding: 0 16px; border: 0; border-radius: 2px; background: var(--yellow); color: var(--night); font: 700 14px 'Onest', sans-serif; cursor: pointer; }
.boton-sol:hover { background: #f7ce68; }
.celda:focus-visible { outline: 3px solid var(--teal); outline-offset: 2px; }
.festivos-boton { margin-top: 10px; }
.dialogo { border: 0; border-radius: 6px; padding: 0; width: min(520px, 94vw); color: var(--navy); }
.dialogo::backdrop { background: rgba(7,33,58,.55); }
.dialogo-cuerpo { padding: 26px; display: flex; flex-direction: column; gap: 12px; background: var(--cream); }
.dialogo-cuerpo h2 { margin: 0; font-size: 24px; }
.anios { display: flex; gap: 8px; }
.anios [aria-pressed='true'] { background: var(--night); color: var(--cream); border-color: var(--night); }
.lista-festivos { list-style: none; margin: 0; padding: 0; max-height: 50vh; overflow-y: auto; border-top: 1px solid rgba(11,46,79,.08); }
.lista-festivos label { display: flex; align-items: center; gap: 10px; min-height: 44px; padding: 6px 2px; border-bottom: 1px solid rgba(11,46,79,.08); font-size: 14px; cursor: pointer; }
.lista-festivos input { width: 18px; height: 18px; accent-color: var(--teal); }
.lista-festivos span { flex: 1 1 auto; }
.lista-festivos em { font-size: 12px; font-style: normal; color: var(--muted); }
.lista-festivos .hecho { color: var(--muted); cursor: default; }
.dialogo-botones { display: flex; justify-content: flex-end; gap: 10px; flex-wrap: wrap; margin-top: 6px; }
.boton-sol:disabled { opacity: .55; cursor: not-allowed; }
@media (max-width: 900px) { .zona { grid-template-columns: 1fr; } }
</style>
