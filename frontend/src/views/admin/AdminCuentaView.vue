<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { cambiarPassword, adminApi } from '../../services/auth'
import AdminMarco from '../../components/admin/AdminMarco.vue'
import { useNoIndexar } from './noIndexar'

useNoIndexar()
const router = useRouter()

const MINIMO = 12
const campos = reactive({ actual: '', nueva: '', repetida: '' })
const verPassword = ref(false)
const enviando = ref(false)
const aviso = ref('')
const avisoError = ref(false)

const bytes = (s) => new TextEncoder().encode(s).length

// ---------- Actividad reciente (registro de auditoría) ----------
const actividad = ref([])
const cargandoActividad = ref(true)
const verTodo = ref(false)
const ACCIONES = {
  ACCESO: 'Inicio de sesión',
  ACCESO_FALLIDO: 'Intento de acceso fallido',
  DISPOSITIVO_NUEVO: 'Entrada desde un navegador nuevo',
  PASSWORD_CAMBIADA: 'Contraseña cambiada',
  PASSWORD_ACTUAL_INCORRECTA: 'Cambio de contraseña con la actual incorrecta',
  RECUPERACION_PEDIDA: 'Enlace de recuperación pedido',
  PASSWORD_RESTABLECIDA: 'Contraseña restablecida por email',
  SOLICITUD_ESTADO: 'Estado de solicitud cambiado',
  SOLICITUD_NOTAS: 'Notas de solicitud guardadas',
  SOLICITUD_ELIMINADA: 'Solicitud eliminada',
  OPINION_PEDIDA: 'Opinión pedida',
  OPINION_MODERADA: 'Opinión publicada o retirada',
  OPINION_ELIMINADA: 'Opinión eliminada',
  FOTO_SUBIDA: 'Foto subida',
  FOTO_EDITADA: 'Foto editada',
  FOTO_ELIMINADA: 'Foto eliminada',
  DIA_BLOQUEADO: 'Día bloqueado',
  DIA_LIBERADO: 'Día liberado',
  PRECIOS_CAMBIADOS: 'Precios cambiados',
  FAQ_CAMBIADAS: 'Preguntas frecuentes cambiadas'
}
// Las que conviene mirar con lupa ante un posible acceso indebido
const ALERTA = new Set(['ACCESO_FALLIDO', 'DISPOSITIVO_NUEVO', 'PASSWORD_ACTUAL_INCORRECTA', 'RECUPERACION_PEDIDA', 'PASSWORD_RESTABLECIDA'])
const momento = (i) => new Intl.DateTimeFormat('es-ES', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' }).format(new Date(i))
const visibleActividad = computed(() => (verTodo.value ? actividad.value : actividad.value.slice(0, 15)))
onMounted(async () => {
  try { actividad.value = await adminApi('/actividad?limite=200') } catch (e) {
    if (e.status === 401) router.replace({ path: '/admin/login', query: { volver: '/admin/cuenta' } })
  } finally { cargandoActividad.value = false }
})
// Comprobaciones en vivo (el servidor vuelve a comprobarlo todo)
const requisitos = computed(() => [
  {
    ok: campos.nueva.length >= MINIMO,
    texto: campos.nueva.length >= MINIMO || campos.nueva.length === 0
      ? `Al menos ${MINIMO} caracteres`
      : `Al menos ${MINIMO} caracteres (te ${MINIMO - campos.nueva.length === 1 ? 'falta 1' : `faltan ${MINIMO - campos.nueva.length}`})`
  },
  { ok: campos.nueva.length > 0 && bytes(campos.nueva) <= 72, texto: 'No demasiado larga (máximo unos 70 caracteres)' },
  { ok: campos.nueva.length > 0 && campos.nueva === campos.nueva.trim(), texto: 'Sin espacios al principio ni al final' },
  { ok: campos.repetida.length > 0 && campos.nueva === campos.repetida, texto: 'Las dos nuevas coinciden' }
])
const valida = computed(() => campos.actual.length > 0 && requisitos.value.every((r) => r.ok))

const MENSAJES = {
  password_actual_incorrecta: 'La contraseña actual no es correcta.',
  cuenta_bloqueada: 'Demasiados intentos fallidos. Espera 15 minutos y vuelve a probar.',
  password_demasiado_corta: `La nueva contraseña necesita al menos ${MINIMO} caracteres.`,
  password_demasiado_larga: 'La nueva contraseña es demasiado larga.',
  password_filtrada: 'Esa contraseña aparece en filtraciones de datos públicas, así que los atacantes la prueban primero. Elige otra.',
  password_espacios_extremos: 'Quita los espacios del principio o del final.',
  password_igual: 'La nueva contraseña tiene que ser distinta de la actual.',
  demasiadas_peticiones: 'Demasiados intentos. Espera unos minutos.'
}

async function guardar() {
  if (!valida.value || enviando.value) return
  enviando.value = true
  aviso.value = ''
  try {
    await cambiarPassword(campos.actual, campos.nueva)
    Object.assign(campos, { actual: '', nueva: '', repetida: '' })
    avisoError.value = false
    aviso.value = 'Contraseña cambiada. Si tenías el panel abierto en otro dispositivo, allí se ha cerrado la sesión.'
  } catch (e) {
    if (e.status === 401) { router.replace({ path: '/admin/login', query: { volver: '/admin/cuenta' } }); return }
    avisoError.value = true
    // Sin status = la respuesta no llegó (servidor reiniciándose, sin conexión…): el cambio pudo aplicarse igualmente
    if (e.status === undefined) {
      aviso.value = 'No se ha podido conectar con el servidor. Puede que el cambio se haya aplicado: cierra sesión y prueba a entrar con la contraseña nueva antes de repetirlo.'
    } else {
      aviso.value = MENSAJES[e.datos?.error] ?? `No se ha podido cambiar la contraseña (error ${e.status}). Inténtalo de nuevo.`
    }
  } finally {
    enviando.value = false
  }
}
</script>

<template>
  <AdminMarco eyebrow="MI CUENTA" titulo="Mi cuenta" subtitulo="Tu acceso al panel">
    <p v-if="aviso" :class="['aviso', { 'aviso-error': avisoError }]" role="status">
      {{ aviso }} <button type="button" aria-label="Cerrar aviso" @click="aviso = ''">×</button>
    </p>

    <div class="cuerpo">
      <section class="bloque" aria-labelledby="titulo-password">
        <h2 id="titulo-password">Cambiar la contraseña</h2>
        <p class="ayuda">
          Mejor una frase larga y fácil de recordar que una palabra corta y rara, por ejemplo
          «la tarta de fresa sale a las cinco». Al cambiarla se cierran las sesiones abiertas en otros dispositivos.
        </p>

        <form class="formulario" novalidate @submit.prevent="guardar">
          <!-- Campo oculto con el usuario: ayuda a los gestores de contraseñas a guardar la nueva -->
          <input type="text" autocomplete="username" hidden aria-hidden="true" tabindex="-1" />
          <div class="campo">
            <label for="pw-actual">Contraseña actual</label>
            <input id="pw-actual" v-model="campos.actual" :type="verPassword ? 'text' : 'password'" autocomplete="current-password" maxlength="200" />
          </div>
          <div class="campo">
            <label for="pw-nueva">Contraseña nueva</label>
            <input id="pw-nueva" v-model="campos.nueva" :type="verPassword ? 'text' : 'password'" autocomplete="new-password" maxlength="200" aria-describedby="pw-requisitos" />
          </div>
          <div class="campo">
            <label for="pw-repetida">Repite la contraseña nueva</label>
            <input id="pw-repetida" v-model="campos.repetida" :type="verPassword ? 'text' : 'password'" autocomplete="new-password" maxlength="200" />
          </div>

          <label class="ver"><input v-model="verPassword" type="checkbox" /> Mostrar contraseñas</label>

          <ul id="pw-requisitos" class="requisitos" aria-live="polite">
            <li v-for="(r, i) in requisitos" :key="i" :class="{ ok: r.ok }">
              <span aria-hidden="true">{{ r.ok ? '✓' : '○' }}</span> {{ r.texto }}<span class="sr-only">{{ r.ok ? ' (cumplido)' : ' (pendiente)' }}</span>
            </li>
          </ul>

          <button type="submit" class="boton" :disabled="!valida || enviando">{{ enviando ? 'Guardando…' : 'Cambiar contraseña' }}</button>
        </form>
      </section>

      <section class="bloque" aria-labelledby="titulo-actividad">
        <h2 id="titulo-actividad">Actividad reciente</h2>
        <p class="ayuda">Todo lo que se hace en el panel, con la hora y la IP. Si ves un acceso o un cambio que no reconoces, cambia la contraseña. Se guarda 12 meses.</p>
        <p v-if="cargandoActividad" class="vacio">Cargando…</p>
        <p v-else-if="!actividad.length" class="vacio">Aún no hay actividad registrada.</p>
        <div v-else class="tabla-envoltorio">
          <table class="actividad">
            <thead><tr><th scope="col">Cuándo</th><th scope="col">Qué</th><th scope="col">Detalle</th><th scope="col">IP</th></tr></thead>
            <tbody>
              <tr v-for="a in visibleActividad" :key="a.id" :class="{ alerta: ALERTA.has(a.accion) }">
                <td class="cuando">{{ momento(a.momento) }}</td>
                <td>{{ ACCIONES[a.accion] ?? a.accion }}</td>
                <td>{{ a.detalle }}</td>
                <td class="ip">{{ a.ip }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <button v-if="actividad.length > 15 && !verTodo" type="button" class="boton-sec ver-todo" @click="verTodo = true">Ver todo ({{ actividad.length }})</button>
      </section>
    </div>
  </AdminMarco>
</template>

<style scoped>
.tabla-envoltorio { overflow-x: auto; }
.actividad { width: 100%; border-collapse: collapse; font-size: 13px; }
.actividad th { text-align: left; padding: 8px 10px; font-size: 11px; letter-spacing: .08em; text-transform: uppercase; color: var(--muted); border-bottom: 1px solid rgba(11,46,79,.12); }
.actividad td { padding: 9px 10px; border-bottom: 1px solid rgba(11,46,79,.06); vertical-align: top; }
.actividad .cuando, .actividad .ip { white-space: nowrap; color: var(--muted); }
.actividad .ip { font-family: ui-monospace, Consolas, monospace; font-size: 12px; }
.actividad tr.alerta td:nth-child(2) { color: #84251a; font-weight: 600; }
.ver-todo { margin-top: 12px; }
.formulario { display: flex; flex-direction: column; gap: 14px; max-width: 420px; }
.ver { display: flex; gap: 8px; align-items: center; font-size: 13px; cursor: pointer; }
.requisitos { list-style: none; margin: 0; padding: 0; display: grid; gap: 6px; font-size: 13px; color: #5d7485; }
.requisitos li.ok { color: #1e5b33; }
.requisitos span[aria-hidden] { display: inline-block; width: 16px; font-weight: 700; }
.formulario .boton { align-self: flex-start; }
.formulario .boton:disabled { cursor: not-allowed; }
code { font-size: 12px; background: #f3eee5; padding: 1px 5px; border-radius: 3px; }
.sr-only { position: absolute; width: 1px; height: 1px; overflow: hidden; clip: rect(0 0 0 0); white-space: nowrap; }
</style>
