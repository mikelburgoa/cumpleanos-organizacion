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
      <button type="submit" :disabled="enviando">{{ enviando ? 'Entrando…' : 'Entrar' }}</button>
      <RouterLink to="/" class="login-volver">← Volver a la web</RouterLink>
    </form>
  </main>
</template>

<style scoped>
.login { min-height: 100vh; display: grid; place-items: center; background: var(--night); padding: 24px; }
.login-card { width: min(100%, 400px); background: var(--cream); padding: 40px 34px; border-radius: 5px; display: flex; flex-direction: column; gap: 10px; }
.login-card .eyebrow { margin: 0; }
h1 { margin: 0 0 18px; font: 600 34px/1 'Onest', sans-serif; letter-spacing: -.03em; color: var(--navy); }
.login-simbolo { margin-bottom: 8px; }
label { font-size: 12px; font-weight: 600; color: var(--navy); margin-top: 6px; }
input { min-height: 46px; padding: 10px 12px; border: 1px solid rgba(11,46,79,.25); border-radius: 3px; font: 15px 'Onest', sans-serif; color: var(--navy); background: #fff; }
input:focus { outline: none; border-color: var(--teal); box-shadow: 0 0 0 3px rgba(26,127,134,.15); }
button { margin-top: 14px; min-height: 50px; border: 0; border-radius: 3px; background: var(--yellow); color: var(--night); font: 700 14px 'Onest', sans-serif; cursor: pointer; }
button:disabled { opacity: .7; cursor: wait; }
button:focus-visible, .login-volver:focus-visible { outline: 3px solid var(--teal); outline-offset: 3px; }
.login-error { margin: 6px 0 0; padding: 10px 12px; background: #f8deda; color: #84251a; font-size: 13px; line-height: 1.5; border-radius: 3px; }
.login-volver { align-self: center; margin-top: 10px; font-size: 13px; color: var(--muted); }
</style>
