<script setup>
// Página de presupuesto: calendario de disponibilidad y formulario de solicitud.
// - Pide al backend los días ocupados de cada mes (fiestas, cierres y festivos) y los distingue.
// - Al elegir un día libre se abre el panel lateral con el formulario: franja, mensaje, contacto,
//   presupuesto orientativo (niños y servicios) y aceptación de la privacidad.
// - El precio que se ve es solo una guía: el servidor lo recalcula con sus tarifas.
// - Si el día se ocupa mientras tanto (409), recarga el mes y avisa.
// - Escucha los cambios del calendario en directo: si se libera o se ocupa un día, se ve al momento.
// - El «pendiente» de la familia se comprueba con su recibo: si se descarta o elimina, desaparece.
import { useEnlaces } from '../composables/enlaces'
import { ref, reactive, computed, watch, nextTick, onMounted, onUnmounted } from 'vue'
import { useI18n } from 'vue-i18n'
import estilos from '../assets/reserva.module.css'
import CabeceraSitio from '../components/layout/CabeceraSitio.vue'
import PiePagina from '../components/layout/PiePagina.vue'
import { obtenerDisponibilidad, enviarSolicitud, consultarSolicitud, CAMPO_FORMULARIO } from '../services/reservas'
import { obtenerPrecios } from '../services/contenido'
import { leerPendiente, guardarPendiente, olvidarPendiente } from '../services/pendiente'
import { enlaceWhatsapp } from '../data/sitio'

const { t, locale } = useI18n()
const intl = computed(() => (locale.value === 'ca' ? 'ca-ES' : 'es-ES'))
const MESES_MAXIMOS = 18 // igual que en el backend

// Fechas siempre como texto 'AAAA-MM-DD': así no hay líos de zona horaria
const dosCifras = (n) => String(n).padStart(2, '0')
const isoFecha = (a, m, d) => `${a}-${dosCifras(m + 1)}-${dosCifras(d)}`
const deIso = (iso) => { const [a, m, d] = iso.split('-').map(Number); return new Date(a, m - 1, d, 12) }
const mayuscula = (s) => s.charAt(0).toLocaleUpperCase(intl.value) + s.slice(1)

function hoyEnMenorca() {
  const partes = new Intl.DateTimeFormat('en-CA', { timeZone: 'Europe/Madrid', year: 'numeric', month: '2-digit', day: '2-digit' }).formatToParts(new Date())
  const v = Object.fromEntries(partes.map(({ type, value }) => [type, value]))
  return `${v.year}-${v.month}-${v.day}`
}

const fechaLarga = (iso) =>
  mayuscula(new Intl.DateTimeFormat(intl.value, { weekday: 'long', day: 'numeric', month: 'long' }).format(deIso(iso)).replace(',', ''))

const hoy = ref(hoyEnMenorca())
const mes = ref(new Date(Number(hoy.value.slice(0, 4)), Number(hoy.value.slice(5, 7)) - 1, 1))
const ocupadosPorMes = reactive({}) // '2026-12' -> Set de fechas
const cerradosPorMes = reactive({}) // '2026-12' -> { fecha: nombre del festivo o '' si es un cierre }
const cargando = ref(false)
const errorCarga = ref(false)
// El plan gratis de Render "duerme" el backend: la primera visita puede tardar ~1 minuto
const lento = ref(false)
// Solicitud enviada desde este navegador ({ fecha, recibo }). El día solo se pinta como «pendiente»
// cuando el servidor confirma que sigue en pie: si la organizadora la descarta o la elimina, desaparece.
const guardada = ref(leerPendiente())
const fechaPendiente = ref(null)
async function comprobarPendiente() {
  const p = guardada.value
  if (!p) { fechaPendiente.value = null; return }
  if (hoy.value && p.fecha <= hoy.value) { // la fiesta ya pasó: no hay nada que comprobar
    olvidarPendiente()
    guardada.value = null
    fechaPendiente.value = null
    return
  }
  try {
    fechaPendiente.value = (await consultarSolicitud(p.recibo)) ? p.fecha : null
  } catch {
    // Sin conexión: se mantiene lo último que se sabía
  }
}

