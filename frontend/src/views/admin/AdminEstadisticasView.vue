<script setup>
import { ref, computed, onMounted } from 'vue'
import { adminApi } from '../../services/auth'
import AdminMarco from '../../components/admin/AdminMarco.vue'
import GraficoBarras from '../../components/admin/GraficoBarras.vue'
import { useNoIndexar } from './noIndexar'
import { useAvisos, deIso, FRANJAS } from './utilidades'

useNoIndexar()
const { aviso, avisoError, manejar } = useAvisos('/admin/estadisticas')
const todas = ref([])
const cargando = ref(true)

// ---------- Filtro de periodo (por fecha en que llegó la solicitud): afecta a todo lo de abajo ----------
const PERIODOS = [
  { valor: '12m', texto: 'Últimos 12 meses' },
  { valor: 'anio', texto: `Este año (${new Date().getFullYear()})` },
  { valor: 'todo', texto: 'Desde el principio' }
]
const periodo = ref('12m')
const desde = computed(() => {
  const h = new Date()
  if (periodo.value === '12m') return new Date(h.getFullYear(), h.getMonth() - 11, 1)
  if (periodo.value === 'anio') return new Date(h.getFullYear(), 0, 1)
  return new Date(2000, 0, 1)
})
const solicitudes = computed(() => todas.value.filter((s) => new Date(s.creadaEn) >= desde.value))

const ADELANTE = ['CONFIRMADA', 'REALIZADA']
const fiestas = computed(() => solicitudes.value.filter((s) => ADELANTE.includes(s.estado)))
const decididas = computed(() => solicitudes.value.filter((s) => [...ADELANTE, 'DESCARTADA'].includes(s.estado)))
const media = (xs) => (xs.length ? Math.round(xs.reduce((a, b) => a + b, 0) / xs.length) : null)

// ---------- Cifras ----------
const tasa = computed(() => (decididas.value.length ? Math.round((fiestas.value.length / decididas.value.length) * 100) : null))
const mediaNinos = computed(() => media(solicitudes.value.map((s) => s.ninos).filter((n) => n)))
const mediaPrecio = computed(() => media(solicitudes.value.map((s) => s.precioAproximado).filter((p) => p !== null && p !== undefined)))

// ---------- Gráficos ----------
const MESES = ['Ene', 'Feb', 'Mar', 'Abr', 'May', 'Jun', 'Jul', 'Ago', 'Sep', 'Oct', 'Nov', 'Dic']
const DIAS = ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom']

// Solicitudes recibidas cada mes del periodo (como mucho los últimos 24)
const porMesRecibidas = computed(() => {
  const h = new Date()
  const primera = solicitudes.value.reduce((m, s) => Math.min(m, new Date(s.creadaEn).getTime()), h.getTime())
  let inicio = new Date(Math.max(desde.value.getTime(), primera))
  inicio = new Date(inicio.getFullYear(), inicio.getMonth(), 1)
  const tope = new Date(h.getFullYear(), h.getMonth() - 23, 1)
  if (inicio < tope) inicio = tope
  const meses = []
  for (let d = new Date(inicio); d <= h; d = new Date(d.getFullYear(), d.getMonth() + 1, 1)) {
    const de = solicitudes.value.filter((s) => { const c = new Date(s.creadaEn); return c.getFullYear() === d.getFullYear() && c.getMonth() === d.getMonth() })
    const adelante = de.filter((s) => ADELANTE.includes(s.estado)).length
    meses.push({
      etiqueta: `${MESES[d.getMonth()]}${d.getMonth() === 0 || meses.length === 0 ? ' ' + String(d.getFullYear()).slice(2) : ''}`,
      valor: de.length,
      detalle: `${adelante} ${adelante === 1 ? 'salió adelante' : 'salieron adelante'}`
    })
  }
  return meses
})

// Meses más fuertes: fiestas según el mes en que se celebran
const porMesFiesta = computed(() => MESES.map((m, i) => ({
  etiqueta: m, valor: fiestas.value.filter((s) => deIso(s.fecha).getMonth() === i).length
})))

const porDiaSemana = computed(() => DIAS.map((d, i) => ({
  etiqueta: d, valor: fiestas.value.filter((s) => (deIso(s.fecha).getDay() + 6) % 7 === i).length
})))

const servicios = computed(() => {
  const cuenta = {}
  solicitudes.value.forEach((s) => (s.servicios ? s.servicios.split(', ') : []).forEach((x) => { cuenta[x] = (cuenta[x] ?? 0) + 1 }))
  const total = solicitudes.value.filter((s) => s.servicios).length
  return Object.entries(cuenta).sort((a, b) => b[1] - a[1])
    .map(([etiqueta, valor]) => ({ etiqueta, valor, detalle: `${Math.round((valor / total) * 100)} % de las que marcaron algún servicio` }))
})

const franjas = computed(() => Object.keys(FRANJAS).map((k) => {
  const valor = solicitudes.value.filter((s) => s.franja === k).length
  return { etiqueta: FRANJAS[k], valor, detalle: solicitudes.value.length ? `${Math.round((valor / solicitudes.value.length) * 100)} % del total` : '' }
}))

onMounted(async () => {
  try { todas.value = await adminApi('/solicitudes') } catch (e) { await manejar(e, 'No se han podido cargar las estadísticas.') } finally { cargando.value = false }
})
</script>

