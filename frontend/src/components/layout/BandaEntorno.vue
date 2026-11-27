<script setup>
// Solo en preproducción (VITE_ENTORNO=pre): una franja fija para no confundirla nunca con la web real
const entorno = import.meta.env.VITE_ENTORNO
</script>

<template>
  <div v-if="entorno" class="banda" role="note">
    <strong>{{ entorno.toUpperCase() === 'PRE' ? 'PREPRODUCCIÓN' : entorno.toUpperCase() }}</strong>
    · Entorno de pruebas: los datos no son reales
  </div>
</template>

<style scoped>
.banda { position: fixed; left: 0; right: 0; bottom: 0; z-index: 9999; padding: 6px 12px; background: repeating-linear-gradient(135deg, #f2c14e 0 14px, #f7ce68 14px 28px); color: #07213a; font: 600 12px/1.4 'Onest', sans-serif; text-align: center; pointer-events: none; }
</style>
