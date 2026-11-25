<script setup>
import { ref } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { iniciarSesion } from '../../services/auth'
import { useNoIndexar } from './noIndexar'

useNoIndexar()
const router = useRouter()
const route = useRoute()

const email = ref('')
const password = ref('')
const error = ref('')
const enviando = ref(false)

async function entrar() {
  error.value = ''
  if (!email.value.trim() || !password.value) {
    error.value = 'Escribe tu email y tu contraseña.'
    return
  }
  enviando.value = true
  try {
    await iniciarSesion(email.value.trim(), password.value)
    password.value = ''
    // Solo redirigimos a rutas internas del panel (evita redirecciones abiertas)
    const destino = typeof route.query.volver === 'string' && route.query.volver.startsWith('/admin') ? route.query.volver : '/admin'
    router.replace(destino)
  } catch (e) {
    password.value = ''
    if (e.status === 401) error.value = 'Email o contraseña incorrectos. Tras varios intentos fallidos la cuenta se bloquea 15 minutos.'
    else if (e.status === 429) error.value = 'Demasiados intentos desde esta conexión. Espera unos minutos.'
    else error.value = 'No se ha podido conectar con el servidor.'
  } finally {
    enviando.value = false
  }
}
</script>

<template>
  <main class="login">
    <form class="login-card" novalidate @submit.prevent="entrar">
      <img src="/logo/festes-illes-simbolo.svg" alt="" width="48" height="48" class="login-simbolo" />
      <p class="eyebrow">PANEL PRIVADO</p>
      <h1>Festes Illes</h1>
      <label for="login-email">Email</label>
      <input id="login-email" v-model="email" type="email" autocomplete="username" maxlength="254" required />
      <label for="login-password">Contraseña</label>
      <input id="login-password" v-model="password" type="password" autocomplete="current-password" maxlength="72" required />
      <p v-if="error" class="login-error" role="alert">{{ error }}</p>
      <button type="submit" :aria-busy="enviando" :disabled="enviando">{{ enviando ? 'Entrando…' : 'Entrar' }}</button>
      <RouterLink to="/admin/recuperar" class="login-volver">¿Has olvidado la contraseña?</RouterLink>
      <RouterLink to="/" class="login-volver">← Volver a la web</RouterLink>
    </form>
  </main>
</template>
