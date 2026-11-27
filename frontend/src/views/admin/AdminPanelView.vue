<script setup>
import { confirmar } from '../../composables/confirmar'
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { adminApi } from '../../services/auth'
import AdminCabecera from '../../components/admin/AdminCabecera.vue'
import { useNoIndexar } from './noIndexar'

useNoIndexar()
const router = useRouter()

// ---------- Utilidades de formato ----------
const dosCifras = (n) => String(n).padStart(2, '0')
const deIso = (iso) => { const [a, m, d] = iso.split('-').map(Number); return new Date(a, m - 1, d, 12) }
const fechaLarga = (iso) => {
  const t = new Intl.DateTimeFormat('es-ES', { weekday: 'long', day: 'numeric', month: 'long', year: 'numeric' }).format(deIso(iso)).replace(',', '')
  return t.charAt(0).toUpperCase() + t.slice(1)
}
const haceCuanto = (instante) => {
  const min = Math.round((Date.now() - new Date(instante)) / 60000)
  if (min < 60) return `hace ${Math.max(min, 1)} min`
  const h = Math.round(min / 60)
  if (h < 48) return `hace ${h} h`
  return `hace ${Math.round(h / 24)} días`
}
const hoyIso = () => { const d = new Date(); return `${d.getFullYear()}-${dosCifras(d.getMonth() + 1)}-${dosCifras(d.getDate())}` }

const FRANJAS = { MANANA: 'Mañana', TARDE: 'Tarde', DIA_COMPLETO: 'Día completo' }
const ESTADOS = [
  { valor: 'NUEVA', texto: 'Nuevas' },
  { valor: 'CONTACTADA', texto: 'Contactadas' },
  { valor: 'CONFIRMADA', texto: 'Confirmadas' },
  { valor: 'REALIZADA', texto: 'Realizadas' },
  { valor: 'DESCARTADA', texto: 'Descartadas' }
]
const ESTADO_SINGULAR = { NUEVA: 'Nueva', CONTACTADA: 'Contactada', CONFIRMADA: 'Confirmada', REALIZADA: 'Realizada', DESCARTADA: 'Descartada' }

/** Enlace de WhatsApp a partir del teléfono (si son 9 cifras, se asume España). */
function enlaceWhatsappTexto(telefono, texto) {
  let cifras = telefono.replace(/\D/g, '')
  if (cifras.length === 9) cifras = `34${cifras}`
  return `https://wa.me/${cifras}?text=${encodeURIComponent(texto)}`
}
function enlaceWhatsapp(telefono, nombre) {
  return enlaceWhatsappTexto(telefono, `Hola ${nombre}, soy Mikel de Festes Illes. Te escribo por tu solicitud de cumpleaños.`)
}

// ---------- Errores y avisos ----------
const aviso = ref('')
const avisoError = ref(false)
function mostrar(texto, esError = false) { aviso.value = texto; avisoError.value = esError }

async function manejar(e, porDefecto) {
  if (e.status === 401) { router.replace({ path: '/admin/login', query: { volver: '/admin' } }); return }
  const codigos = {
    dia_ocupado: 'Ese día ya está ocupado por otra fiesta confirmada.',
    dia_ya_bloqueado: 'Ese día ya estaba bloqueado.',
    dia_de_fiesta_confirmada: 'Ese día lo ocupa una fiesta confirmada: cambia el estado de la solicitud para liberarlo.',
    fecha_pasada: 'No se puede bloquear un día pasado.',
    email_no_enviado: 'No se ha podido enviar el email. Mientras no tengas dominio propio, Resend solo puede enviar a tu propio correo: usa WhatsApp.',
    solicitud_no_realizada: 'Solo se puede pedir opinión cuando la fiesta está marcada como realizada.'
  }
  mostrar(codigos[e.datos?.error] ?? porDefecto, true)
}

// ---------- Solicitudes ----------
const filtro = ref('NUEVA')
const solicitudes = ref([])
const resumen = reactive({})
const cargando = ref(false)

