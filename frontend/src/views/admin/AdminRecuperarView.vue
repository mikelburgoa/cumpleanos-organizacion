<script setup>
import { ref } from 'vue'
import { solicitarRecuperacion } from '../../services/auth'
import { useNoIndexar } from './noIndexar'

useNoIndexar()
const email = ref('')
const enviado = ref(false)
const error = ref('')
const enviando = ref(false)

async function pedir() {
  error.value = ''
  if (!email.value.trim()) { error.value = 'Escribe el email de tu cuenta.'; return }
  enviando.value = true
  try {
    await solicitarRecuperacion(email.value.trim())
    enviado.value = true
  } catch (e) {
    error.value = e.status === 429
      ? 'Demasiadas peticiones desde esta conexión. Espera unos minutos.'
      : 'No se ha podido conectar con el servidor. Inténtalo de nuevo.'
  } finally {
    enviando.value = false
  }
}
</script>

<template>
  <main class="login">
    <section class="login-card" aria-labelledby="titulo-recuperar">
      <img src="/logo/festes-illes-simbolo.svg" alt="" width="48" height="48" class="login-simbolo" />
      <p class="eyebrow">PANEL PRIVADO</p>
      <h1 id="titulo-recuperar">¿Has olvidado la contraseña?</h1>

      <template v-if="!enviado">
        <p class="login-texto">Escribe el email de tu cuenta y te mandaremos un enlace para elegir una nueva.</p>
        <form class="login-form" novalidate @submit.prevent="pedir">
          <label for="rec-email">Email</label>
          <input id="rec-email" v-model="email" type="email" autocomplete="username" maxlength="254" required />
          <p v-if="error" class="login-error" role="alert">{{ error }}</p>
          <button type="submit" :aria-busy="enviando" :disabled="enviando">{{ enviando ? 'Enviando…' : 'Enviar el enlace' }}</button>
        </form>
      </template>

      <!-- Mismo mensaje exista o no la cuenta: así nadie puede averiguar qué emails están registrados -->
      <div v-else class="login-ok" role="status">
        <p><strong>Revisa tu correo.</strong> Si ese email corresponde a una cuenta, te hemos enviado un enlace. Caduca en 30 minutos.</p>
        <p>¿No llega? Mira en la carpeta de spam.</p>
      </div>

      <RouterLink to="/admin/login" class="login-volver">← Volver a entrar</RouterLink>
    </section>
  </main>
</template>
