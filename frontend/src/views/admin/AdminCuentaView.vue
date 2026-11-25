<script setup>
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'
import { cambiarPassword } from '../../services/auth'
import AdminCabecera from '../../components/admin/AdminCabecera.vue'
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
  <div class="panel">
    <AdminCabecera subtitulo="Tu acceso al panel" />
    <p v-if="aviso" :class="['aviso', { 'aviso-error': avisoError }]" role="status">
      {{ aviso }} <button type="button" aria-label="Cerrar aviso" @click="aviso = ''">×</button>
    </p>

    <main class="cuerpo">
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

      <section class="bloque" aria-labelledby="titulo-olvido">
        <h2 id="titulo-olvido">¿Y si se me olvida?</h2>
        <p class="ayuda">
          Por seguridad no hay «recuperar por email». Quien gestiona el servidor puede poner una contraseña
          temporal (variable <code>ADMIN_RESET_PASSWORD</code> en Render); entras con ella y la cambias aquí.
        </p>
      </section>
    </main>
  </div>
</template>

<style scoped>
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