const anio = computed(() => mes.value.getFullYear())
const indiceMes = computed(() => mes.value.getMonth())
const claveMes = computed(() => `${anio.value}-${dosCifras(indiceMes.value + 1)}`)
const ocupados = computed(() => ocupadosPorMes[claveMes.value] ?? new Set())
const cerrados = computed(() => cerradosPorMes[claveMes.value] ?? {})

const nombreMes = computed(() =>
  mayuscula(new Intl.DateTimeFormat(intl.value, { month: 'long', year: 'numeric' }).format(mes.value))
)

// Lunes a domingo (el 1 de enero de 2024 fue lunes)
const diasSemana = computed(() =>
  Array.from({ length: 7 }, (_, i) => {
    const d = new Date(2024, 0, 1 + i)
    return {
      corto: new Intl.DateTimeFormat(intl.value, { weekday: 'narrow' }).format(d).toLocaleUpperCase(intl.value),
      largo: new Intl.DateTimeFormat(intl.value, { weekday: 'long' }).format(d)
    }
  })
)

const semanas = computed(() => {
  const primerDia = (new Date(anio.value, indiceMes.value, 1).getDay() + 6) % 7
  const diasMes = new Date(anio.value, indiceMes.value + 1, 0).getDate()
  const celdas = Math.ceil((primerDia + diasMes) / 7) * 7
  return Array.from({ length: celdas / 7 }, (_, s) =>
    Array.from({ length: 7 }, (_, d) => {
      const dia = s * 7 + d - primerDia + 1
      return dia > 0 && dia <= diasMes ? infoDia(dia) : null
    })
  )
})

function infoDia(dia) {
  const iso = isoFecha(anio.value, indiceMes.value, dia)
  // Hoy ya no se puede reservar (el backend exige fecha futura)
  const pasado = iso <= hoy.value
  const ocupado = ocupados.value.has(iso)
  // Cerrado: vacaciones u otro cierre; festivo: festivo oficial. El resto de ocupados son fiestas reservadas.
  const festivo = !pasado && ocupado ? cerrados.value[iso] : undefined
  const cerrado = festivo !== undefined
  const pendiente = !pasado && !ocupado && fechaPendiente.value === iso
  const estado = pasado ? 'pasado' : cerrado ? (festivo ? 'festivo' : 'cerrado') : ocupado ? 'ocupado' : pendiente ? 'pendiente' : 'libre'
  return {
    dia, iso, pasado, ocupado, pendiente,
    textoCerrado: cerrado ? (festivo ? t('reserva.festivo') : t('reserva.cerrado')) : '',
    esHoy: iso === hoy.value,
    deshabilitado: pasado || ocupado,
    clase: [estilos.dayButton, pasado && estilos.dayButtonPast, ocupado && estilos.dayButtonBusy, cerrado && estilos.dayButtonClosed, pendiente && estilos.dayButtonPending],
    etiqueta: t('reserva.estadoDia', { dia: fechaLarga(iso), estado: festivo ? `${t('reserva.estados.festivo')} (${festivo})` : t(`reserva.estados.${estado}`) })
  }
}

const mesActual = computed(() => new Date(Number(hoy.value.slice(0, 4)), Number(hoy.value.slice(5, 7)) - 1, 1))
const puedeRetroceder = computed(() => mes.value > mesActual.value)
const puedeAvanzar = computed(() => {
  const limite = new Date(mesActual.value.getFullYear(), mesActual.value.getMonth() + MESES_MAXIMOS, 1)
  return mes.value < limite
})
const cambiarMes = (n) => { mes.value = new Date(anio.value, indiceMes.value + n, 1) }

async function cargarMes(forzar = false) {
  const clave = claveMes.value
  if (!forzar && ocupadosPorMes[clave]) return
  cargando.value = true
  errorCarga.value = false
  const aviso = setTimeout(() => { lento.value = true }, 3000)
  try {
    const datos = await obtenerDisponibilidad(clave)
    ocupadosPorMes[clave] = new Set(datos.ocupados)
    cerradosPorMes[clave] = Object.fromEntries((datos.cerrados ?? []).map((c) => [c.fecha, c.festivo ?? '']))
    hoy.value = datos.hoy // la fecha de "hoy" manda la del servidor
  } catch {
    errorCarga.value = true
  } finally {
    clearTimeout(aviso)
    lento.value = false
    cargando.value = false
  }
}
watch(claveMes, () => cargarMes(), { immediate: true })

