<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { adminApi } from '../../services/auth'
import AdminMarco from '../../components/admin/AdminMarco.vue'
import { useNoIndexar } from './noIndexar'

useNoIndexar()
const router = useRouter()

// Mismo orden y nombres que TipoEvento.java. «ataque»: lo que conviene mirar con lupa.
const TIPOS = {
  LOGIN_FALLIDO: { texto: 'Login fallido', ataque: true },
  LIMITE_SUPERADO: { texto: 'Límite de intentos superado', ataque: true },
  TOKEN_FALSO: { texto: 'Sesión falsificada', ataque: true },
  ENLACE_RECUPERACION_INVALIDO: { texto: 'Enlace de recuperación no válido', ataque: true },
  EVENTOS_DESCARTADOS: { texto: 'Avalancha de eventos', ataque: true },
  ERROR_APLICACION: { texto: 'Error de la aplicación', ataque: false },
  RUTA_NO_PERMITIDA: { texto: 'Ruta no permitida (escáner)', ataque: false },
  TOKEN_CADUCADO: { texto: 'Sesión caducada', ataque: false }
}
const PERIODOS = [{ dias: 1, texto: '24 horas' }, { dias: 7, texto: '7 días' }, { dias: 30, texto: '30 días' }, { dias: 365, texto: '12 meses' }]

const dias = ref(7)
const filtro = ref('')
const informe = ref(null)
const cargando = ref(true)
const error = ref('')

async function cargar() {
  cargando.value = true
  error.value = ''
  try {
    informe.value = await adminApi(`/seguridad?dias=${dias.value}`)
  } catch (e) {
    if (e.status === 401) return router.replace({ path: '/admin/login', query: { volver: '/admin/seguridad' } })
    error.value = 'No se han podido cargar los eventos. Inténtalo de nuevo en un momento.'
  } finally {
    cargando.value = false
  }
}
onMounted(cargar)
watch(dias, () => { filtro.value = ''; cargar() })

const total = (mapa, tipo) => mapa?.[tipo] ?? 0
const sospechosos24h = computed(() => Object.entries(TIPOS)
  .filter(([, t]) => t.ataque).reduce((s, [k]) => s + total(informe.value?.ultimas24h, k), 0))
const errores24h = computed(() => total(informe.value?.ultimas24h, 'ERROR_APLICACION'))
const resumen = computed(() => ['LOGIN_FALLIDO', 'LIMITE_SUPERADO', 'TOKEN_FALSO', 'ERROR_APLICACION', 'RUTA_NO_PERMITIDA']
  .map((k) => ({ tipo: k, texto: TIPOS[k].texto, valor: total(informe.value?.ultimas24h, k) })))
const tiposConEventos = computed(() => Object.keys(TIPOS).filter((k) => total(informe.value?.periodo, k) > 0))
const visibles = computed(() => (informe.value?.eventos ?? []).filter((e) => !filtro.value || e.tipo === filtro.value))

const fmt = new Intl.DateTimeFormat('es-ES', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })
const momento = (i) => fmt.format(new Date(i))
const numero = (n) => n.toLocaleString('es-ES')
</script>