// silencioso: actualiza los datos sin vaciar la lista ni enseñar "Cargando…" (no da el salto de página)
async function cargarSolicitudes({ silencioso = false } = {}) {
  if (!silencioso) cargando.value = true
  try {
    const consulta = filtro.value ? `?estado=${filtro.value}` : ''
    const [lista, totales] = await Promise.all([adminApi(`/solicitudes${consulta}`), adminApi('/solicitudes/resumen')])
    solicitudes.value = lista
    Object.assign(resumen, totales)
  } catch (e) {
    await manejar(e, 'No se han podido cargar las solicitudes.')
  } finally {
    cargando.value = false
  }
}

function elegirFiltro(valor) { filtro.value = valor; cargarSolicitudes() }

async function cambiarEstado(s, nuevo) {
  if (nuevo === s.estado) return
  try {
    await adminApi(`/solicitudes/${s.id}/estado`, { method: 'PATCH', body: JSON.stringify({ estado: nuevo }) })
    mostrar(nuevo === 'CONFIRMADA'
      ? `Confirmada. El ${fechaLarga(s.fecha)} ya aparece como ocupado en la web.`
      : `Solicitud de ${s.nombre} marcada como ${ESTADO_SINGULAR[nuevo].toLowerCase()}.`)
    await Promise.all([cargarSolicitudes({ silencioso: true }), cargarDias()])
  } catch (e) {
    await manejar(e, 'No se ha podido cambiar el estado.')
    await cargarSolicitudes({ silencioso: true })
  }
}

async function eliminar(s) {
  if (!(await confirmar({ titulo: `¿Eliminar la solicitud de ${s.nombre}?`, mensaje: `Fiesta del ${fechaLarga(s.fecha)}. Se borrarán sus datos y, si estaba confirmada, el día quedará libre. No se puede deshacer.` }))) return
  try {
    await adminApi(`/solicitudes/${s.id}`, { method: 'DELETE' })
    // La quitamos de la lista al momento y luego sincronizamos contadores y calendario sin recargar
    solicitudes.value = solicitudes.value.filter((x) => x.id !== s.id)
    if (resumen[s.estado]) resumen[s.estado]--
    mostrar('Solicitud eliminada.')
    await Promise.all([cargarSolicitudes({ silencioso: true }), cargarDias()])
  } catch (e) {
    await manejar(e, 'No se ha podido eliminar la solicitud.')
  }
}

// ---------- Días bloqueados ----------
const dias = ref([])
const nuevoDia = reactive({ fecha: '', motivo: '' })

async function cargarDias() {
  const desde = hoyIso()
  const fin = new Date(); fin.setFullYear(fin.getFullYear() + 1)
  const hasta = `${fin.getFullYear()}-${dosCifras(fin.getMonth() + 1)}-${dosCifras(fin.getDate())}`
  try {
    dias.value = await adminApi(`/dias-bloqueados?desde=${desde}&hasta=${hasta}`)
  } catch (e) {
    await manejar(e, 'No se han podido cargar los días bloqueados.')
  }
}

async function bloquear() {
  if (!nuevoDia.fecha) { mostrar('Elige la fecha que quieres bloquear.', true); return }
  try {
    await adminApi('/dias-bloqueados', { method: 'POST', body: JSON.stringify({ fecha: nuevoDia.fecha, motivo: nuevoDia.motivo }) })
    mostrar(`${fechaLarga(nuevoDia.fecha)} bloqueado.`)
    nuevoDia.fecha = ''
    nuevoDia.motivo = ''
    await cargarDias()
  } catch (e) {
    await manejar(e, 'No se ha podido bloquear el día.')
  }
}

async function desbloquear(d) {
  try {
    await adminApi(`/dias-bloqueados/${d.fecha}`, { method: 'DELETE' })
    mostrar(`${fechaLarga(d.fecha)} vuelve a estar libre.`)
    await cargarDias()
  } catch (e) {
    await manejar(e, 'No se ha podido desbloquear el día.')
  }
}

// ---------- Pedir opinión (solo fiestas realizadas) ----------
// El enlace no se muestra: por email lo envía el servidor y por WhatsApp se abre el chat con el mensaje escrito.
const pidiendo = ref(null) // id de la solicitud en curso
const CANALES = { EMAIL: 'email', WHATSAPP: 'WhatsApp' }