// Si el visitante vuelve a esta pestaña tras un rato, refrescamos: puede que se hayan ocupado días
function alVolver() {
  if (document.visibilityState !== 'visible') return
  Object.keys(ocupadosPorMes).forEach((k) => delete ocupadosPorMes[k])
  Object.keys(cerradosPorMes).forEach((k) => delete cerradosPorMes[k])
  cargarMes(true)
  comprobarPendiente()
}
onMounted(() => document.addEventListener('visibilitychange', alVolver))
onMounted(comprobarPendiente)
onUnmounted(() => document.removeEventListener('visibilitychange', alVolver))

// Avisos en directo: si la organizadora libera o bloquea un día (por ejemplo, cancela una fiesta),
// el mes afectado se vuelve a pedir y el calendario cambia sin recargar la página.
// EventSource reconecta solo si se corta. Es público y solo recibe el mes (AAAA-MM).
let fuenteCalendario = null
function alCambiarCalendario(evento) {
  const clave = evento.data
  if (!ocupadosPorMes[clave]) return
  if (clave !== claveMes.value) {
    delete ocupadosPorMes[clave]
    delete cerradosPorMes[clave]
    return
  }
  cargarMes(true).then(() => {
    // Si tenía abierto el formulario de un día que acaba de ocuparse, se le avisa antes de que lo envíe
    if (fechaElegida.value && !exito.value && ocupados.value.has(fechaElegida.value)) {
      errores.fecha = t('reserva.errores.diaOcupado')
    }
  })
}
onMounted(() => {
  if (typeof EventSource === 'undefined') return
  fuenteCalendario = new EventSource(`${import.meta.env.VITE_API_URL ?? ''}/api/public/disponibilidad/eventos`)
  fuenteCalendario.addEventListener('calendario', alCambiarCalendario)
  // Una solicitud cambió o se eliminó: si es la nuestra, el «pendiente» se quita (o vuelve) al momento
  fuenteCalendario.addEventListener('solicitudes', () => { if (guardada.value) comprobarPendiente() })
})
onUnmounted(() => fuenteCalendario?.close())

const dialogo = ref(null)
const botonCerrar = ref(null)
let disparador = null

const fechaElegida = ref(null)
const exito = ref(false)
const enviando = ref(false)
const errorGeneral = ref('')
const errores = reactive({})
const form = reactive({ franja: '', descripcion: '', nombre: '', contacto: '', privacidad: false, web: '', ninos: '', extras: [] })

// Precio orientativo: solo si la organizadora ha publicado precios en el panel
const precios = ref(null)
onMounted(async () => {
  try { const p = await obtenerPrecios(); precios.value = p.publicados ? p : null } catch { precios.value = null }
})
const BASE_FRANJA = { manana: 'manana', tarde: 'tarde', completo: 'diaCompleto' }
const nombreExtra = (e) => (locale.value === 'ca' ? e.nombreCa : e.nombreEs)
// Precio = base de la franja (si la hay) + servicios elegidos (fijos, o por niño × número de niños)
const ninosNumero = computed(() => Math.max(0, Math.min(200, Number(form.ninos) || 0)))
const hayPorNino = computed(() => form.extras.some((i) => precios.value?.extras[i]?.porNino))
const estimacion = computed(() => {
  const p = precios.value
  if (!p || !form.franja) return null
  const base = p[BASE_FRANJA[form.franja]] ?? 0
  const servicios = form.extras.reduce((t, i) => {
    const e = p.extras[i]
    return t + (e ? e.precio * (e.porNino ? ninosNumero.value : 1) : 0)
  }, 0)
  if (!base && !form.extras.length) return null
  if (hayPorNino.value && !ninosNumero.value) return { faltanNinos: true }
  return { total: base + servicios }
})
const precioServicio = (e) => (e.porNino ? t('reserva.estimacion.porNino', { precio: e.precio }) : `+${e.precio} €`)

