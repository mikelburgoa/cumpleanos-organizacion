<script setup>
import { ref, onMounted } from 'vue'
import { api } from '../services/api'

const estado = ref('Comprobando backend...')

onMounted(async () => {
  try {
    const data = await api('/health')
    estado.value = `Backend: ${data.status} · Base de datos: ${data.database}`
  } catch {
    estado.value = 'Backend no disponible (¿está arrancado?)'
  }
})
</script>

<template>
  <h1>Organización de cumpleaños</h1>
  <p>{{ estado }}</p>
</template>