async function pedirOpinion(s, canal) {
  if (s.opinionPedidaEn && !(await confirmar({ titulo: `¿Volver a pedirle opinión a ${s.nombre}?`, mensaje: 'Ya se la pediste antes. El enlace anterior dejará de funcionar.', aceptar: 'Volver a pedir', peligro: false }))) return
  // La pestaña de WhatsApp se abre ya (dentro del clic) para que el navegador no la bloquee
  const ventana = canal === 'WHATSAPP' ? window.open('', '_blank') : null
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
    await manejar(e, 'No se ha podido pedir la opinión.')
  } finally {
    pidiendo.value = null
  }
}

const totalPendientes = computed(() => (resumen.NUEVA ?? 0) + (resumen.CONTACTADA ?? 0))

onMounted(() => { cargarSolicitudes(); cargarDias() })
</script>

<template>
  <div class="panel">
    <AdminCabecera :subtitulo="`${totalPendientes} solicitudes por gestionar`" />

    <p v-if="aviso" :class="['aviso', { 'aviso-error': avisoError }]" role="status">
      {{ aviso }} <button type="button" aria-label="Cerrar aviso" @click="aviso = ''">×</button>
    </p>

    <main class="panel-cuerpo">
      <section class="bloque" aria-labelledby="titulo-solicitudes">
        <h2 id="titulo-solicitudes">Solicitudes</h2>
        <div class="pestanas" role="group" aria-label="Filtrar por estado">
          <button
            v-for="e in ESTADOS"
            :key="e.valor"
            type="button"
            :aria-pressed="filtro === e.valor"
            @click="elegirFiltro(e.valor)"
          >{{ e.texto }} <span class="contador">{{ resumen[e.valor] ?? 0 }}</span></button>
          <button type="button" :aria-pressed="filtro === ''" @click="elegirFiltro('')">Todas</button>
        </div>

        <p v-if="cargando" class="vacio">Cargando…</p>
        <p v-else-if="!solicitudes.length" class="vacio">No hay solicitudes en este estado.</p>

        <ul v-else class="lista">
          <li v-for="s in solicitudes" :key="s.id" class="tarjeta">
            <div class="tarjeta-cabecera">
              <div>
                <h3>{{ fechaLarga(s.fecha) }}</h3>
                <p class="meta">{{ FRANJAS[s.franja] }} · recibida {{ haceCuanto(s.creadaEn) }} · {{ s.idioma === 'ca' ? 'Català' : 'Castellano' }}</p>
              </div>
              <span :class="['estado', `estado-${s.estado.toLowerCase()}`]">{{ ESTADO_SINGULAR[s.estado] }}</span>
            </div>

            <p class="nombre">{{ s.nombre }}</p>
            <!-- El mensaje se muestra como texto: Vue lo escapa, así que no puede inyectar HTML -->
            <p class="mensaje">{{ s.mensaje }}</p>

            <div class="contacto">
              <a v-if="s.telefono" :href="enlaceWhatsapp(s.telefono, s.nombre)" target="_blank" rel="noopener noreferrer">WhatsApp</a>
              <a v-if="s.telefono" :href="`tel:${s.telefono.replace(/[^+0-9]/g, '')}`">Llamar · {{ s.telefono }}</a>
              <a v-if="s.email" :href="`mailto:${s.email}`">Email · {{ s.email }}</a>
            </div>

            <div class="tarjeta-pie">
              <label :for="`estado-${s.id}`">Estado</label>
              <select :id="`estado-${s.id}`" :value="s.estado" @change="cambiarEstado(s, $event.target.value)">
                <option v-for="e in ESTADOS" :key="e.valor" :value="e.valor">{{ ESTADO_SINGULAR[e.valor] }}</option>
              </select>
              <button type="button" class="eliminar" @click="eliminar(s)">Eliminar</button>
            </div>
            <div v-if="s.estado === 'REALIZADA' && (s.telefono || s.email)" class="opinion">
              <p class="opinion-estado">
                <template v-if="s.opinionPedidaEn">✓ Opinión pedida {{ haceCuanto(s.opinionPedidaEn) }} por {{ CANALES[s.opinionCanal] }}</template>
                <template v-else>Aún no le has pedido opinión</template>
              </p>
              <div class="opinion-botones" role="group" :aria-label="s.opinionPedidaEn ? 'Volver a pedir opinión' : 'Pedir opinión'">
                <span class="opinion-etiqueta">{{ s.opinionPedidaEn ? 'Volver a pedir:' : 'Pedir opinión:' }}</span>
                <button v-if="s.telefono" type="button" class="pedir-opinion" :disabled="pidiendo === s.id" @click="pedirOpinion(s, 'WHATSAPP')">Enviar por WhatsApp</button>
                <button v-if="s.email" type="button" class="pedir-opinion" :disabled="pidiendo === s.id" @click="pedirOpinion(s, 'EMAIL')">{{ pidiendo === s.id ? 'Enviando…' : 'Enviar por email' }}</button>
              </div>
            </div>
          </li>
        </ul>
      </section>

      <aside class="bloque" aria-labelledby="titulo-dias">
        <h2 id="titulo-dias">Días bloqueados</h2>
        <p class="ayuda">Al confirmar una solicitud su día se bloquea solo. Aquí puedes bloquear otros días (vacaciones, compromisos…).</p>

        <form class="form-dia" @submit.prevent="bloquear">
          <label for="dia-fecha">Fecha</label>
          <input id="dia-fecha" v-model="nuevoDia.fecha" type="date" :min="hoyIso()" required />
          <label for="dia-motivo">Motivo (opcional, solo lo ves tú)</label>
          <input id="dia-motivo" v-model="nuevoDia.motivo" type="text" maxlength="200" placeholder="Vacaciones" />
          <button type="submit">Bloquear día</button>
        </form>

        <p v-if="!dias.length" class="vacio">No hay días bloqueados en los próximos 12 meses.</p>
        <ul v-else class="dias">
          <li v-for="d in dias" :key="d.fecha">
            <div>
              <strong>{{ fechaLarga(d.fecha) }}</strong>
              <span>{{ d.solicitudId ? 'Fiesta confirmada' : (d.motivo || 'Bloqueo manual') }}</span>
            </div>
            <button v-if="!d.solicitudId" type="button" @click="desbloquear(d)">Desbloquear</button>
          </li>
        </ul>
      </aside>
    </main>
  </div>