const franjas = ['manana', 'tarde', 'completo']
const whatsappDia = computed(() =>
  fechaElegida.value
    ? enlaceWhatsapp(t('reserva.whatsappMensaje', { fecha: fechaLarga(fechaElegida.value).toLocaleLowerCase(intl.value) }))
    : enlaceWhatsapp()
)

function limpiarErrores() { Object.keys(errores).forEach((k) => delete errores[k]) }

function abrir(dia, evento) {
  disparador = evento.currentTarget
  fechaElegida.value = dia.iso
  Object.assign(form, { franja: '', descripcion: '', nombre: '', contacto: '', privacidad: false, web: '', ninos: '', extras: [] })
  limpiarErrores()
  errorGeneral.value = ''
  exito.value = dia.pendiente
  dialogo.value.showModal()
  nextTick(() => botonCerrar.value?.focus())
}

function cerrar() { dialogo.value?.close() }

function elegirFranja(f) {
  form.franja = f
  delete errores.franja
}

function alCerrar() {
  fechaElegida.value = null
  disparador?.focus() // el foco vuelve al día que se pulsó
}

function validar() {
  limpiarErrores()
  const c = form.contacto.trim()
  const cifras = c.replace(/\D/g, '').length
  const emailOk = /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(c) && c.length <= 254
  const telefonoOk = /^[+0-9 ()-]{6,20}$/.test(c) && cifras >= 8 && cifras <= 15
  const descripcion = form.descripcion.trim().length
  const nombre = form.nombre.trim().length

  if (!form.franja) errores.franja = t('reserva.errores.franja')
  if (descripcion < 8 || descripcion > 1200) errores.descripcion = t('reserva.errores.descripcion')
  if (nombre < 2 || nombre > 100) errores.nombre = t('reserva.errores.nombre')
  if (!c || !(c.includes('@') ? emailOk : telefonoOk)) errores.contacto = t('reserva.errores.contacto')
  if (!form.privacidad) errores.privacidad = t('reserva.errores.privacidad')
  return Object.keys(errores).length === 0
}

const ID_CAMPO = { franja: 'campo-franja', descripcion: 'campo-descripcion', nombre: 'campo-nombre', contacto: 'campo-contacto', privacidad: 'campo-privacidad' }
function enfocarPrimerError() {
  const primero = Object.keys(ID_CAMPO).find((k) => errores[k])
  if (primero) nextTick(() => document.getElementById(ID_CAMPO[primero])?.focus())
}

async function enviar() {
  errorGeneral.value = ''
  if (!validar()) { enfocarPrimerError(); return }

  enviando.value = true
  try {
    const { recibo } = await enviarSolicitud({
      fecha: fechaElegida.value, ...form, idioma: locale.value,
      ninos: precios.value ? ninosNumero.value || null : null,
      servicios: precios.value ? form.extras.map((i) => precios.value.extras[i]?.nombreEs).filter(Boolean) : []
    })
    fechaPendiente.value = fechaElegida.value
    if (recibo) {
      guardada.value = { fecha: fechaElegida.value, recibo }
      guardarPendiente(fechaElegida.value, recibo)
    }
    exito.value = true
  } catch (e) {
    if (e.status === 409) {
      errores.fecha = t('reserva.errores.diaOcupado')
      cargarMes(true) // refrescamos: alguien lo ha ocupado
    } else if (e.status === 429) {
      errorGeneral.value = t('reserva.errores.demasiadas')
    } else if (e.status === 400 && e.datos?.campos) {
      for (const campoApi of Object.keys(e.datos.campos)) {
        const campo = CAMPO_FORMULARIO[campoApi]
        if (campo === 'fecha') errores.fecha = t('reserva.errores.fecha')
        else if (campo) errores[campo] = t(`reserva.errores.${campo}`)
      }
      if (!Object.keys(errores).length) errorGeneral.value = t('reserva.errores.general')
      enfocarPrimerError()
    } else {
      errorGeneral.value = t('reserva.errores.general')
    }
  } finally {
    enviando.value = false
  }
}

