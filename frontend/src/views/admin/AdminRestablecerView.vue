<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { restablecerPassword } from '../../services/auth'
import { useNoIndexar } from './noIndexar'

useNoIndexar()
const MINIMO = 12
const token = ref('')
const campos = reactive({ nueva: '', repetida: '' })
const ver = ref(false)
const enviando = ref(false)
const hecho = ref(false)
const error = ref('')
const enlaceMalo = ref(false)

onMounted(() => {
  // El enlace llega como /admin/restablecer#TOKEN. Lo leemos y lo quitamos de la barra de direcciones
  // para que no se quede en el historial del navegador ni se comparta por error.
  token.value = decodeURIComponent(window.location.hash.replace(/^#/, ''))
  history.replaceState(null, '', window.location.pathname)
  if (!token.value) enlaceMalo.value = true
})

const bytes = (s) => new TextEncoder().encode(s).length
const requisitos = computed(() => [
  {
    ok: campos.nueva.length >= MINIMO,
    texto: campos.nueva.length >= MINIMO || campos.nueva.length === 0
      ? `Al menos ${MINIMO} caracteres`
      : `Al menos ${MINIMO} caracteres (te ${MINIMO - campos.nueva.length === 1 ? 'falta 1' : `faltan ${MINIMO - campos.nueva.length}`})`
  },
  { ok: campos.nueva.length > 0 && bytes(campos.nueva) <= 72, texto: 'No demasiado larga (máximo unos 70 caracteres)' },
  { ok: campos.nueva.length > 0 && campos.nueva === campos.nueva.trim(), texto: 'Sin espacios al principio ni al final' },
  { ok: campos.repetida.length > 0 && campos.nueva === campos.repetida, texto: 'Las dos coinciden' }
])
const valida = computed(() => requisitos.value.every((r) => r.ok))

const MENSAJES = {
  password_demasiado_corta: `La contraseña necesita al menos ${MINIMO} caracteres.`,
  password_demasiado_larga: 'La contraseña es demasiado larga.',
  password_filtrada: 'Esa contraseña aparece en filtraciones de datos públicas, así que los atacantes la prueban primero. Elige otra.',
  password_espacios_extremos: 'Quita los espacios del principio o del final.',
  demasiadas_peticiones: 'Demasiados intentos. Espera unos minutos.'
}

async function guardar() {
  if (!valida.value || enviando.value) return
  error.value = ''
  enviando.value = true
  try {
    await restablecerPassword(token.value, campos.nueva)
    hecho.value = true
    campos.nueva = campos.repetida = ''
  } catch (e) {
    const codigo = e.datos?.error
    if (codigo === 'enlace_invalido' || codigo === 'enlace_caducado') enlaceMalo.value = true
    else if (e.status === undefined) error.value = 'No se ha podido conectar con el servidor. Inténtalo de nuevo.'
    else error.value = MENSAJES[codigo] ?? `No se ha podido cambiar la contraseña (error ${e.status}).`
  } finally {
    enviando.value = false
  }
}
</script>

<template>
  <main class="login">
    <section class="login-card" aria-labelledby="titulo-restablecer">
      <img src="/logo/festes-illes-simbolo.svg" alt="" width="48" height="48" class="login-simbolo" />
      <p class="eyebrow">PANEL PRIVADO</p>
      <h1 id="titulo-restablecer">Nueva contraseña</h1>

      <div v-if="hecho" class="login-ok" role="status">
        <p><strong>Contraseña cambiada.</strong> Se han cerrado las sesiones abiertas en otros dispositivos y te hemos enviado un email de aviso.</p>
        <RouterLink to="/admin/login" class="login-boton">Entrar al panel</RouterLink>
      </div>

      <div v-else-if="enlaceMalo" class="login-error" role="alert">
        <p>Este enlace no es válido o ha caducado (duran 30 minutos y solo sirven una vez).</p>
        <RouterLink to="/admin/recuperar">Pedir un enlace nuevo</RouterLink>
      </div>

      <form v-else class="login-form" novalidate @submit.prevent="guardar">
        <input type="text" autocomplete="username" hidden aria-hidden="true" tabindex="-1" />
        <label for="res-nueva">Contraseña nueva</label>
        <input id="res-nueva" v-model="campos.nueva" :type="ver ? 'text' : 'password'" autocomplete="new-password" maxlength="200" aria-describedby="res-requisitos" />
        <label for="res-repetida">Repítela</label>
        <input id="res-repetida" v-model="campos.repetida" :type="ver ? 'text' : 'password'" autocomplete="new-password" maxlength="200" />
        <label class="login-ver"><input v-model="ver" type="checkbox" /> Mostrar contraseñas</label>
        <ul id="res-requisitos" class="login-requisitos" aria-live="polite">
          <li v-for="(r, i) in requisitos" :key="i" :class="{ ok: r.ok }">{{ r.ok ? '✓' : '○' }} {{ r.texto }}</li>
        </ul>
        <p v-if="error" class="login-error" role="alert">{{ error }}</p>
        <button type="submit" :aria-busy="enviando" :disabled="!valida || enviando">{{ enviando ? 'Guardando…' : 'Guardar contraseña' }}</button>
      </form>

      <RouterLink to="/admin/login" class="login-volver">← Volver a entrar</RouterLink>
    </section>
  </main>
</template>