</template>

<style scoped>
.panel { min-height: 100vh; background: #f6f4ee; color: var(--navy); }
.aviso { margin: 20px max(5vw, 20px) 0; padding: 12px 14px; border-radius: 3px; background: #ddf2e3; color: #1e5b33; font-size: 14px; display: flex; justify-content: space-between; gap: 12px; align-items: center; }
.aviso-error { background: #f8deda; color: #84251a; }
.aviso button { border: 0; background: none; font-size: 20px; cursor: pointer; color: inherit; min-width: 32px; min-height: 32px; }

.panel-cuerpo { padding: 24px max(5vw, 20px) 60px; display: grid; grid-template-columns: minmax(0, 1fr) 360px; gap: 24px; align-items: start; }
.bloque { background: #fff; border: 1px solid rgba(11,46,79,.1); border-radius: 5px; padding: 24px; }
h2 { margin: 0 0 16px; font: 400 28px/1.1 'Young Serif', serif; }
.ayuda { margin: -6px 0 16px; font-size: 13px; color: var(--muted); line-height: 1.6; }

.pestanas { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 20px; }
.pestanas button { min-height: 40px; padding: 0 14px; border: 1px solid rgba(11,46,79,.2); border-radius: 999px; background: #fff; color: var(--navy); font: 500 13px 'Onest', sans-serif; cursor: pointer; display: inline-flex; gap: 8px; align-items: center; }
.pestanas button[aria-pressed='true'] { background: var(--navy); color: var(--cream); border-color: var(--navy); }
.contador { font-size: 11px; font-weight: 700; padding: 2px 7px; border-radius: 999px; background: rgba(11,46,79,.08); }
.pestanas button[aria-pressed='true'] .contador { background: rgba(253,252,249,.2); }

.vacio { color: var(--muted); font-size: 14px; padding: 20px 0; }
.lista { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 14px; }
.tarjeta { border: 1px solid rgba(11,46,79,.12); border-radius: 4px; padding: 20px; display: flex; flex-direction: column; gap: 10px; }
.tarjeta-cabecera { display: flex; justify-content: space-between; gap: 12px; align-items: start; }
h3 { margin: 0; font: 400 22px/1.15 'Young Serif', serif; }
.meta { margin: 4px 0 0; font-size: 12px; color: var(--muted); }
.estado { font-size: 11px; font-weight: 700; padding: 5px 10px; border-radius: 999px; white-space: nowrap; }
.estado-nueva { background: #fbefc9; color: #795c0d; }
.estado-contactada { background: #dcecf5; color: #1d4f6e; }
.estado-confirmada { background: #ddf2e3; color: #1e6b3a; }
.estado-realizada { background: #ece9e2; color: #4b4a45; }
.estado-descartada { background: #f8deda; color: #9b2c1f; }
.nombre { margin: 4px 0 0; font-weight: 700; }
.mensaje { margin: 0; font-size: 14px; line-height: 1.65; color: var(--muted); white-space: pre-line; overflow-wrap: anywhere; }
.contacto { display: flex; flex-wrap: wrap; gap: 8px; }
.contacto a { min-height: 38px; display: inline-flex; align-items: center; padding: 0 12px; border-radius: 3px; background: #f2f6f8; font-size: 13px; font-weight: 600; color: var(--navy); }
.contacto a:first-child { background: #ddf2e3; color: #1e6b3a; }
.tarjeta-pie { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; border-top: 1px solid rgba(11,46,79,.1); padding-top: 12px; margin-top: 4px; font-size: 13px; }
.tarjeta-pie select { min-height: 40px; padding: 0 10px; border: 1px solid rgba(11,46,79,.25); border-radius: 3px; font: 14px 'Onest', sans-serif; color: var(--navy); background: #fff; }
.pedir-opinion { min-height: 40px; padding: 0 12px; border: 1px solid var(--teal); border-radius: 3px; background: #fff; color: var(--teal); font: 600 13px 'Onest', sans-serif; cursor: pointer; }
.pedir-opinion:disabled { opacity: .6; cursor: wait; }
.opinion { display: flex; flex-wrap: wrap; gap: 10px 16px; align-items: center; justify-content: space-between; padding: 12px 14px; background: #f3f8f9; border-radius: 4px; }
.opinion-estado { margin: 0; font-size: 13px; color: var(--navy); }
.opinion-botones { display: flex; flex-wrap: wrap; gap: 8px; align-items: center; }
.opinion-etiqueta { font-size: 13px; font-weight: 600; color: var(--navy); }
.eliminar { margin-left: auto; min-height: 40px; padding: 0 12px; border: 0; background: none; color: #a32218; text-decoration: underline; cursor: pointer; font: inherit; }

.form-dia { display: flex; flex-direction: column; gap: 6px; margin-bottom: 20px; }
.form-dia label { font-size: 12px; font-weight: 600; margin-top: 4px; }
.form-dia input { min-height: 42px; padding: 0 10px; border: 1px solid rgba(11,46,79,.25); border-radius: 3px; font: 14px 'Onest', sans-serif; color: var(--navy); }
.form-dia button { margin-top: 10px; min-height: 44px; border: 0; border-radius: 3px; background: var(--navy); color: var(--cream); font: 700 13px 'Onest', sans-serif; cursor: pointer; }
.dias { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; }
.dias li { display: flex; justify-content: space-between; align-items: center; gap: 10px; padding: 12px 0; border-top: 1px solid rgba(11,46,79,.1); font-size: 13px; }
.dias li div { display: flex; flex-direction: column; gap: 3px; }
.dias span { color: var(--muted); }
.dias button { min-height: 36px; padding: 0 10px; border: 1px solid rgba(11,46,79,.25); border-radius: 3px; background: #fff; cursor: pointer; font: 12px 'Onest', sans-serif; color: var(--navy); }

button:focus-visible, a:focus-visible, select:focus-visible, input:focus-visible { outline: 3px solid var(--teal); outline-offset: 2px; }

@media (max-width: 900px) {
  .panel-cuerpo { grid-template-columns: 1fr; }
}
</style>