<template>
  <AdminMarco eyebrow="ESTADÍSTICAS" titulo="Cómo va el negocio" subtitulo="Calculado con tus solicitudes. Las anonimizadas también cuentan (sin datos personales).">
    <p v-if="aviso" :class="['aviso', { 'aviso-error': avisoError }]" role="status">
      {{ aviso }} <button type="button" aria-label="Cerrar aviso" @click="aviso = ''">×</button>
    </p>

    <div class="periodo" role="group" aria-label="Periodo">
      <button v-for="p in PERIODOS" :key="p.valor" type="button" :aria-pressed="periodo === p.valor" @click="periodo = p.valor">{{ p.texto }}</button>
    </div>

    <p v-if="cargando" class="vacio">Cargando…</p>
    <div v-else-if="!solicitudes.length" class="bloque"><p class="vacio sin-margen">Todavía no hay solicitudes en este periodo.</p></div>

    <template v-else>
      <div class="cifras">
        <div class="cifra"><span class="cifra-eyebrow">SOLICITUDES</span><span class="cifra-num">{{ solicitudes.length }}</span><span class="cifra-texto">recibidas en el periodo</span></div>
        <div class="cifra"><span class="cifra-eyebrow">SALEN ADELANTE</span><span class="cifra-num">{{ tasa === null ? '—' : tasa + ' %' }}</span>
          <span class="cifra-texto">{{ decididas.length ? `${fiestas.length} de ${decididas.length} ya decididas (confirmadas o descartadas)` : 'Aún no hay ninguna decidida' }}</span></div>
        <div class="cifra"><span class="cifra-eyebrow">NIÑOS POR FIESTA</span><span class="cifra-num">{{ mediaNinos ?? '—' }}</span><span class="cifra-texto">de media, según lo que indican</span></div>
        <div class="cifra"><span class="cifra-eyebrow">PRECIO APROXIMADO</span><span class="cifra-num">{{ mediaPrecio === null ? '—' : mediaPrecio + ' €' }}</span><span class="cifra-texto">de media, con tus tarifas</span></div>
      </div>

      <section class="bloque" aria-labelledby="g-meses">
        <h2 id="g-meses">Solicitudes recibidas por mes</h2>
        <GraficoBarras :datos="porMesRecibidas" unidad="solicitudes" descripcion="Número de solicitudes recibidas cada mes del periodo" />
      </section>

      <div class="dos">
        <section class="bloque" aria-labelledby="g-temporada">
          <h2 id="g-temporada">Meses más fuertes</h2>
          <p class="ayuda">Fiestas confirmadas o realizadas, según el mes en que se celebran.</p>
          <GraficoBarras :datos="porMesFiesta" unidad="fiestas" descripcion="Fiestas por mes del año en que se celebran" />
        </section>
        <section class="bloque" aria-labelledby="g-dias">
          <h2 id="g-dias">Días de la semana</h2>
          <p class="ayuda">Qué días caen las fiestas confirmadas o realizadas.</p>
          <GraficoBarras :datos="porDiaSemana" unidad="fiestas" descripcion="Fiestas por día de la semana" />
        </section>
      </div>

      <div class="dos">
        <section class="bloque" aria-labelledby="g-servicios">
          <h2 id="g-servicios">Servicios más pedidos</h2>
          <p v-if="!servicios.length" class="vacio sin-margen">Todavía nadie ha marcado servicios. Aparecerán cuando publiques los precios y lleguen solicitudes.</p>
          <GraficoBarras v-else :datos="servicios" horizontal unidad="veces" descripcion="Servicios marcados en las solicitudes, de más a menos" />
        </section>
        <section class="bloque" aria-labelledby="g-franjas">
          <h2 id="g-franjas">Franjas</h2>
          <GraficoBarras :datos="franjas" horizontal unidad="solicitudes" descripcion="Solicitudes por franja horaria" />
        </section>
      </div>
    </template>
  </AdminMarco>
</template>

<style scoped>
.periodo { display: flex; flex-wrap: wrap; gap: 8px; }
.periodo button { min-height: 40px; padding: 0 14px; border: 1px solid rgba(11,46,79,.2); border-radius: 20px; background: #fff; color: var(--navy); font: 500 14px 'Onest', sans-serif; cursor: pointer; }
.periodo button[aria-pressed='true'] { background: var(--night); border-color: var(--night); color: var(--cream); }
.periodo button:focus-visible { outline: 3px solid var(--teal); outline-offset: 2px; }
.sin-margen { margin: 0; padding: 0; }
.cifras { display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 16px; }
.cifra { display: flex; flex-direction: column; gap: 4px; padding: 14px 18px; border-radius: 6px; background: #fff; border: 1px solid rgba(11,46,79,.08); }
.cifra-eyebrow { font-size: 11px; font-weight: 700; letter-spacing: .18em; color: var(--teal); }
.cifra-num { font: 400 30px/1 'Young Serif', serif; letter-spacing: -.03em; color: var(--navy); }
.cifra-texto { font-size: 13px; line-height: 1.45; color: var(--muted); }
.bloque { padding: 18px 22px; }
.bloque h2 { font-size: 19px; margin: 0 0 4px; }
.bloque .ayuda { margin: 0 0 4px; }
.dos { display: grid; grid-template-columns: repeat(auto-fit, minmax(340px, 1fr)); gap: 20px; align-items: start; }
</style>