watch(locale, () => { document.title = t('reserva.tituloPagina') }, { immediate: true })
const { enlace } = useEnlaces()
</script>

<template>
  <CabeceraSitio />
  <main id="inicio-presupuesto" :class="estilos.page">
    <div :class="estilos.content">
      <section :class="estilos.intro" aria-labelledby="titulo-reserva">
        <p :class="estilos.kicker">{{ t('reserva.antetitulo') }}</p>
        <h1 id="titulo-reserva" :class="estilos.heading">{{ t('reserva.titulo') }}</h1>
        <p :class="estilos.subtitle">{{ t('reserva.subtitulo') }}</p>
      </section>

      <section :class="estilos.calendarCard" :aria-label="t('reserva.calendario')" :aria-busy="cargando">
        <div :class="estilos.calendarHeading">
          <h2 :class="estilos.monthTitle" aria-live="polite">{{ nombreMes }}</h2>
          <div :class="estilos.monthControls">
            <button :class="estilos.monthButton" type="button" :aria-label="t('reserva.mesAnterior')" :disabled="!puedeRetroceder" @click="cambiarMes(-1)">‹</button>
            <button :class="estilos.monthButton" type="button" :aria-label="t('reserva.mesSiguiente')" :disabled="!puedeAvanzar" @click="cambiarMes(1)">›</button>
          </div>
        </div>

        <p v-if="lento" class="aviso-lento" role="status">{{ t('reserva.despertando') }}</p>
        <p v-if="errorCarga" :class="estilos.formError" role="alert">
          {{ t('reserva.errorCarga') }}
          <button type="button" class="reintentar" @click="cargarMes(true)">{{ t('reserva.reintentar') }}</button>
        </p>

        <div :class="estilos.gridScroller">
          <table :class="estilos.calendarTable" :aria-label="t('reserva.disponibilidadDe', { mes: nombreMes })">
            <thead>
              <tr><th v-for="d in diasSemana" :key="d.largo" scope="col" :abbr="d.largo">{{ d.corto }}</th></tr>
            </thead>
            <tbody>
              <tr v-for="(semana, s) in semanas" :key="`${claveMes}-${s}`">
                <template v-for="(dia, d) in semana" :key="dia ? dia.iso : `vacio-${s}-${d}`">
                  <td v-if="!dia" :class="estilos.emptyDay" aria-hidden="true" />
                  <td v-else>
                    <button
                      :class="dia.clase"
                      type="button"
                      :disabled="dia.deshabilitado || cargando || errorCarga"
                      :aria-label="dia.etiqueta"
                      :aria-current="dia.esHoy ? 'date' : undefined"
                      @click="abrir(dia, $event)"
                    >
                      <span :class="estilos.dayNumber">{{ dia.dia }}</span>
                      <span v-if="dia.esHoy" :class="estilos.todayDot" aria-hidden="true" />
                      <span v-if="dia.pendiente" :class="estilos.dayState">{{ t('reserva.pendiente') }}</span>
                      <span v-else-if="dia.textoCerrado" :class="estilos.dayState" aria-hidden="true">{{ dia.textoCerrado }}</span>
                    </button>
                  </td>
                </template>
              </tr>
            </tbody>
          </table>
        </div>

        <div :class="estilos.legend" role="group" :aria-label="t('reserva.leyenda.titulo')">
          <span :class="estilos.legendItem"><i :class="estilos.legendSwatch" aria-hidden="true" /> {{ t('reserva.leyenda.libre') }}</span>
          <span :class="estilos.legendItem"><i :class="[estilos.legendSwatch, estilos.legendBusy]" aria-hidden="true" /><span>{{ t('reserva.leyenda.ocupado') }} (<span :class="estilos.legendStrike">{{ t('reserva.leyenda.tachado') }}</span>)</span></span>
          <span :class="estilos.legendItem"><i :class="[estilos.legendSwatch, estilos.legendClosed]" aria-hidden="true" /> {{ t('reserva.leyenda.cerrado') }}</span>
          <span :class="estilos.legendItem"><i :class="[estilos.legendSwatch, estilos.legendPending]" aria-hidden="true" /> {{ t('reserva.leyenda.pendiente') }}</span>
        </div>
        <p :class="estilos.calendarHint">{{ t('reserva.pista') }}</p>
      </section>
    </div>
  </main>
  <PiePagina />

  <dialog ref="dialogo" :class="estilos.dialog" aria-labelledby="titulo-dialogo" @close="alCerrar">
    <div v-if="fechaElegida" :class="estilos.dialogInner">
      <button ref="botonCerrar" :class="estilos.closeButton" type="button" :aria-label="t('reserva.cerrar')" @click="cerrar">×</button>
      <p v-if="errores.fecha" :class="estilos.error" role="alert">{{ errores.fecha }}</p>

      <section v-if="exito" :class="estilos.success" aria-live="polite">
        <span :class="estilos.successMark" aria-hidden="true">✓</span>
        <p :class="estilos.dialogKicker">{{ t('reserva.exito.antetitulo') }}</p>
        <h2 id="titulo-dialogo" :class="estilos.successHeading">{{ t('reserva.exito.titulo') }}</h2>
        <p :class="estilos.successText">{{ t('reserva.exito.texto') }}</p>
        <span :class="estilos.successDate">{{ fechaLarga(fechaElegida) }}</span>
      </section>

      <template v-else>
        <p :class="estilos.dialogKicker">{{ t('reserva.hablame') }}</p>
        <h2 id="titulo-dialogo" :class="estilos.dialogHeading">{{ fechaLarga(fechaElegida) }}</h2>

        <form :class="estilos.dialogForm" novalidate @submit.prevent="enviar">
          <!-- Campo trampa: invisible para personas; si un bot lo rellena, el backend lo descarta -->
          <div :class="estilos.trap" aria-hidden="true">
            <label for="campo-web">{{ t('reserva.trampa') }}</label>
            <input id="campo-web" v-model="form.web" name="web" tabindex="-1" autocomplete="off" />
          </div>

          <fieldset :class="estilos.timeField">
            <legend :class="estilos.timeLegend">{{ t('reserva.franja.titulo') }}<span :class="estilos.required" aria-hidden="true">*</span></legend>
            <div id="campo-franja" :class="estilos.segments" role="group" tabindex="-1" :aria-label="t('reserva.franja.grupo')" :aria-describedby="errores.franja ? 'error-franja' : undefined">
              <button
                v-for="f in franjas"
                :key="f"
                type="button"
                :class="[estilos.segmentButton, form.franja === f && estilos.segmentButtonSelected]"
                :aria-pressed="form.franja === f"
                @click="elegirFranja(f)"
              >{{ t(`reserva.franja.${f}`) }}</button>
            </div>
            <p v-if="errores.franja" id="error-franja" :class="estilos.error" role="alert">{{ errores.franja }}</p>
          </fieldset>

          <div v-if="precios" :class="estilos.estimacion">
            <fieldset v-if="precios.extras.length" :class="estilos.extrasCampo">
              <legend :class="estilos.fieldLabel">{{ t('reserva.estimacion.extras') }} <span :class="estilos.etiquetaAprox">{{ t('reserva.estimacion.aproximados') }}</span></legend>
              <div :class="estilos.extrasRejilla">
                <label v-for="(e, i) in precios.extras" :key="i" :class="estilos.extraOpcion">
                  <input v-model="form.extras" type="checkbox" :value="i" /> {{ nombreExtra(e) }} <span>{{ precioServicio(e) }}</span>
                </label>
              </div>
            </fieldset>
            <div :class="[estilos.field, estilos.campoNinos]">
              <label :class="estilos.fieldLabel" for="campo-ninos">{{ t('reserva.estimacion.ninos') }}</label>
              <input id="campo-ninos" v-model="form.ninos" :class="estilos.input" type="number" min="1" max="200" inputmode="numeric" />
            </div>
            <p :class="estilos.estimacionTotal" aria-live="polite">
              <template v-if="!estimacion">{{ t('reserva.estimacion.elige') }}</template>
              <template v-else-if="estimacion.faltanNinos">{{ t('reserva.estimacion.faltanNinos') }}</template>
              <template v-else>{{ t('reserva.estimacion.titulo') }}: <strong>{{ t('reserva.estimacion.desde', { precio: estimacion.total }) }}</strong></template>
            </p>
            <p :class="estilos.helper">{{ t('reserva.estimacion.nota') }}</p>
          </div>

          <div :class="estilos.field">
            <label :class="estilos.fieldLabel" for="campo-descripcion">{{ t('reserva.descripcion.label') }}<span :class="estilos.required" aria-hidden="true">*</span></label>
            <textarea
              id="campo-descripcion"
              v-model="form.descripcion"
              :class="estilos.textarea"
              :placeholder="t('reserva.descripcion.placeholder')"
              maxlength="1200"
              required
              :aria-invalid="Boolean(errores.descripcion)"
              :aria-describedby="errores.descripcion ? 'error-descripcion' : undefined"
            />
            <p v-if="errores.descripcion" id="error-descripcion" :class="estilos.error" role="alert">{{ errores.descripcion }}</p>
          </div>

          <div :class="estilos.fieldRow">
          <div :class="estilos.field">
            <label :class="estilos.fieldLabel" for="campo-nombre">{{ t('reserva.nombre') }}<span :class="estilos.required" aria-hidden="true">*</span></label>
            <input
              id="campo-nombre"
              v-model="form.nombre"
              :class="estilos.input"
              type="text"
              autocomplete="name"
              maxlength="100"
              required
              :aria-invalid="Boolean(errores.nombre)"
              :aria-describedby="errores.nombre ? 'error-nombre' : undefined"
            />
            <p v-if="errores.nombre" id="error-nombre" :class="estilos.error" role="alert">{{ errores.nombre }}</p>
          </div>

          <div :class="estilos.field">
            <label :class="estilos.fieldLabel" for="campo-contacto">{{ t('reserva.contacto.label') }}<span :class="estilos.required" aria-hidden="true">*</span></label>
            <input
              id="campo-contacto"
              v-model="form.contacto"
              :class="estilos.input"
              type="text"
              autocomplete="email"
              maxlength="254"
              required
              :aria-invalid="Boolean(errores.contacto)"
              :aria-describedby="errores.contacto ? 'error-contacto ayuda-contacto' : 'ayuda-contacto'"
            />
            <p id="ayuda-contacto" :class="estilos.helper">{{ t('reserva.contacto.ayuda') }}</p>
            <p v-if="errores.contacto" id="error-contacto" :class="estilos.error" role="alert">{{ errores.contacto }}</p>
          </div>
          </div>

          <div>
            <div :class="estilos.privacyRow">
              <input
                id="campo-privacidad"
                v-model="form.privacidad"
                :class="estilos.checkbox"
                type="checkbox"
                required
                :aria-invalid="Boolean(errores.privacidad)"
                :aria-describedby="errores.privacidad ? 'error-privacidad' : undefined"
              />
              <label for="campo-privacidad">{{ t('reserva.privacidadAntes') }} <RouterLink :to="enlace('privacidad')" target="_blank" rel="noopener noreferrer">{{ t('reserva.privacidadEnlace') }}</RouterLink>.</label>
            </div>
            <p v-if="errores.privacidad" id="error-privacidad" :class="estilos.error" role="alert">{{ errores.privacidad }}</p>
          </div>

          <p :class="estilos.requiredNote"><span :class="estilos.required" aria-hidden="true">*</span> {{ t('reserva.obligatorios') }}</p>
          <p v-if="errorGeneral" :class="estilos.formError" role="alert">{{ errorGeneral }}</p>
          <button :class="estilos.submitButton" type="submit" :disabled="enviando">{{ enviando ? t('reserva.enviando') : t('reserva.enviar') }}</button>
          <a :class="estilos.whatsappButton" :href="whatsappDia" target="_blank" rel="noopener noreferrer">{{ t('reserva.whatsapp') }} <span aria-hidden="true">↗</span></a>
        </form>
      </template>
    </div>
  </dialog>
</template>

<style scoped>
.aviso-lento { margin: 0 0 12px; font-size: 13px; color: var(--muted); }
.reintentar { margin-left: 8px; border: 0; background: none; color: inherit; font: inherit; font-weight: 700; text-decoration: underline; cursor: pointer; }
</style>