<template>
  <AdminMarco eyebrow="SEGURIDAD" titulo="Seguridad" subtitulo="Intentos bloqueados, accesos sospechosos y errores">
    <div class="cuerpo">
      <section class="bloque" aria-labelledby="titulo-estado">
        <h2 id="titulo-estado">Últimas 24 horas</h2>
        <p v-if="cargando && !informe" class="vacio">Cargando…</p>
        <template v-else-if="informe">
          <p :class="['estado', { atencion: sospechosos24h > 0 || errores24h > 0 }]" role="status">
            <template v-if="sospechosos24h === 0 && errores24h === 0">Todo tranquilo: ningún intento sospechoso ni error.</template>
            <template v-else>
              <span v-if="sospechosos24h">{{ numero(sospechosos24h) }} {{ sospechosos24h === 1 ? 'intento sospechoso frenado' : 'intentos sospechosos frenados' }}. </span>
              <span v-if="errores24h">{{ numero(errores24h) }} {{ errores24h === 1 ? 'error' : 'errores' }} de la aplicación.</span>
            </template>
          </p>
          <dl class="resumen">
            <div v-for="r in resumen" :key="r.tipo">
              <dt>{{ r.texto }}</dt>
              <dd>{{ numero(r.valor) }}</dd>
            </div>
          </dl>
        </template>
      </section>

      <section class="bloque" aria-labelledby="titulo-eventos">
        <div class="cabecera">
          <h2 id="titulo-eventos">Eventos</h2>
          <label class="periodo">Periodo
            <select v-model.number="dias">
              <option v-for="p in PERIODOS" :key="p.dias" :value="p.dias">{{ p.texto }}</option>
            </select>
          </label>
        </div>
        <p class="ayuda">Cada fila junta los intentos iguales de una misma IP en un minuto («Veces»). Se guardan 12 meses y aparecen aquí en menos de un minuto. Si te llega un email de «posible ataque», aquí ves quién y qué.</p>

        <div v-if="tiposConEventos.length > 1" class="filtros" role="group" aria-label="Filtrar por tipo">
          <button type="button" :aria-pressed="filtro === ''" @click="filtro = ''">Todos</button>
          <button v-for="k in tiposConEventos" :key="k" type="button" :aria-pressed="filtro === k" @click="filtro = k">
            {{ TIPOS[k].texto }} <span>{{ numero(total(informe.periodo, k)) }}</span>
          </button>
        </div>

        <p v-if="error" class="vacio error" role="alert">{{ error }}</p>
        <p v-else-if="cargando" class="vacio">Cargando…</p>
        <p v-else-if="!visibles.length" class="vacio">No hay eventos en este periodo.</p>
        <div v-else class="tabla-envoltorio">
          <table class="eventos">
            <thead><tr><th scope="col">Última vez</th><th scope="col">Tipo</th><th scope="col">IP</th><th scope="col">Detalle</th><th scope="col" class="num">Veces</th></tr></thead>
            <tbody>
              <tr v-for="e in visibles" :key="e.id" :class="{ alerta: TIPOS[e.tipo]?.ataque }">
                <td class="cuando">{{ momento(e.ultima) }}<span v-if="e.veces > 1 && e.primera !== e.ultima" class="desde">desde {{ momento(e.primera) }}</span></td>
                <td>{{ TIPOS[e.tipo]?.texto ?? e.tipo }}</td>
                <td class="ip">{{ e.ip ?? '—' }}</td>
                <td class="detalle">{{ e.detalle }}</td>
                <td class="num">{{ numero(e.veces) }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p v-if="informe && informe.eventos.length >= 500" class="ayuda limite">Se muestran las 500 filas más recientes. Elige un periodo más corto para ver el resto.</p>
      </section>
    </div>
  </AdminMarco>
</template>

<style scoped>
.cuerpo { display: grid; gap: 20px; }
.estado { margin: 0 0 18px; font-size: 15px; color: #1e5b33; }
.estado.atencion { color: #84251a; font-weight: 600; }
.resumen { display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 12px; margin: 0; }
.resumen div { border: 1px solid rgba(11,46,79,.1); border-radius: 5px; padding: 14px 16px; }
.resumen dt { font-size: 12px; color: var(--muted); line-height: 1.4; }
.resumen dd { margin: 6px 0 0; font-size: 26px; font-weight: 600; letter-spacing: -.02em; font-variant-numeric: tabular-nums; }
.cabecera { display: flex; justify-content: space-between; align-items: center; gap: 12px; flex-wrap: wrap; margin-bottom: 14px; }
.cabecera h2 { margin: 0; }
.periodo { display: flex; align-items: center; gap: 8px; font-size: 13px; color: var(--muted); }
.periodo select { min-height: 38px; padding: 6px 10px; border: 1px solid rgba(11,46,79,.25); border-radius: 3px; font: 14px 'Onest', sans-serif; color: var(--navy); background: #fff; }
.filtros { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 16px; }
.filtros button { min-height: 36px; padding: 0 12px; border: 1px solid rgba(11,46,79,.2); border-radius: 20px; background: #fff; color: var(--navy); font: 500 13px 'Onest', sans-serif; cursor: pointer; display: inline-flex; gap: 6px; align-items: center; }
.filtros button span { font-weight: 700; opacity: .75; }
.filtros button[aria-pressed='true'] { background: var(--night); border-color: var(--night); color: var(--cream); }
.filtros button:focus-visible { outline: 3px solid var(--teal); outline-offset: 2px; }
.tabla-envoltorio { overflow-x: auto; }
.eventos { width: 100%; border-collapse: collapse; font-size: 13px; }
.eventos th { text-align: left; padding: 8px 10px; font-size: 11px; letter-spacing: .08em; text-transform: uppercase; color: var(--muted); border-bottom: 1px solid rgba(11,46,79,.12); }
.eventos td { padding: 9px 10px; border-bottom: 1px solid rgba(11,46,79,.06); vertical-align: top; }
.eventos .cuando { white-space: nowrap; color: var(--muted); }
.eventos .desde { display: block; font-size: 11px; }
.eventos .ip { white-space: nowrap; font-family: ui-monospace, Consolas, monospace; font-size: 12px; color: var(--muted); }
.eventos .detalle { word-break: break-word; }
.eventos .num { text-align: right; font-variant-numeric: tabular-nums; }
.eventos tr.alerta td:nth-child(2) { color: #84251a; font-weight: 600; }
.error { color: #84251a; }
.limite { margin: 12px 0 0; }
</style>
